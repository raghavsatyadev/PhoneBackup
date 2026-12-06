package main

// Background face indexing. Every photo (not videos) is looked at once: its 1600 px preview
// (the one the viewer shows, so HEIC and EXIF rotation are already handled) goes through
// YuNet and SFace, and the faces are filed under people in library.db. Uploads queue their
// photo; on start, and after the photo folder changes, a backfill queues every photo not
// looked at yet, so stopping the server half way loses nothing.

import (
	"errors"
	"fmt"
	"image"
	_ "image/jpeg"
	"os"
	"path/filepath"
	"sync/atomic"
	"time"
)

const (
	faceMinScore = 0.8  // YuNet confidence below this is usually not a face
	faceMinSide  = 0.04 // smaller faces (of the preview's long edge) give unreliable matches
	faceIdle     = time.Minute
)

type faceJob struct{ root, album, file string }

// FaceWorker indexes one photo at a time on the CPU and frees the models when idle.
type FaceWorker struct {
	Root    *RootDir
	Models  *FaceModels
	queue   chan faceJob
	busy    atomic.Bool
	backlog atomic.Bool // a backfill is queued or running
}

// NewFaceWorker loads the runtime from dir (or the default places). It returns nil, and
// says why, when the files are missing: face grouping is then off and nothing else changes.
func NewFaceWorker(root *RootDir, dir string) *FaceWorker {
	found, err := findFaceModels(dir)
	if err != nil {
		fmt.Printf("ℹ️  Face grouping off: %v\n", err)
		return nil
	}
	models, err := LoadFaceModels(found)
	if err != nil {
		fmt.Printf("⚠️  Face grouping off: cannot load ONNX Runtime from %s: %v\n", found, err)
		return nil
	}
	return &FaceWorker{Root: root, Models: models, queue: make(chan faceJob, 4096)}
}

// Start runs the worker and queues every photo not looked at yet.
func (f *FaceWorker) Start() {
	if f == nil {
		return
	}
	go f.run()
	f.Backfill()
}

// Backfill queues the photos of the current folder that need a scan (in the background).
func (f *FaceWorker) Backfill() {
	if f == nil || !f.backlog.CompareAndSwap(false, true) {
		return
	}
	go func() {
		defer f.backlog.Store(false)
		root := f.Root.Get()
		db, err := faceDB(root)
		if err != nil {
			fmt.Printf("⚠️  Faces: %v\n", err)
			return
		}
		for _, p := range scanLibrary(root) {
			if !p.IsVideo() && needsFaceScan(db, p) {
				f.queue <- faceJob{root, p.Album, p.File}
			}
		}
	}()
}

// Enqueue never blocks an upload; a dropped photo is found by the next backfill.
func (f *FaceWorker) Enqueue(root, album, file string) {
	if f == nil {
		return
	}
	select {
	case f.queue <- faceJob{root, album, file}:
	default:
	}
}

// Busy reports whether photos are being looked at right now.
func (f *FaceWorker) Busy() bool {
	return f != nil && (f.busy.Load() || len(f.queue) > 0 || f.backlog.Load())
}

func (f *FaceWorker) run() {
	idle := time.NewTimer(time.Hour)
	idle.Stop()
	for {
		select {
		case job := <-f.queue:
			idle.Stop()
			f.busy.Store(true)
			f.process(job)
			f.busy.Store(false)
			if len(f.queue) == 0 {
				idle.Reset(faceIdle)
			}
		case <-idle.C:
			f.Models.Unload()
		}
	}
}

func (f *FaceWorker) process(job faceJob) {
	if videoExts[lowerExt(job.file)] {
		return
	}
	path := filepath.Join(job.root, job.album, job.file)
	fi, err := os.Stat(path)
	if err != nil {
		return // deleted meanwhile
	}
	p := libPhoto{Album: job.album, File: job.file, Path: path, Size: fi.Size(), ModTime: fi.ModTime()}
	db, err := faceDB(job.root)
	if err != nil || !needsFaceScan(db, p) {
		return
	}
	found, w, h, err := scanFaces(f.Models, path)
	if err != nil && !errors.Is(err, errUnsupported) && !errors.Is(err, errBadImage) && !errors.Is(err, errNoFFmpeg) {
		fmt.Printf("⚠️  Faces: %s: %v\n", p.ID(), err)
		return // a model problem: try again next start
	}
	msg := ""
	if err != nil {
		msg = err.Error()
	}
	if err := saveFaceScan(db, p, found, w, h, msg); err != nil {
		fmt.Printf("⚠️  Faces: cannot save %s: %v\n", p.ID(), err)
	}
}

// scanFaces finds the faces in the photo's large preview; boxes are in its w x h pixels.
func scanFaces(m *FaceModels, path string) ([]foundFace, int, int, error) {
	img, err := loadLargePreview(path)
	if err != nil {
		return nil, 0, 0, err
	}
	b := img.Bounds()
	side := float32(max(b.Dx(), b.Dy()))
	found, err := m.Faces(img, side*faceMinSide, faceMinScore)
	return found, b.Dx(), b.Dy(), err
}

// loadLargePreview decodes the cached 1600 px JPEG preview, building it if needed.
func loadLargePreview(path string) (image.Image, error) {
	thumb, err := ensureThumb(path, thumbLarge)
	if err != nil {
		return nil, err
	}
	fh, err := os.Open(thumb)
	if err != nil {
		return nil, err
	}
	defer fh.Close()
	img, _, err := image.Decode(fh)
	if err != nil {
		return nil, fmt.Errorf("%w: %v", errBadImage, err)
	}
	return img, nil
}

func lowerExt(name string) string {
	ext := filepath.Ext(name)
	b := []byte(ext)
	for i, c := range b {
		if 'A' <= c && c <= 'Z' {
			b[i] = c + 32
		}
	}
	return string(b)
}
