package main

import (
	"bufio"
	"bytes"
	"context"
	"crypto/md5"
	"crypto/sha256"
	"encoding/hex"
	"errors"
	"fmt"
	"io"
	"os"
	"path"
	"path/filepath"
	"strconv"
	"strings"
	"sync"
	"time"
)

const (
	scanStallTimeout = 5 * time.Minute
	pullStallTimeout = 5 * time.Minute
)

var errScanStalled = errors.New("adb scan stalled")

// runADBScanStream runs an adb shell command, streaming stdout lines with a stall-based timeout.
// It returns all lines read even if the command exits non-zero (e.g. permission denied on one subfolder).
func runADBScanStream(ctx context.Context, serial, shellCmd string, onLine func(string)) (int, error) {
	scanCtx, cancel := context.WithCancel(ctx)
	defer cancel()

	cmd := getADBCommand(scanCtx, "-s", serial, "shell", shellCmd)
	stdout, err := cmd.StdoutPipe()
	if err != nil {
		return 0, err
	}
	var stderr bytes.Buffer
	cmd.Stderr = &stderr

	if err := cmd.Start(); err != nil {
		return 0, err
	}

	var mu sync.Mutex
	lastActivity := time.Now()
	stalled := false
	done := make(chan struct{})
	go func() {
		ticker := time.NewTicker(10 * time.Second)
		defer ticker.Stop()
		for {
			select {
			case <-done:
				return
			case <-scanCtx.Done():
				return
			case <-ticker.C:
				mu.Lock()
				idle := time.Since(lastActivity)
				mu.Unlock()
				if idle >= scanStallTimeout {
					mu.Lock()
					stalled = true
					mu.Unlock()
					cancel()
					return
				}
			}
		}
	}()

	scanner := bufio.NewScanner(stdout)
	scanner.Buffer(make([]byte, 64*1024), 4*1024*1024)
	lines := 0
	for scanner.Scan() {
		mu.Lock()
		lastActivity = time.Now()
		mu.Unlock()
		line := strings.TrimSpace(scanner.Text())
		if line != "" {
			lines++
			onLine(line)
		}
	}
	scanErr := scanner.Err()
	waitErr := cmd.Wait()
	close(done)

	mu.Lock()
	wasStalled := stalled
	mu.Unlock()
	if wasStalled {
		return lines, fmt.Errorf("%w for %v", errScanStalled, scanStallTimeout)
	}
	if ctx.Err() != nil {
		return lines, ctx.Err()
	}
	if scanErr != nil {
		return lines, scanErr
	}
	if waitErr != nil {
		errStr := strings.TrimSpace(stderr.String())
		if errStr == "" {
			errStr = waitErr.Error()
		}
		return lines, fmt.Errorf("adb shell scan failed: %s", errStr)
	}
	return lines, nil
}

// ScanDir recursively scans a remote directory on the Android device.
func ScanDir(ctx context.Context, serial, remoteDir string, includeFilters []string, onProgress func(int)) ([]RemoteFile, error) {
	scanPath := remoteDir
	if scanPath != "" && !strings.HasSuffix(scanPath, "/") {
		scanPath += "/"
	}
	quoted := ShellQuote(scanPath)
	seen := make(map[string]int) // filePath -> index in files
	var files []RemoteFile

	parseLine := func(line string) {
		firstSpace := strings.Index(line, " ")
		var filePath string
		var fileSize int64
		sizeUnknown := false

		if firstSpace > 0 {
			szStr := line[:firstSpace]
			pStr := strings.TrimSpace(line[firstSpace+1:])
			if sz, err := strconv.ParseInt(szStr, 10, 64); err == nil && strings.HasPrefix(pStr, "/") {
				fileSize = sz
				filePath = pStr
			}
		}
		if filePath == "" {
			if !strings.HasPrefix(line, "/") {
				return
			}
			filePath = line
			sizeUnknown = true
		}

		filePath = path.Clean(filePath)

		if len(includeFilters) > 0 && !MatchesFilters(filePath, includeFilters) {
			return
		}

		if idx, exists := seen[filePath]; exists {
			if files[idx].SizeUnknown && !sizeUnknown {
				files[idx].Size = fileSize
				files[idx].SizeUnknown = false
			}
			return
		}
		seen[filePath] = len(files)
		files = append(files, RemoteFile{
			Path:        filePath,
			Size:        fileSize,
			SizeUnknown: sizeUnknown,
		})

		if onProgress != nil && len(files)%100 == 0 {
			onProgress(len(files))
		}
	}

	// Primary: find with stat to capture sizes in one pass.
	// Always propagate errors (stall, disconnect, or non-zero exit) alongside any discovered files so
	// callers never treat a partial scan as complete; only fall back to plain find if stat produced zero lines.
	statCmd := fmt.Sprintf("find %s -type f -exec stat -c '%%s %%n' {} + 2>/dev/null", quoted)
	lines, err := runADBScanStream(ctx, serial, statCmd, parseLine)
	if ctx.Err() != nil {
		return nil, ctx.Err()
	}
	if lines == 0 && err != nil && !errors.Is(err, errScanStalled) && isDeviceConnected(serial) {
		fallbackCmd := fmt.Sprintf("find %s -type f 2>/dev/null", quoted)
		_, fbErr := runADBScanStream(ctx, serial, fallbackCmd, parseLine)
		if ctx.Err() != nil {
			return nil, ctx.Err()
		}
		return files, fbErr
	}

	return files, err
}

// MatchesFilters checks if a filename matches glob patterns.
func MatchesFilters(pathStr string, patterns []string) bool {
	if len(patterns) == 0 {
		return true
	}
	base := strings.ToLower(filepath.Base(pathStr))
	for _, p := range patterns {
		p = strings.ToLower(strings.TrimSpace(p))
		if p == "" {
			continue
		}
		if matched, _ := filepath.Match(p, base); matched {
			return true
		}
		if strings.HasPrefix(p, "*.") && strings.HasSuffix(base, strings.TrimPrefix(p, "*")) {
			return true
		}
	}
	return false
}

// PullFile pulls a file from the device to local destination with NO console window flash.
// Accepts context for immediate cancellation/pause, aborts only if the temp file stops growing
// for pullStallTimeout, and deletes incomplete/partial files if aborted or failed.
func PullFile(ctx context.Context, serial, remotePath, localPath string) error {
	dir := filepath.Dir(localPath)
	if err := os.MkdirAll(dir, 0755); err != nil {
		return fmt.Errorf("failed to create directory %s: %w", dir, err)
	}

	_ = os.Remove(localPath)

	pullCtx, cancel := context.WithCancel(ctx)
	defer cancel()

	cmd := getADBCommand(pullCtx, "-s", serial, "pull", "-a", remotePath, localPath)
	var stderr bytes.Buffer
	cmd.Stderr = &stderr

	if err := cmd.Start(); err != nil {
		return fmt.Errorf("adb pull failed to start: %w", err)
	}

	var mu sync.Mutex
	stalled := false
	done := make(chan struct{})
	go func() {
		ticker := time.NewTicker(5 * time.Second)
		defer ticker.Stop()
		var lastSize int64 = -1
		lastGrowth := time.Now()
		for {
			select {
			case <-done:
				return
			case <-pullCtx.Done():
				return
			case <-ticker.C:
				var sz int64
				if fi, err := os.Stat(localPath); err == nil {
					sz = fi.Size()
				}
				if sz > lastSize {
					lastSize = sz
					lastGrowth = time.Now()
				} else if time.Since(lastGrowth) >= pullStallTimeout {
					mu.Lock()
					stalled = true
					mu.Unlock()
					cancel()
					return
				}
			}
		}
	}()

	err := cmd.Wait()
	close(done)

	if err != nil {
		_ = os.Remove(localPath)
		mu.Lock()
		wasStalled := stalled
		mu.Unlock()
		if wasStalled {
			return fmt.Errorf("adb pull stalled for %v with no progress", pullStallTimeout)
		}
		return fmt.Errorf("adb pull failed: %s (%v)", strings.TrimSpace(stderr.String()), err)
	}
	return nil
}

func isHexString(s string) bool {
	for i := 0; i < len(s); i++ {
		c := s[i]
		if !((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F')) {
			return false
		}
	}
	return len(s) > 0
}

// GetRemoteHashContext calculates hash on Android device, respecting ctx cancellation and reporting errors.
// Returns (nil, nil) only when neither sha256sum nor md5sum exists on the device.
func GetRemoteHashContext(ctx context.Context, serial, remotePath string) (*RemoteHash, error) {
	quoted := ShellQuote(remotePath)
	shellCmd := fmt.Sprintf(
		"if command -v sha256sum >/dev/null 2>&1; then echo sha256; sha256sum %s; elif command -v md5sum >/dev/null 2>&1; then echo md5; md5sum %s; else echo __NO_HASH_TOOL__; fi",
		quoted, quoted,
	)

	out, err := RunADBSerialContext(ctx, serial, 30*time.Second, "shell", shellCmd)
	if ctx.Err() != nil {
		return nil, ctx.Err()
	}
	if err != nil {
		return nil, err
	}

	trimmed := strings.TrimSpace(out)
	if trimmed == "__NO_HASH_TOOL__" {
		return nil, nil
	}

	lines := strings.Split(trimmed, "\n")
	if len(lines) < 2 {
		return nil, fmt.Errorf("remote hash command produced no digest for %s", remotePath)
	}
	algo := strings.TrimSpace(lines[0])
	fields := strings.Fields(lines[1])
	if len(fields) == 0 {
		return nil, fmt.Errorf("remote hash command produced empty digest for %s", remotePath)
	}
	digest := strings.ToLower(fields[0])
	switch algo {
	case "sha256":
		if len(digest) == 64 && isHexString(digest) {
			return &RemoteHash{Hash: digest, Algorithm: "sha256"}, nil
		}
	case "md5":
		if len(digest) == 32 && isHexString(digest) {
			return &RemoteHash{Hash: digest, Algorithm: "md5"}, nil
		}
	}
	return nil, fmt.Errorf("unexpected remote hash output (%s) for %s", algo, remotePath)
}

// GetRemoteHash calculates hash on Android device.
func GetRemoteHash(serial, remotePath string) (*RemoteHash, error) {
	return GetRemoteHashContext(context.Background(), serial, remotePath)
}

// ComputeLocalHash computes SHA-256 or MD5 for a local file.
func ComputeLocalHash(localPath, algorithm string) (string, error) {
	f, err := os.Open(localPath)
	if err != nil {
		return "", err
	}
	defer f.Close()

	if algorithm == "md5" {
		h := md5.New()
		if _, err := io.Copy(h, f); err != nil {
			return "", err
		}
		return hex.EncodeToString(h.Sum(nil)), nil
	}

	h := sha256.New()
	if _, err := io.Copy(h, f); err != nil {
		return "", err
	}
	return hex.EncodeToString(h.Sum(nil)), nil
}
