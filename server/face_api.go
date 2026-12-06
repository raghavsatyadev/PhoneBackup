package main

// HTTP API and CLI for local face grouping:
//
//	GET  /api/gallery/people         listed people (named first, then most photographed) + scan progress
//	GET  /api/gallery/face?id=<id>   cached 256x256 JPEG crop of one detected face
//	POST /api/gallery/people/rename  {id, name}; an existing name merges the two people
//
// CLI:
//
//	phonebackup faces [-dir <folder>] [-models <dir>]   scan unindexed photos and print people

import (
	"database/sql"
	"encoding/json"
	"errors"
	"flag"
	"fmt"
	"image"
	"image/color"
	"image/jpeg"
	"net/http"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"sync"
)

const faceThumbSide = 256

var faceThumbLocks sync.Map

type peopleResponse struct {
	People   []GalleryPerson `json:"people"`
	Scanned  int             `json:"scanned"`
	Total    int             `json:"total"`
	Scanning bool            `json:"scanning"`
	Enabled  bool            `json:"enabled"`
}

func (u *UploadServer) registerFaces(mux *http.ServeMux) {
	mux.HandleFunc("/api/gallery/people", u.auth(u.handleGalleryPeople))
	mux.HandleFunc("/api/gallery/face", u.auth(u.handleGalleryFace))
	mux.HandleFunc("/api/gallery/people/rename", u.auth(u.handleRenamePerson))
}

func (u *UploadServer) handleGalleryPeople(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodGet {
		writeUploadJSON(w, http.StatusMethodNotAllowed, map[string]string{"error": "GET only"})
		return
	}
	root := u.Root.Get()
	exists := map[string]bool{}
	for _, p := range scanLibrary(root) {
		if !p.IsVideo() {
			exists[p.ID()] = true
		}
	}
	resp := peopleResponse{
		People:   []GalleryPerson{},
		Total:    len(exists),
		Scanning: u.Faces.Busy(),
		Enabled:  u.Faces != nil,
	}
	if db, err := faceDB(root); err == nil {
		if people, err := listPeople(db, exists, 1); err == nil {
			resp.People = people
		}
		resp.Scanned = faceProgress(db, exists)
	}
	writeUploadJSON(w, http.StatusOK, resp)
}

func (u *UploadServer) handleGalleryFace(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodGet && r.Method != http.MethodHead {
		writeUploadJSON(w, http.StatusMethodNotAllowed, map[string]string{"error": "GET only"})
		return
	}
	id, err := strconv.ParseInt(r.URL.Query().Get("id"), 10, 64)
	if err != nil || id <= 0 {
		writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "bad face id"})
		return
	}
	root := u.Root.Get()
	db, err := faceDB(root)
	if err != nil {
		writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
		return
	}
	photo, x, y, fw, fh, err := faceBox(db, id)
	if errors.Is(err, sql.ErrNoRows) {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "face not found"})
		return
	}
	if err != nil {
		writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
		return
	}
	photoPath, err := resolvePhotoID(root, photo)
	if err != nil {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "photo not found"})
		return
	}
	crop, err := ensureFaceThumb(root, photoPath, id, x, y, fw, fh)
	if err != nil {
		code := http.StatusInternalServerError
		if errors.Is(err, errUnsupported) || errors.Is(err, errBadImage) || errors.Is(err, errNoFFmpeg) {
			code = http.StatusUnsupportedMediaType
		}
		writeUploadJSON(w, code, map[string]string{"error": err.Error()})
		return
	}
	w.Header().Set("Content-Type", "image/jpeg")
	w.Header().Set("Cache-Control", "private, max-age=86400")
	http.ServeFile(w, r, crop)
}

func (u *UploadServer) handleRenamePerson(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeUploadJSON(w, http.StatusMethodNotAllowed, map[string]string{"error": "POST only"})
		return
	}
	var body struct {
		ID   int64  `json:"id"`
		Name string `json:"name"`
	}
	if err := json.NewDecoder(http.MaxBytesReader(w, r.Body, 8<<10)).Decode(&body); err != nil || body.ID <= 0 {
		writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "bad request"})
		return
	}
	db, err := faceDB(u.Root.Get())
	if err != nil {
		writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
		return
	}
	kept, err := renamePerson(db, body.ID, body.Name)
	if errors.Is(err, sql.ErrNoRows) {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "person not found"})
		return
	}
	if err != nil {
		writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
		return
	}
	writeUploadJSON(w, http.StatusOK, map[string]any{"id": kept, "name": strings.TrimSpace(body.Name)})
}

// ensureFaceThumb returns a cached 256x256 JPEG crop for face id, building it on demand.
func ensureFaceThumb(root, photoPath string, id int64, x, y, w, h float64) (string, error) {
	out := filepath.Join(root, sidecarDirName, "faces", strconv.FormatInt(id, 10)+".jpg")
	if fi, err := os.Stat(out); err == nil && fi.Size() > 0 {
		return out, nil
	}
	mu, _ := faceThumbLocks.LoadOrStore(out, &sync.Mutex{})
	mu.(*sync.Mutex).Lock()
	defer mu.(*sync.Mutex).Unlock()
	if fi, err := os.Stat(out); err == nil && fi.Size() > 0 {
		return out, nil
	}
	img, err := loadLargePreview(photoPath)
	if err != nil {
		return "", err
	}
	crop := cropFaceSquare(img, x, y, w, h, faceThumbSide)
	if err := os.MkdirAll(filepath.Dir(out), 0o755); err != nil {
		return "", err
	}
	tmp, err := os.CreateTemp(filepath.Dir(out), ".face-*")
	if err != nil {
		return "", err
	}
	defer os.Remove(tmp.Name())
	if err := jpeg.Encode(tmp, crop, &jpeg.Options{Quality: 85}); err != nil {
		tmp.Close()
		return "", err
	}
	if err := tmp.Close(); err != nil {
		return "", err
	}
	if err := os.Rename(tmp.Name(), out); err != nil {
		return "", err
	}
	return out, nil
}

// cropFaceSquare crops a padded square around the normalised face box and scales it to side x side.
func cropFaceSquare(img image.Image, x, y, w, h float64, side int) *image.RGBA {
	b := img.Bounds()
	iw, ih := float64(b.Dx()), float64(b.Dy())
	cx := (x + w/2) * iw
	cy := (y + h/2) * ih
	boxSide := max(w*iw, h*ih) * 1.8
	if boxSide < 1 {
		boxSide = min(iw, ih)
	}
	maxSide := min(iw, ih)
	if boxSide > maxSide {
		boxSide = maxSide
	}
	sx := cx - boxSide/2
	sy := cy - boxSide/2
	if sx < 0 {
		sx = 0
	}
	if sy < 0 {
		sy = 0
	}
	if sx+boxSide > iw {
		sx = iw - boxSide
	}
	if sy+boxSide > ih {
		sy = ih - boxSide
	}
	dst := image.NewRGBA(image.Rect(0, 0, side, side))
	scale := float32(boxSide) / float32(side)
	ox, oy := float32(sx), float32(sy)
	for py := 0; py < side; py++ {
		for px := 0; px < side; px++ {
			r, g, bl := sampleBilinear(img, ox+(float32(px)+0.5)*scale-0.5, oy+(float32(py)+0.5)*scale-0.5)
			dst.SetRGBA(px, py, color.RGBA{
				R: uint8(min(max(r+0.5, 0), 255)),
				G: uint8(min(max(g+0.5, 0), 255)),
				B: uint8(min(max(bl+0.5, 0), 255)),
				A: 255,
			})
		}
	}
	return dst
}

// handleFaces runs local face indexing on a folder from the CLI and prints discovered people.
func handleFaces(args []string) {
	fs := flag.NewFlagSet("faces", flag.ExitOnError)
	dir := fs.String("dir", DefaultUploadRoot(), "Upload folder to scan for faces")
	modelsDir := fs.String("models", "", "Folder holding onnxruntime and YuNet/SFace ONNX models")
	_ = fs.Parse(args)

	root := NewRootDir(*dir)
	worker := NewFaceWorker(root, *modelsDir)
	if worker == nil {
		os.Exit(1)
	}
	defer worker.Models.Unload()

	db, err := faceDB(*dir)
	if err != nil {
		fmt.Printf("Error opening library database: %v\n", err)
		os.Exit(1)
	}
	lib := scanLibrary(*dir)
	exists := map[string]bool{}
	scannedNow := 0
	for _, p := range lib {
		if p.IsVideo() {
			continue
		}
		exists[p.ID()] = true
		if needsFaceScan(db, p) {
			worker.process(faceJob{root: *dir, album: p.Album, file: p.File})
			scannedNow++
		}
	}
	people, err := listPeople(db, exists, 1)
	if err != nil {
		fmt.Printf("Error listing people: %v\n", err)
		os.Exit(1)
	}
	fmt.Printf("Scanned %d new photos (%d total). Found %d people:\n", scannedNow, len(exists), len(people))
	for _, person := range people {
		name := person.Name
		if name == "" {
			name = fmt.Sprintf("Person #%d", person.ID)
		}
		fmt.Printf("  • %s — %d photos (id=%d, face=%d)\n", name, person.Photos, person.ID, person.Face)
	}
}
