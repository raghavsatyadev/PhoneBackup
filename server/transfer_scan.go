package main

import (
	"context"
	"fmt"
	"net/http"
	"os"
	"path/filepath"
	"strings"
	"time"
)

func saveStatusOrRecordError(status *BackupStatus) {
	if err := status.Save(); err != nil {
		status.mu.Lock()
		status.Error = "failed to save status: " + err.Error()
		status.mu.Unlock()
	}
}

func isDeviceConnected(serial string) bool {
	if serial == "" {
		return false
	}
	devices, err := ListDevices()
	if err != nil {
		return false
	}
	for _, d := range devices {
		if d.Serial == serial {
			return true
		}
	}
	return false
}

// pickUniqueBackupPath returns a non-colliding sibling path "name (2).ext", "name (3).ext", ...
// so an existing backup file on the PC is never overwritten (B5 / D1).
func pickUniqueBackupPath(target string) string {
	dir := filepath.Dir(target)
	base := filepath.Base(target)
	ext := filepath.Ext(base)
	stem := strings.TrimSuffix(base, ext)
	for i := 2; i < 10000; i++ {
		candidate := filepath.Join(dir, fmt.Sprintf("%s (%d)%s", stem, i, ext))
		if _, err := os.Stat(candidate); os.IsNotExist(err) {
			return candidate
		}
	}
	return filepath.Join(dir, fmt.Sprintf("%s (%d)%s", stem, time.Now().UnixNano(), ext))
}

func matchesTargetDevice(status *BackupStatus, targetSerial string) (bool, string) {
	if targetSerial == "" {
		return true, ""
	}
	hw := ""
	if isTransientSerial(targetSerial) || !status.MatchesDevice(targetSerial, "") {
		hw = GetDeviceHardwareSerial(targetSerial)
	}
	return status.MatchesDevice(targetSerial, hw), hw
}

// applyTargetDevice checks whether targetSerial belongs to status before mutating it.
// If targetSerial is a different phone and confirm is false, it returns HTTP 409 without modifying status.
// If confirm is true, it switches the backup to targetSerial and resets Done/Skipped entries to Pending.
func applyTargetDevice(status *BackupStatus, targetSerial string, confirm bool) (switched bool, code int, expectedDevice string, msg string) {
	if targetSerial == "" {
		return false, 0, "", ""
	}
	status.mu.Lock()
	activeSerial := status.ActiveSerial
	model := status.DeviceModel
	hasIdentity := activeSerial != "" || len(status.DeviceSerials) > 0
	status.mu.Unlock()

	hw := ""
	if hasIdentity {
		var matched bool
		matched, hw = matchesTargetDevice(status, targetSerial)
		if !matched {
			expected := model
			if expected == "" {
				expected = activeSerial
			}
			if !confirm {
				return false, http.StatusConflict, expected,
					fmt.Sprintf("Device mismatch: this backup belongs to %s, not %s. Confirm to switch devices.", expected, targetSerial)
			}
			status.SwitchDevice(targetSerial, GetDeviceModel(targetSerial))
			if hw != "" {
				status.AddKnownSerial(hw)
			}
			saveStatusOrRecordError(status)
			return true, 0, expected, ""
		}
		if hw != "" {
			status.AddKnownSerial(hw)
		}
	}

	if targetSerial != activeSerial {
		status.AddDeviceSerial(targetSerial)
		if m := GetDeviceModel(targetSerial); m != "" {
			status.mu.Lock()
			status.DeviceModel = m
			status.mu.Unlock()
		}
		saveStatusOrRecordError(status)
	}
	return false, 0, "", ""
}

func reconcileStatusFiles(status *BackupStatus) {
	status.mu.Lock()
	defer status.mu.Unlock()

	knownLocal := make(map[string]bool, len(status.Files))
	for _, f := range status.Files {
		knownLocal[filepath.Clean(f.LocalPath)] = true
	}

	seenDoneLocal := make(map[string]bool, len(status.Files))
	var doneBytes, totalBytes int64
	doneFiles, skippedFiles := 0, 0

	for _, f := range status.Files {
		if f.Status == FileDone || (f.Status == FileSkipped && (f.Integrity == "verified" || f.Integrity == "size")) {
			localKey := strings.ToLower(filepath.Clean(f.LocalPath))
			// Heal old B4 collisions: a duplicate LocalPath cannot remain Done.
			if seenDoneLocal[localKey] {
				f.Status = FilePending
				f.Error = ""
				f.Integrity = ""
			} else if fi, err := os.Stat(f.LocalPath); err == nil && fi.Mode().IsRegular() && (fi.Size() == f.Size || (f.Size == 0 && f.SizeUnknown)) {
				if f.SizeUnknown {
					f.Size = fi.Size()
					f.SizeUnknown = false
				}
				f.Status = FileDone
				seenDoneLocal[localKey] = true
				doneFiles++
				doneBytes += f.Size
			} else {
				f.Status = FilePending
				f.Error = ""
				f.Integrity = ""
			}
		} else if f.Status == FileSkipped {
			skippedFiles++
		} else if f.Status == FileFailed {
			f.Status = FilePending
			f.Error = ""
			f.Integrity = ""
		} else if f.Status == FileRunning {
			f.Status = FilePending
			_ = os.Remove(f.LocalPath + partSuffix)
			legacy := f.LocalPath + legacyPartSuffix
			if !knownLocal[filepath.Clean(legacy)] {
				_ = os.Remove(legacy)
			}
		}
		totalBytes += f.Size
	}
	status.DoneFiles = doneFiles
	status.SkippedFiles = skippedFiles
	status.FailedFiles = 0
	status.FailedList = nil
	status.DoneBytes = doneBytes
	status.TotalBytes = totalBytes
	status.TotalFiles = len(status.Files)
}

func verifyDeviceForTransfer(status *BackupStatus) error {
	devices, devErr := ListDevices()
	if devErr != nil || len(devices) == 0 {
		return fmt.Errorf("no connected Android device found")
	}

	status.mu.Lock()
	activeSerial := status.ActiveSerial
	hasIdentity := activeSerial != "" || len(status.DeviceSerials) > 0
	status.mu.Unlock()

	for _, d := range devices {
		if d.Serial == activeSerial {
			hw := GetDeviceHardwareSerial(d.Serial)
			if !status.MatchesDevice(d.Serial, hw) {
				continue
			}
			if hw != "" {
				status.AddKnownSerial(hw)
			}
			status.mu.Lock()
			if status.DeviceModel == "" {
				status.DeviceModel = d.Model
				if status.DeviceModel == "" {
					status.DeviceModel = GetDeviceModel(d.Serial)
				}
			}
			status.mu.Unlock()
			return nil
		}
	}

	// Active serial is offline: allow seamless switch only if the same physical phone is connected (USB <-> Wi-Fi).
	for _, d := range devices {
		hw := GetDeviceHardwareSerial(d.Serial)
		if status.MatchesDevice(d.Serial, hw) {
			fmt.Printf("📱 Seamlessly switched backup connection from [%s] to active [%s] (%s)\n",
				activeSerial, d.Serial, d.Model)
			status.AddDeviceSerial(d.Serial)
			if hw != "" {
				status.AddKnownSerial(hw)
			}
			if d.Model != "" {
				status.mu.Lock()
				status.DeviceModel = d.Model
				status.mu.Unlock()
			}
			saveStatusOrRecordError(status)
			return nil
		}
	}

	// B13 (D4): refuse to silently switch to a different phone.
	if hasIdentity {
		return fmt.Errorf("device [%s] is not connected; refusing to switch to a different phone without confirmation", activeSerial)
	}
	return fmt.Errorf("no target device selected")
}

func scanAndMergeSources(ctx context.Context, status *BackupStatus, onProgress func(*BackupStatus)) ([]string, error) {
	status.mu.Lock()
	if ctx.Err() != nil || status.Status == StatusCancelled {
		status.mu.Unlock()
		return nil, context.Canceled
	}
	existingByRemote := make(map[string]*FileItem, len(status.Files))
	for _, f := range status.Files {
		cp := *f
		existingByRemote[f.RemotePath] = &cp
	}
	sources := append([]string(nil), status.Sources...)
	includeFilters := append([]string(nil), status.Filters.Include...)
	activeSerial := status.ActiveSerial
	localDir := status.LocalDir
	status.Status = StatusScanning
	status.mu.Unlock()

	saveStatusOrRecordError(status)
	if onProgress != nil {
		onProgress(status)
	}

	folderNames := ComputeSourceFolderNames(sources)
	var merged []*FileItem
	seenRemote := make(map[string]bool)
	seenLocal := make(map[string]bool)
	var failedSources []string

	retainUnseen := func(onlyFailed bool, failedSet map[string]bool) {
		for _, prev := range existingByRemote {
			if seenRemote[prev.RemotePath] {
				continue
			}
			if onlyFailed && prev.RemoteBase != "" && !failedSet[strings.TrimSpace(prev.RemoteBase)] {
				continue
			}
			seenRemote[prev.RemotePath] = true
			cp := *prev
			merged = append(merged, &cp)
		}
	}

	for _, src := range sources {
		src = strings.TrimSpace(src)
		if src == "" {
			continue
		}
		if ctx.Err() != nil {
			return failedSources, ctx.Err()
		}

		baseCount := len(merged)
		files, err := ScanDir(ctx, activeSerial, src, includeFilters, func(count int) {
			status.mu.Lock()
			status.TotalFiles = baseCount + count
			status.mu.Unlock()
			if onProgress != nil {
				onProgress(status)
			}
		})
		if ctx.Err() != nil {
			return failedSources, ctx.Err()
		}
		if err != nil {
			failedSources = append(failedSources, src)
			fmt.Printf("\nWarning: partial/failed scan for %s: %v\n", src, err)
			status.AppendLog("failed", src, 0, "scan error: "+err.Error())
		}

		mappedBase := folderNames[src]
		for _, f := range files {
			if seenRemote[f.Path] {
				continue
			}
			seenRemote[f.Path] = true
			if prev, ok := existingByRemote[f.Path]; ok {
				localKey := strings.ToLower(filepath.Clean(prev.LocalPath))
				sizeMatches := f.SizeUnknown || prev.Size == f.Size
				// B1: keep Done entries when size matches (or scan size is unknown) and LocalPath is unique;
				// heal old B4 collisions or changed sizes by re-queuing.
				if prev.Status == FileDone && sizeMatches && prev.LocalPath != "" && !seenLocal[localKey] {
					seenLocal[localKey] = true
					cp := *prev
					merged = append(merged, &cp)
				} else {
					localPath := prev.LocalPath
					if localPath == "" || seenLocal[localKey] {
						localPath = ComputeLocalPathWithBase(src, f.Path, localDir, mappedBase)
					}
					seenLocal[strings.ToLower(filepath.Clean(localPath))] = true
					merged = append(merged, &FileItem{
						RemotePath:  f.Path,
						RemoteBase:  src,
						LocalPath:   localPath,
						Size:        f.Size,
						SizeUnknown: f.SizeUnknown,
						Status:      FilePending,
					})
				}
			} else {
				localPath := ComputeLocalPathWithBase(src, f.Path, localDir, mappedBase)
				seenLocal[strings.ToLower(filepath.Clean(localPath))] = true
				merged = append(merged, &FileItem{
					RemotePath:  f.Path,
					RemoteBase:  src,
					LocalPath:   localPath,
					Size:        f.Size,
					SizeUnknown: f.SizeUnknown,
					Status:      FilePending,
				})
			}
		}

		// If the phone disconnected mid-scan, keep all discovered + previously known entries and pause cleanly.
		if err != nil && !isDeviceConnected(activeSerial) {
			retainUnseen(false, nil)
			status.mu.Lock()
			if status.Status != StatusCancelled {
				status.Status = StatusPaused
			}
			status.Files = merged
			status.NeedsScan = true
			status.Error = fmt.Sprintf("Device [%s] disconnected during scan; reconnect and resume", activeSerial)
			status.mu.Unlock()
			reconcileStatusFiles(status)
			saveStatusOrRecordError(status)
			if onProgress != nil {
				onProgress(status)
			}
			return failedSources, fmt.Errorf("device [%s] disconnected during scan", activeSerial)
		}
	}

	// Retain existing items for any source that failed or partially scanned so we never lose catalog history.
	if len(failedSources) > 0 {
		failedSet := make(map[string]bool, len(failedSources))
		for _, s := range failedSources {
			failedSet[s] = true
		}
		retainUnseen(true, failedSet)
	}

	status.mu.Lock()
	if ctx.Err() != nil || status.Status == StatusCancelled {
		status.mu.Unlock()
		return failedSources, context.Canceled
	}
	status.Files = merged
	status.NeedsScan = len(failedSources) > 0
	status.Status = StatusRunning
	status.mu.Unlock()

	reconcileStatusFiles(status)
	saveStatusOrRecordError(status)
	if onProgress != nil {
		onProgress(status)
	}

	if len(merged) == 0 && len(failedSources) > 0 {
		errMsg := "failed to scan source folder(s): " + strings.Join(failedSources, ", ")
		status.mu.Lock()
		status.Status = StatusFailed
		status.Error = errMsg
		status.mu.Unlock()
		saveStatusOrRecordError(status)
		if onProgress != nil {
			onProgress(status)
		}
		return failedSources, fmt.Errorf("%s", errMsg)
	}
	return failedSources, nil
}
