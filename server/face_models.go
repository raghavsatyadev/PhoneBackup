package main

// Local face models, run with ONNX Runtime on the CPU (nothing leaves the PC):
//
//	YuNet (face_detection_yunet_2023mar.onnx, MIT): finds faces and 5 landmarks.
//	SFace (face_recognition_sface_2021dec.onnx, Apache-2.0): a 128-d embedding per face.
//
// Both come from the OpenCV model zoo. The PC app ships them with onnxruntime.dll next to
// phonebackup.exe (see desktopApp/build.gradle.kts); without them face grouping is off.

import (
	"context"
	"errors"
	"fmt"
	"image"
	"math"
	"os"
	"path/filepath"
	"runtime"
	"sort"
	"sync"

	ort "github.com/shota3506/onnxruntime-purego/onnxruntime"
)

const (
	yunetFile    = "face_detection_yunet_2023mar.onnx"
	sfaceFile    = "face_recognition_sface_2021dec.onnx"
	faceModelTag = "yunet2023mar+sface2021dec" // stored per scanned photo; a new tag rescans
	detectSide   = 640                         // YuNet input (letterboxed, a multiple of 32)
	sfaceSide    = 112
)

// ortLibraryName is the ONNX Runtime library the app ships for this OS.
func ortLibraryName() string {
	switch runtime.GOOS {
	case "windows":
		return "onnxruntime.dll"
	case "darwin":
		return "libonnxruntime.dylib"
	}
	return "libonnxruntime.so"
}

// findFaceModels returns the folder holding the runtime library and both models: dir if
// given, else $PHONEBACKUP_FACE_MODELS, else next to phonebackup.exe (or its models/ folder).
func findFaceModels(dir string) (string, error) {
	var tries []string
	if dir != "" {
		tries = append(tries, dir)
	} else {
		if env := os.Getenv("PHONEBACKUP_FACE_MODELS"); env != "" {
			tries = append(tries, env)
		}
		if exe, err := os.Executable(); err == nil {
			tries = append(tries, filepath.Dir(exe), filepath.Join(filepath.Dir(exe), "models"))
		}
	}
	for _, d := range tries {
		if fileExists(filepath.Join(d, ortLibraryName())) && fileExists(filepath.Join(d, yunetFile)) && fileExists(filepath.Join(d, sfaceFile)) {
			abs, err := filepath.Abs(d)
			if err != nil {
				return "", err
			}
			return abs, nil
		}
	}
	return "", fmt.Errorf("%s, %s and %s not found in %v", ortLibraryName(), yunetFile, sfaceFile, tries)
}

func fileExists(p string) bool {
	fi, err := os.Stat(p)
	return err == nil && !fi.IsDir()
}

// detectedFace is one face in image pixels: box, the 5 landmarks (eyes, nose, mouth corners
// in YuNet order) and the detector's confidence.
type detectedFace struct {
	X, Y, W, H float32
	Landmarks  [5][2]float32
	Score      float32
}

// FaceModels holds the runtime and (while there is work) the two sessions.
type FaceModels struct {
	dir     string
	rt      *ort.Runtime
	env     *ort.Env
	mu      sync.Mutex
	detect  *ort.Session
	embed   *ort.Session
	threads int
}

// LoadFaceModels loads the ONNX Runtime library by absolute path (never a copy found on
// PATH or in System32). Sessions open on first use.
func LoadFaceModels(dir string) (*FaceModels, error) {
	rt, err := ort.NewRuntime(filepath.Join(dir, ortLibraryName()), 23)
	if err != nil {
		return nil, err
	}
	env, err := rt.NewEnv("phonebackup", ort.LoggingLevelError)
	if err != nil {
		rt.Close()
		return nil, err
	}
	return &FaceModels{dir: dir, rt: rt, env: env, threads: max(1, runtime.NumCPU()/2)}, nil
}

func (m *FaceModels) open(file string) (*ort.Session, error) {
	f, err := os.Open(filepath.Join(m.dir, file))
	if err != nil {
		return nil, err
	}
	defer f.Close()
	return m.rt.NewSessionFromReader(m.env, f, &ort.SessionOptions{IntraOpNumThreads: m.threads})
}

func (m *FaceModels) sessions() (*ort.Session, *ort.Session, error) {
	if m.detect == nil {
		s, err := m.open(yunetFile)
		if err != nil {
			return nil, nil, err
		}
		m.detect = s
	}
	if m.embed == nil {
		s, err := m.open(sfaceFile)
		if err != nil {
			return nil, nil, err
		}
		m.embed = s
	}
	return m.detect, m.embed, nil
}

// Unload frees the sessions (about 100 MB); the next photo opens them again.
func (m *FaceModels) Unload() {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.detect != nil {
		m.detect.Close()
		m.detect = nil
	}
	if m.embed != nil {
		m.embed.Close()
		m.embed = nil
	}
}

// foundFace is a detected face with its unit-length embedding.
type foundFace struct {
	detectedFace
	Embedding []float32
}

// Faces finds every face in img and embeds each one.
func (m *FaceModels) Faces(img image.Image, minSide, minScore float32) ([]foundFace, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	det, emb, err := m.sessions()
	if err != nil {
		return nil, err
	}
	faces, err := m.runDetect(det, img, minScore)
	if err != nil {
		return nil, err
	}
	var out []foundFace
	for _, f := range faces {
		if f.W < minSide || f.H < minSide {
			continue
		}
		vec, err := m.runEmbed(emb, alignFace(img, f.Landmarks))
		if err != nil {
			return nil, err
		}
		out = append(out, foundFace{f, vec})
	}
	return out, nil
}

// runDetect letterboxes img into 640x640 (BGR, 0-255, NCHW, as OpenCV's FaceDetectorYN
// feeds it) and decodes the 3 strides the way OpenCV's face_detect.cpp does.
func (m *FaceModels) runDetect(s *ort.Session, img image.Image, minScore float32) ([]detectedFace, error) {
	b := img.Bounds()
	scale := float32(detectSide) / float32(max(b.Dx(), b.Dy()))
	w, h := int(float32(b.Dx())*scale), int(float32(b.Dy())*scale)
	in := make([]float32, 3*detectSide*detectSide)
	plane := detectSide * detectSide
	for y := 0; y < h; y++ {
		for x := 0; x < w; x++ {
			r, g, bl := sampleBilinear(img, (float32(x)+0.5)/scale-0.5, (float32(y)+0.5)/scale-0.5)
			i := y*detectSide + x
			in[i], in[plane+i], in[2*plane+i] = bl, g, r
		}
	}
	tensor, err := ort.NewTensorValue(m.rt, in, []int64{1, 3, detectSide, detectSide})
	if err != nil {
		return nil, err
	}
	defer tensor.Close()
	outs, err := s.Run(context.Background(), map[string]*ort.Value{"input": tensor})
	runtime.KeepAlive(in)
	if err != nil {
		return nil, err
	}
	defer func() {
		for _, v := range outs {
			v.Close()
		}
	}()
	get := func(name string) ([]float32, error) {
		v, ok := outs[name]
		if !ok {
			return nil, fmt.Errorf("yunet: no output %q", name)
		}
		d, _, err := ort.GetTensorData[float32](v)
		return d, err
	}
	var faces []detectedFace
	for _, stride := range []int{8, 16, 32} {
		cls, err1 := get(fmt.Sprintf("cls_%d", stride))
		obj, err2 := get(fmt.Sprintf("obj_%d", stride))
		bbox, err3 := get(fmt.Sprintf("bbox_%d", stride))
		kps, err4 := get(fmt.Sprintf("kps_%d", stride))
		if err := errors.Join(err1, err2, err3, err4); err != nil {
			return nil, err
		}
		cols, rows := detectSide/stride, detectSide/stride
		st := float32(stride)
		for r := 0; r < rows; r++ {
			for c := 0; c < cols; c++ {
				idx := r*cols + c
				if idx >= len(cls) || idx*10+9 >= len(kps) {
					continue
				}
				score := float32(math.Sqrt(float64(clamp01(cls[idx]) * clamp01(obj[idx]))))
				if score < minScore {
					continue
				}
				cx := (float32(c) + bbox[idx*4]) * st
				cy := (float32(r) + bbox[idx*4+1]) * st
				bw := float32(math.Exp(float64(bbox[idx*4+2]))) * st
				bh := float32(math.Exp(float64(bbox[idx*4+3]))) * st
				f := detectedFace{X: (cx - bw/2) / scale, Y: (cy - bh/2) / scale, W: bw / scale, H: bh / scale, Score: score}
				for n := 0; n < 5; n++ {
					f.Landmarks[n][0] = (kps[idx*10+2*n] + float32(c)) * st / scale
					f.Landmarks[n][1] = (kps[idx*10+2*n+1] + float32(r)) * st / scale
				}
				faces = append(faces, f)
			}
		}
	}
	return nms(faces, 0.3), nil
}

// runEmbed feeds the aligned 112x112 face (RGB, 0-255, NCHW, as FaceRecognizerSF does with
// swapRB) and returns the L2-normalised embedding.
func (m *FaceModels) runEmbed(s *ort.Session, face []float32) ([]float32, error) {
	tensor, err := ort.NewTensorValue(m.rt, face, []int64{1, 3, sfaceSide, sfaceSide})
	if err != nil {
		return nil, err
	}
	defer tensor.Close()
	outs, err := s.Run(context.Background(), map[string]*ort.Value{"data": tensor})
	runtime.KeepAlive(face)
	if err != nil {
		return nil, err
	}
	defer func() {
		for _, v := range outs {
			v.Close()
		}
	}()
	v, ok := outs["fc1"]
	if !ok {
		return nil, errors.New("sface: no output fc1")
	}
	vec, _, err := ort.GetTensorData[float32](v)
	if err != nil {
		return nil, err
	}
	return normalize(vec), nil
}

func clamp01(v float32) float32 { return min(max(v, 0), 1) }

// nms keeps the best-scoring face of every overlapping set (IoU above thr).
func nms(faces []detectedFace, thr float32) []detectedFace {
	sort.Slice(faces, func(i, j int) bool { return faces[i].Score > faces[j].Score })
	var keep []detectedFace
	for _, f := range faces {
		ok := true
		for _, k := range keep {
			if iou(f, k) > thr {
				ok = false
				break
			}
		}
		if ok {
			keep = append(keep, f)
		}
	}
	return keep
}

func iou(a, b detectedFace) float32 {
	x1, y1 := max(a.X, b.X), max(a.Y, b.Y)
	x2, y2 := min(a.X+a.W, b.X+b.W), min(a.Y+a.H, b.Y+b.H)
	if x2 <= x1 || y2 <= y1 {
		return 0
	}
	inter := (x2 - x1) * (y2 - y1)
	return inter / (a.W*a.H + b.W*b.H - inter)
}

func normalize(v []float32) []float32 {
	var sum float64
	for _, x := range v {
		sum += float64(x) * float64(x)
	}
	n := float32(math.Sqrt(sum))
	if n == 0 {
		return v
	}
	out := make([]float32, len(v))
	for i, x := range v {
		out[i] = x / n
	}
	return out
}

func dot(a, b []float32) float32 {
	var s float32
	for i := range min(len(a), len(b)) {
		s += a[i] * b[i]
	}
	return s
}
