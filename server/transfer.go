package main

import (
	"context"
	"fmt"
	"os"
	"strings"
	"time"
)

// Status constants
const (
	StatusPending   = "pending"
	StatusScanning  = "scanning"
	StatusRunning   = "running"
	StatusPaused    = "paused"
	StatusCompleted = "completed"
	StatusFailed    = "failed"
	StatusCancelled = "cancelled"

	FilePending   = "pending"
	FileRunning   = "running"
	FileDone      = "done"
	FileFailed    = "failed"
	FileSkipped   = "skipped"
	FileVerifying = "verifying"
)

// RunTransferEngine runs or resumes a backup transfer.
func RunTransferEngine(ctx context.Context, status *BackupStatus, onProgress func(*BackupStatus)) error {
	status.Status = StatusRunning
	if onProgress != nil {
		onProgress(status)
	}

	// Ensure active device connection & auto-switch transport (e.g. from WiFi to USB or vice versa)
	devices, devErr := ListDevices()
	if devErr == nil && len(devices) > 0 {
		deviceActive := false
		for _, d := range devices {
			if d.Serial == status.ActiveSerial {
				deviceActive = true
				break
			}
		}

		if !deviceActive {
			// Current status.ActiveSerial is offline! Find matching connected device by HW serial or model
			for _, d := range devices {
				hw := GetDeviceHardwareSerial(d.Serial)
				if status.MatchesDevice(d.Serial, hw) {
					fmt.Printf("📱 Seamlessly switched backup connection from [%s] to active [%s] (%s)\n",
						status.ActiveSerial, d.Serial, d.Model)
					status.ActiveSerial = d.Serial
					status.AddDeviceSerial(d.Serial)
					if hw != "" {
						status.AddKnownSerial(hw)
					}
					if d.Model != "" {
						status.DeviceModel = d.Model
					}
					deviceActive = true
					_ = status.Save()
					break
				}
			}
			// If not matched by serial/HW but only 1 device is connected, associate it
			if !deviceActive && len(devices) == 1 {
				d := devices[0]
				fmt.Printf("📱 Auto-associated connected device [%s] (%s) to transfer\n", d.Serial, d.Model)
				status.ActiveSerial = d.Serial
				status.AddDeviceSerial(d.Serial)
				if d.Model != "" {
					status.DeviceModel = d.Model
				}
				_ = status.Save()
			}
		}
	}

	// Discover hardware serial (ro.serialno) & product model to uniquely identify device across USB and WiFi
	if status.ActiveSerial != "" {
		if hw := GetDeviceHardwareSerial(status.ActiveSerial); hw != "" {
			status.AddKnownSerial(hw)
		}
		if status.DeviceModel == "" {
			status.DeviceModel = GetDeviceModel(status.ActiveSerial)
		}
	}

	// Reconcile counts from existing file list if resuming
	if len(status.Files) > 0 {
		var doneBytes int64 = 0
		doneFiles := 0
		skippedFiles := 0
		failedFiles := 0
		var totalBytes int64 = 0

		for _, f := range status.Files {
			totalBytes += f.Size
			if f.Status == FileDone || (f.Status == FileSkipped && f.Integrity == "verified") {
				f.Status = FileDone
				f.Integrity = "verified"
				doneFiles++
				doneBytes += f.Size
			} else if f.Status == FileSkipped {
				skippedFiles++
			} else if f.Status == FileFailed {
				// Re-queue previously failed files so they are retried on this run
				f.Status = FilePending
				f.Error = ""
				f.Integrity = ""
			} else if f.Status == FileRunning {
				// Interrupted previously while in transit: reset to pending and remove incomplete file
				f.Status = FilePending
				if fi, err := os.Stat(f.LocalPath); err == nil && fi.Size() != f.Size {
					_ = os.Remove(f.LocalPath)
				}
			}
		}
		status.DoneFiles = doneFiles
		status.SkippedFiles = skippedFiles
		status.FailedFiles = failedFiles
		status.FailedList = nil
		status.DoneBytes = doneBytes
		status.TotalBytes = totalBytes
		status.TotalFiles = len(status.Files)
	}

	_ = status.Save()

	// If no files yet, perform scan
	if len(status.Files) == 0 {
		status.TotalFiles = 0
		status.TotalBytes = 0
		status.DoneFiles = 0
		status.DoneBytes = 0
		status.SkippedFiles = 0
		status.FailedFiles = 0
		status.Status = StatusScanning
		_ = status.Save()
		if onProgress != nil {
			onProgress(status)
		}

		for _, src := range status.Sources {
			src = strings.TrimSpace(src)
			if src == "" {
				continue
			}

			files, err := ScanDir(status.ActiveSerial, src, status.Filters.Include, func(count int) {
				status.TotalFiles += count
				if onProgress != nil {
					onProgress(status)
				}
			})
			if err != nil {
				fmt.Printf("\nWarning: failed scanning %s: %v\n", src, err)
				continue
			}

			for _, f := range files {
				item := &FileItem{
					RemotePath: f.Path,
					RemoteBase: src,
					LocalPath:  ComputeLocalPath(src, f.Path, status.LocalDir),
					Size:       f.Size,
					Status:     FilePending,
				}
				status.Files = append(status.Files, item)
				status.TotalBytes += f.Size
			}
		}

		status.TotalFiles = len(status.Files)
		status.Status = StatusRunning
		_ = status.Save()
		if onProgress != nil {
			onProgress(status)
		}
	}

	// Transfer loop
	processedSinceSave := 0
	var sessionNetBytes int64 = 0
	var lastSampleBytes int64 = 0
	var smoothedSpeed float64 = 0
	lastSpeedTime := time.Now()

	sampleSpeed := func(inFlightBytes int64) {
		now := time.Now()
		dur := now.Sub(lastSpeedTime).Seconds()
		if dur < 0.4 {
			return
		}

		currentTotal := sessionNetBytes + inFlightBytes
		diff := currentTotal - lastSampleBytes
		if diff < 0 {
			diff = 0
		}

		instantSpeed := float64(diff) / dur
		lastSpeedTime = now
		lastSampleBytes = currentTotal

		if instantSpeed > 0 {
			if smoothedSpeed <= 0 {
				smoothedSpeed = instantSpeed
			} else {
				// Exponential moving average (alpha = 0.15) for rock-steady ETA
				smoothedSpeed = (0.15 * instantSpeed) + (0.85 * smoothedSpeed)
			}
		}

		status.mu.Lock()
		status.SpeedBps = instantSpeed
		remainingBytes := status.TotalBytes - (status.DoneBytes + inFlightBytes)
		if smoothedSpeed > 1024 && remainingBytes > 0 {
			status.EtaSeconds = int64(float64(remainingBytes) / smoothedSpeed)
		} else if status.Status == StatusCompleted {
			status.EtaSeconds = 0
		}
		status.mu.Unlock()
	}

	for idx, item := range status.Files {
		select {
		case <-ctx.Done():
			status.Status = StatusPaused
			// If transfer was interrupted in the middle of this file, delete the incomplete file!
			if item.Status == FileRunning {
				item.Status = FilePending
				_ = os.Remove(item.LocalPath)
			}
			status.CurrentFile = ""
			status.CurrentFileSize = 0
			status.CurrentFileDone = 0
			status.SpeedBps = 0
			status.EtaSeconds = 0
			_ = status.Save()
			if onProgress != nil {
				onProgress(status)
			}
			return ctx.Err()
		default:
		}

		// Skip if already done or skipped
		if item.Status == FileDone || item.Status == FileSkipped {
			continue
		}

		// Incremental check: check if file already exists locally with exact same size
		if fi, err := os.Stat(item.LocalPath); err == nil {
			if item.Size > 0 && fi.Size() == item.Size {
				item.Status = FileDone
				item.Integrity = "verified"
				status.DoneFiles++
				status.DoneBytes += item.Size
				status.AppendLog("verified", item.RemotePath, item.Size, "")
				// Update ETA with remaining bytes without spiking network speed
				status.mu.Lock()
				remainingBytes := status.TotalBytes - status.DoneBytes
				if smoothedSpeed > 1024 && remainingBytes > 0 {
					status.EtaSeconds = int64(float64(remainingBytes) / smoothedSpeed)
				}
				status.mu.Unlock()

				processedSinceSave++
				if processedSinceSave%20 == 0 {
					_ = status.Save()
				}
				if onProgress != nil {
					onProgress(status)
				}
				continue
			} else {
				// File exists locally, but size does not match (was stopped/interrupted previously).
				// Delete the incomplete partial file first, then re-copy!
				_ = os.Remove(item.LocalPath)
			}
		}

		// Ensure any corrupted or partial remnant is removed before pulling
		if fi, err := os.Stat(item.LocalPath); err == nil && (fi.Size() != item.Size || item.Status != FileDone) {
			_ = os.Remove(item.LocalPath)
		}

		item.Status = FileRunning
		status.mu.Lock()
		status.CurrentFile = item.RemotePath
		status.CurrentFileSize = item.Size
		status.CurrentFileDone = 0
		status.mu.Unlock()
		if onProgress != nil {
			onProgress(status)
		}

		// Live in-flight monitor ticker: polls localPath size every 400ms while ADB pulls
		stopMonitor := make(chan struct{})
		monitorDone := make(chan struct{})

		go func() {
			defer close(monitorDone)
			ticker := time.NewTicker(400 * time.Millisecond)
			defer ticker.Stop()
			for {
				select {
				case <-stopMonitor:
					return
				case <-ticker.C:
					if fi, err := os.Stat(item.LocalPath); err == nil {
						sz := fi.Size()
						status.mu.Lock()
						status.CurrentFileDone = sz
						status.mu.Unlock()

						sampleSpeed(sz)
						if onProgress != nil {
							onProgress(status)
						}
					}
				}
			}
		}()

		// Pull file via ADB (using CREATE_NO_WINDOW so ZERO terminal flash!)
		var pullErr error
		for attempt := 1; attempt <= 3; attempt++ {
			pullErr = PullFile(ctx, status.ActiveSerial, item.RemotePath, item.LocalPath)
			if pullErr == nil || ctx.Err() != nil {
				break
			}
			time.Sleep(1 * time.Second)
		}

		close(stopMonitor)
		// Wait for the monitor to exit: it shares speed/ETA state with this loop and must not
		// call sampleSpeed or onProgress after this point.
		<-monitorDone

		if ctx.Err() != nil {
			_ = os.Remove(item.LocalPath)
			status.Status = StatusPaused
			item.Status = FilePending
			status.CurrentFile = ""
			status.CurrentFileSize = 0
			status.CurrentFileDone = 0
			status.SpeedBps = 0
			status.EtaSeconds = 0
			_ = status.Save()
			if onProgress != nil {
				onProgress(status)
			}
			return ctx.Err()
		}

		if pullErr == nil {
			// adb can exit 0 yet leave a short or still-growing copy; check against the size seen at scan time.
			if fi, serr := os.Stat(item.LocalPath); serr != nil {
				pullErr = serr
			} else if item.Size > 0 && fi.Size() != item.Size {
				pullErr = fmt.Errorf("size mismatch after pull: got %d bytes, expected %d", fi.Size(), item.Size)
			}
		}

		if pullErr != nil {
			_ = os.Remove(item.LocalPath) // Clean up any partial bytes if pull failed
			item.Status = FileFailed
			item.Error = pullErr.Error()
			item.Integrity = "failed"
			status.FailedFiles++
			status.AppendLog("failed", item.RemotePath, item.Size, pullErr.Error())
			fmt.Printf("\n✗ Failed: %s: %v\n", item.RemotePath, pullErr)
		} else {
			item.Status = FileDone
			item.Integrity = "verified"
			status.DoneFiles++
			status.DoneBytes += item.Size
			sessionNetBytes += item.Size
			status.CurrentFileDone = item.Size
			status.AppendLog("done", item.RemotePath, item.Size, "")
		}

		sampleSpeed(0)
		processedSinceSave++
		if processedSinceSave%10 == 0 || idx == len(status.Files)-1 {
			_ = status.Save()
		}
		if onProgress != nil {
			onProgress(status)
		}
	}

	status.CurrentFile = ""
	status.CurrentFileSize = 0
	status.CurrentFileDone = 0
	status.SpeedBps = 0
	status.EtaSeconds = 0
	status.Status = StatusCompleted
	_ = status.Save()
	if onProgress != nil {
		onProgress(status)
	}

	return nil
}
