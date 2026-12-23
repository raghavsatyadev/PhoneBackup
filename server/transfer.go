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

	partSuffix       = ".pbpart"
	legacyPartSuffix = ".part"
)

// RunTransferEngine runs or resumes a backup transfer.
func RunTransferEngine(ctx context.Context, status *BackupStatus, onProgress func(*BackupStatus)) error {
	status.mu.Lock()
	if ctx.Err() != nil || status.Status == StatusCancelled {
		status.mu.Unlock()
		return context.Canceled
	}
	status.Status = StatusRunning
	status.Error = ""
	status.mu.Unlock()
	if onProgress != nil {
		onProgress(status)
	}

	if err := verifyDeviceForTransfer(status); err != nil {
		status.mu.Lock()
		status.Status = StatusFailed
		status.Error = err.Error()
		status.mu.Unlock()
		saveStatusOrRecordError(status)
		if onProgress != nil {
			onProgress(status)
		}
		return err
	}

	status.mu.Lock()
	hasFiles := len(status.Files) > 0
	status.mu.Unlock()
	if hasFiles {
		reconcileStatusFiles(status)
	}
	saveStatusOrRecordError(status)

	var failedSources []string
	status.mu.Lock()
	needScan := len(status.Files) == 0 || status.NeedsScan
	status.mu.Unlock()

	if needScan {
		var err error
		failedSources, err = scanAndMergeSources(ctx, status, onProgress)
		if err != nil {
			if ctx.Err() != nil {
				status.mu.Lock()
				if status.Status != StatusCancelled {
					status.Status = StatusPaused
				}
				status.mu.Unlock()
				saveStatusOrRecordError(status)
				if onProgress != nil {
					onProgress(status)
				}
			}
			return err
		}
	}

	// Transfer loop
	processedSinceSave := 0
	var sessionNetBytes int64
	var lastSampleBytes int64
	var smoothedSpeed float64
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

	for {
		status.mu.Lock()
		files := append([]*FileItem(nil), status.Files...)
		activeSerial := status.ActiveSerial
		status.mu.Unlock()

		handledInPass := 0
		for idx, item := range files {
			status.mu.Lock()
			itemStatus := item.Status
			itemLocalPath := item.LocalPath
			itemRemotePath := item.RemotePath
			itemSize := item.Size
			itemSizeUnknown := item.SizeUnknown
			status.mu.Unlock()

			partPath := itemLocalPath + partSuffix
			select {
			case <-ctx.Done():
				status.mu.Lock()
				if status.Status != StatusCancelled {
					status.Status = StatusPaused
				}
				if item.Status == FileRunning {
					item.Status = FilePending
				}
				status.CurrentFile = ""
				status.CurrentFileSize = 0
				status.CurrentFileDone = 0
				status.SpeedBps = 0
				status.EtaSeconds = 0
				status.mu.Unlock()
				_ = os.Remove(partPath)
				saveStatusOrRecordError(status)
				if onProgress != nil {
					onProgress(status)
				}
				return ctx.Err()
			default:
			}

			if itemStatus == FileDone || itemStatus == FileSkipped {
				continue
			}
			handledInPass++

			// Incremental check (B15 / D2): if a local file exists with matching size (or unknown remote size),
			// verify by hash when available; never skip on hash timeout or unknown size without hash.
			if fi, err := os.Stat(itemLocalPath); err == nil && fi.Mode().IsRegular() && (fi.Size() == itemSize || itemSizeUnknown) {
				matched := !itemSizeUnknown
				integrity := "size"
				hashVal := ""
				rh, herr := GetRemoteHashContext(ctx, activeSerial, itemRemotePath)
				if ctx.Err() != nil {
					status.mu.Lock()
					if status.Status != StatusCancelled {
						status.Status = StatusPaused
					}
					status.CurrentFile = ""
					status.CurrentFileSize = 0
					status.CurrentFileDone = 0
					status.SpeedBps = 0
					status.EtaSeconds = 0
					status.mu.Unlock()
					saveStatusOrRecordError(status)
					if onProgress != nil {
						onProgress(status)
					}
					return ctx.Err()
				}
				if herr != nil {
					matched = false
				} else if rh != nil && rh.Hash != "" {
					if lh, lerr := ComputeLocalHash(itemLocalPath, rh.Algorithm); lerr == nil {
						if lh == rh.Hash {
							matched = true
							integrity = "verified"
							hashVal = rh.Hash
						} else {
							// Same size, different content: do not skip; pull to a unique sibling path (B5).
							matched = false
						}
					} else {
						matched = false
					}
				}
				if matched {
					actualSize := fi.Size()
					status.mu.Lock()
					if item.SizeUnknown || item.Size != actualSize {
						status.TotalBytes += actualSize - item.Size
						item.Size = actualSize
						item.SizeUnknown = false
					}
					item.Status = FileDone
					item.Integrity = integrity
					if hashVal != "" {
						item.Hash = hashVal
					}
					status.DoneFiles++
					status.DoneBytes += actualSize
					remainingBytes := status.TotalBytes - status.DoneBytes
					if smoothedSpeed > 1024 && remainingBytes > 0 {
						status.EtaSeconds = int64(float64(remainingBytes) / smoothedSpeed)
					}
					status.mu.Unlock()
					status.AppendLog("verified", itemRemotePath, actualSize, "")

					processedSinceSave++
					if processedSinceSave%20 == 0 {
						saveStatusOrRecordError(status)
					}
					if onProgress != nil {
						onProgress(status)
					}
					continue
				}
			}

			_ = os.Remove(partPath)

			status.mu.Lock()
			item.Status = FileRunning
			status.CurrentFile = itemRemotePath
			status.CurrentFileSize = itemSize
			status.CurrentFileDone = 0
			status.mu.Unlock()
			if onProgress != nil {
				onProgress(status)
			}

			stopMonitor := make(chan struct{})
			monitorDone := make(chan struct{})
			go func(p string) {
				defer close(monitorDone)
				ticker := time.NewTicker(400 * time.Millisecond)
				defer ticker.Stop()
				for {
					select {
					case <-stopMonitor:
						return
					case <-ticker.C:
						if fi, err := os.Stat(p); err == nil {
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
			}(partPath)

			var pullErr error
			for attempt := 1; attempt <= 3; attempt++ {
				pullErr = PullFile(ctx, activeSerial, itemRemotePath, partPath)
				if pullErr == nil || ctx.Err() != nil {
					break
				}
				if !isDeviceConnected(activeSerial) {
					break
				}
				time.Sleep(1 * time.Second)
			}

			close(stopMonitor)
			<-monitorDone

			if ctx.Err() != nil {
				_ = os.Remove(partPath)
				status.mu.Lock()
				if status.Status != StatusCancelled {
					status.Status = StatusPaused
				}
				item.Status = FilePending
				status.CurrentFile = ""
				status.CurrentFileSize = 0
				status.CurrentFileDone = 0
				status.SpeedBps = 0
				status.EtaSeconds = 0
				status.mu.Unlock()
				saveStatusOrRecordError(status)
				if onProgress != nil {
					onProgress(status)
				}
				return ctx.Err()
			}

			// B12: if the phone was unplugged, pause cleanly and leave this and remaining files Pending.
			if pullErr != nil && !isDeviceConnected(activeSerial) {
				_ = os.Remove(partPath)
				status.mu.Lock()
				item.Status = FilePending
				status.Status = StatusPaused
				status.Error = fmt.Sprintf("Device [%s] disconnected; reconnect and resume", activeSerial)
				status.CurrentFile = ""
				status.CurrentFileSize = 0
				status.CurrentFileDone = 0
				status.SpeedBps = 0
				status.EtaSeconds = 0
				status.mu.Unlock()
				status.AppendLog("failed", itemRemotePath, itemSize, "device disconnected; paused")
				saveStatusOrRecordError(status)
				if onProgress != nil {
					onProgress(status)
				}
				return fmt.Errorf("device [%s] disconnected", activeSerial)
			}

			var actualSize int64
			if pullErr == nil {
				if fi, serr := os.Stat(partPath); serr != nil {
					pullErr = serr
				} else if itemSize > 0 && !itemSizeUnknown && fi.Size() != itemSize {
					pullErr = fmt.Errorf("size mismatch after pull: got %d bytes, expected %d", fi.Size(), itemSize)
				} else {
					actualSize = fi.Size()
					// B5 (D1): never overwrite an existing local file; skip duplicate if byte-identical, else save as "name (2).ext".
					destPath := itemLocalPath
					if _, existErr := os.Stat(destPath); existErr == nil {
						if filesEqual(partPath, destPath) {
							_ = os.Remove(partPath)
						} else {
							destPath = pickUniqueBackupPath(destPath)
							if rerr := os.Rename(partPath, destPath); rerr != nil {
								pullErr = fmt.Errorf("failed to move completed file into place: %w", rerr)
							}
						}
					} else if rerr := os.Rename(partPath, destPath); rerr != nil {
						pullErr = fmt.Errorf("failed to move completed file into place: %w", rerr)
					}
					if pullErr == nil && destPath != itemLocalPath {
						status.mu.Lock()
						item.LocalPath = destPath
						status.mu.Unlock()
					}
				}
			}

			if pullErr != nil {
				_ = os.Remove(partPath)
				status.mu.Lock()
				item.Status = FileFailed
				item.Error = pullErr.Error()
				item.Integrity = "failed"
				status.FailedFiles++
				status.mu.Unlock()
				status.AppendLog("failed", itemRemotePath, itemSize, pullErr.Error())
				fmt.Printf("\n✗ Failed: %s: %v\n", itemRemotePath, pullErr)
			} else {
				status.mu.Lock()
				if item.SizeUnknown || item.Size != actualSize {
					status.TotalBytes += actualSize - item.Size
					item.Size = actualSize
					item.SizeUnknown = false
				}
				item.Status = FileDone
				item.Integrity = "size"
				status.DoneFiles++
				status.DoneBytes += actualSize
				sessionNetBytes += actualSize
				status.CurrentFileDone = actualSize
				status.mu.Unlock()
				status.AppendLog("done", itemRemotePath, actualSize, "")
			}

			sampleSpeed(0)
			processedSinceSave++
			if processedSinceSave%10 == 0 || idx == len(files)-1 {
				saveStatusOrRecordError(status)
			}
			if onProgress != nil {
				onProgress(status)
			}
		}

		// If RetryFailed re-queued items during the run, process them in another pass before finishing.
		status.mu.Lock()
		hasPending := false
		for _, f := range status.Files {
			if f.Status == FilePending {
				hasPending = true
				break
			}
		}
		status.mu.Unlock()
		if !hasPending || handledInPass == 0 || ctx.Err() != nil {
			break
		}
	}

	status.mu.Lock()
	status.CurrentFile = ""
	status.CurrentFileSize = 0
	status.CurrentFileDone = 0
	status.SpeedBps = 0
	status.EtaSeconds = 0
	hasPending := false
	for _, f := range status.Files {
		if f.Status == FilePending {
			hasPending = true
			break
		}
	}
	if len(failedSources) > 0 {
		// B2: partial scan never ends as Completed.
		status.Status = StatusFailed
		status.Error = "partial scan failed for: " + strings.Join(failedSources, ", ")
	} else if status.FailedFiles > 0 {
		status.Status = StatusFailed
	} else if hasPending {
		status.Status = StatusPaused
	} else {
		status.Status = StatusCompleted
	}
	status.mu.Unlock()
	saveStatusOrRecordError(status)
	if onProgress != nil {
		onProgress(status)
	}
	if len(failedSources) > 0 {
		return fmt.Errorf("partial scan failed for: %s", strings.Join(failedSources, ", "))
	}
	return nil
}
