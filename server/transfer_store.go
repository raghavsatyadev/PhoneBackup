package main

import (
	"encoding/json"
	"fmt"
	"os"
	"path/filepath"
	"strings"
	"time"
)

// LoadStatusFile reads phonebackup_status.json from disk.
func LoadStatusFile(target string) (*BackupStatus, error) {
	target = strings.TrimSpace(target)
	target = strings.Trim(target, `"'`)
	if target == "" {
		return nil, fmt.Errorf("status file path cannot be empty")
	}

	statusPath := filepath.Clean(filepath.FromSlash(target))
	if fi, err := os.Stat(statusPath); err == nil && fi.IsDir() {
		logsStatus := filepath.Join(statusPath, "logs", "phonebackup_status.json")
		if _, err := os.Stat(logsStatus); err == nil {
			statusPath = logsStatus
		} else {
			statusPath = filepath.Join(statusPath, "phonebackup_status.json")
		}
	}

	raw, err := os.ReadFile(statusPath)
	if err != nil {
		// Fallback candidates: check if target was a folder containing backup json or if path was parent
		candidates := []string{
			filepath.Join(statusPath, "logs", "phonebackup_status.json"),
			filepath.Join(statusPath, "phonebackup_status.json"),
			filepath.Join(statusPath, "backup_status.json"),
			filepath.Join(filepath.Dir(statusPath), "logs", "phonebackup_status.json"),
			filepath.Join(filepath.Dir(statusPath), "phonebackup_status.json"),
		}
		for _, c := range candidates {
			if r, err2 := os.ReadFile(c); err2 == nil {
				raw = r
				statusPath = c
				err = nil
				break
			}
		}
	}
	if err != nil {
		return nil, fmt.Errorf("could not read status file %s: %w", statusPath, err)
	}

	var status BackupStatus
	if err := json.Unmarshal(raw, &status); err != nil {
		return nil, fmt.Errorf("invalid json in %s: %w", statusPath, err)
	}

	var camelFallback struct {
		DeviceSerial    string      `json:"deviceSerial"`
		DeviceSerials   []string    `json:"deviceSerials"`
		DeviceModel     string      `json:"deviceModel"`
		DeviceID        string      `json:"deviceId"`
		RemoteDirs      []string    `json:"remoteDirs"`
		RemoteDir       string      `json:"remoteDir"`
		LocalDir        string      `json:"localDir"`
		TotalFiles      int         `json:"totalFiles"`
		DoneFiles       int         `json:"doneFiles"`
		SkippedFiles    int         `json:"skippedFiles"`
		FailedFiles     int         `json:"failedFiles"`
		TotalBytes      int64       `json:"totalBytes"`
		DoneBytes       int64       `json:"doneBytes"`
		CreatedAt       string      `json:"createdAt"`
		UpdatedAt       string      `json:"updatedAt"`
		CurrentFile     string      `json:"currentFile"`
		CurrentFileSize int64       `json:"currentFileSize"`
		CurrentFileDone int64       `json:"currentFileDone"`
		SpeedBps        float64     `json:"speedBps"`
		EtaSeconds      int64       `json:"etaSeconds"`
		RecentLogs      []LogEntry  `json:"recentLogs"`
		FailedList      []*FileItem `json:"failedList"`
		CatalogFile     string      `json:"catalogFile"`
	}
	_ = json.Unmarshal(raw, &camelFallback)

	var legacyFallback struct {
		ActiveSerial  string   `json:"active_serial"`
		DeviceSerial  string   `json:"device_serial"`
		DeviceID      string   `json:"device_id"`
		DeviceSerials []string `json:"known_serials"`
		LocalDir      string   `json:"local_dir"`
	}
	_ = json.Unmarshal(raw, &legacyFallback)

	if status.LocalDir == "" {
		if legacyFallback.LocalDir != "" {
			status.LocalDir = legacyFallback.LocalDir
		} else if camelFallback.LocalDir != "" {
			status.LocalDir = camelFallback.LocalDir
		}
	}
	if status.ActiveSerial == "" {
		if legacyFallback.ActiveSerial != "" {
			status.ActiveSerial = legacyFallback.ActiveSerial
		} else if legacyFallback.DeviceSerial != "" {
			status.ActiveSerial = legacyFallback.DeviceSerial
		} else if legacyFallback.DeviceID != "" {
			status.ActiveSerial = legacyFallback.DeviceID
		} else if camelFallback.DeviceSerial != "" {
			status.ActiveSerial = camelFallback.DeviceSerial
		} else if camelFallback.DeviceID != "" {
			status.ActiveSerial = camelFallback.DeviceID
		}
	}
	if len(status.DeviceSerials) == 0 {
		if len(legacyFallback.DeviceSerials) > 0 {
			status.DeviceSerials = legacyFallback.DeviceSerials
		} else if len(camelFallback.DeviceSerials) > 0 {
			status.DeviceSerials = camelFallback.DeviceSerials
		}
	}
	if status.TotalFiles == 0 && camelFallback.TotalFiles > 0 {
		status.TotalFiles = camelFallback.TotalFiles
	}
	if status.DoneFiles == 0 && camelFallback.DoneFiles > 0 {
		status.DoneFiles = camelFallback.DoneFiles
	}
	if status.TotalBytes == 0 && camelFallback.TotalBytes > 0 {
		status.TotalBytes = camelFallback.TotalBytes
	}
	if status.DoneBytes == 0 && camelFallback.DoneBytes > 0 {
		status.DoneBytes = camelFallback.DoneBytes
	}
	if status.DeviceModel == "" && camelFallback.DeviceModel != "" {
		status.DeviceModel = camelFallback.DeviceModel
	}
	if status.CatalogFile == "" && camelFallback.CatalogFile != "" {
		status.CatalogFile = camelFallback.CatalogFile
	}
	if len(status.Sources) == 0 && len(camelFallback.RemoteDirs) > 0 {
		status.Sources = camelFallback.RemoteDirs
	}

	if len(status.Sources) == 0 && len(status.RemoteDirs) > 0 {
		status.Sources = status.RemoteDirs
	} else if len(status.Sources) == 0 && status.RemoteDir != "" {
		status.Sources = strings.Split(status.RemoteDir, ",")
	}

	actualDir := filepath.Dir(statusPath)
	if strings.EqualFold(filepath.Base(actualDir), "logs") {
		actualDir = filepath.Dir(actualDir)
	}
	if abs, absErr := filepath.Abs(actualDir); absErr == nil {
		actualDir = abs
	}
	storedLocalDir := status.LocalDir
	if status.LocalDir == "" {
		status.LocalDir = actualDir
	}

	// Ensure DeviceSerials includes ActiveSerial
	if status.ActiveSerial != "" {
		hasSerial := false
		for _, s := range status.DeviceSerials {
			if s == status.ActiveSerial {
				hasSerial = true
				break
			}
		}
		if !hasSerial {
			status.DeviceSerials = append(status.DeviceSerials, status.ActiveSerial)
		}
	}

	// If files list was split into logs/files_catalog.json, load it (prefer actualDir so moved folders find their own catalog)
	if len(status.Files) == 0 {
		candidates := []string{
			filepath.Join(actualDir, "logs", "files_catalog.json"),
			filepath.Join(actualDir, "files_catalog.json"),
			filepath.Join(filepath.Dir(statusPath), "logs", "files_catalog.json"),
			filepath.Join(filepath.Dir(statusPath), "files_catalog.json"),
			filepath.Join(status.LocalDir, "logs", "files_catalog.json"),
			filepath.Join(status.LocalDir, "files_catalog.json"),
		}
		for _, cp := range candidates {
			if rawCatalog, err := os.ReadFile(cp); err == nil {
				var files []*FileItem
				if err := json.Unmarshal(rawCatalog, &files); err == nil && len(files) > 0 {
					if files[0].RemotePath != "" {
						status.Files = files
						status.CatalogFile = cp
						break
					}
				}
			}
		}
	}

	if len(status.Files) > 0 && status.Files[0].RemotePath == "" {
		status.Files = nil
	}

	// If failedList was split into logs/failed_files.json, load it
	if len(status.FailedList) == 0 {
		failedCandidates := []string{
			filepath.Join(actualDir, "logs", "failed_files.json"),
			filepath.Join(actualDir, "failed_files.json"),
			filepath.Join(filepath.Dir(statusPath), "logs", "failed_files.json"),
			filepath.Join(filepath.Dir(statusPath), "failed_files.json"),
			filepath.Join(status.LocalDir, "logs", "failed_files.json"),
			filepath.Join(status.LocalDir, "failed_files.json"),
		}
		for _, fp := range failedCandidates {
			if rawFailed, err := os.ReadFile(fp); err == nil {
				var failed []*FileItem
				if err := json.Unmarshal(rawFailed, &failed); err == nil && len(failed) > 0 {
					status.FailedList = failed
					if status.FailedFiles == 0 {
						status.FailedFiles = len(failed)
					}
					break
				}
			}
		}
	}

	// B9: if the backup folder was moved/renamed on disk, rebase LocalDir and catalog paths to actualDir.
	if storedLocalDir != "" && !sameCleanPath(storedLocalDir, actualDir) {
		rebaseBackupPaths(&status, storedLocalDir, actualDir)
	}
	status.LocalDir = actualDir

	// A status loaded from disk cannot still be actively running or scanning.
	if status.Status == StatusRunning || status.Status == StatusScanning {
		status.Status = StatusPaused
	}

	return &status, nil
}

func sameCleanPath(a, b string) bool {
	ca, cb := filepath.Clean(a), filepath.Clean(b)
	return strings.EqualFold(ca, cb)
}

func rebaseLocalPath(p, oldRoot, newRoot string) string {
	if p == "" {
		return p
	}
	cleanOld := filepath.Clean(oldRoot)
	cleanP := filepath.Clean(p)
	if strings.EqualFold(cleanP, cleanOld) {
		return newRoot
	}
	prefix := cleanOld + string(filepath.Separator)
	if len(cleanP) > len(prefix) && strings.EqualFold(cleanP[:len(prefix)], prefix) {
		rel := cleanP[len(prefix):]
		return filepath.Join(newRoot, rel)
	}
	return p
}

func rebaseBackupPaths(status *BackupStatus, oldRoot, newRoot string) {
	for _, f := range status.Files {
		if f != nil {
			f.LocalPath = rebaseLocalPath(f.LocalPath, oldRoot, newRoot)
		}
	}
	for _, f := range status.FailedList {
		if f != nil {
			f.LocalPath = rebaseLocalPath(f.LocalPath, oldRoot, newRoot)
		}
	}
}

// AddDeviceSerial makes newSerial (an adb serial: USB or ip:port) the active connection and remembers it.
func (s *BackupStatus) AddDeviceSerial(newSerial string) {
	s.mu.Lock()
	s.ActiveSerial = newSerial
	s.mu.Unlock()
	s.AddKnownSerial(newSerial)
}

// AddKnownSerial remembers another ID for this device, such as its hardware serial (ro.serialno),
// without making it active: adb only takes the serial it lists, which differs on Wi-Fi and emulators.
func (s *BackupStatus) AddKnownSerial(newSerial string) {
	s.mu.Lock()
	defer s.mu.Unlock()

	has := false
	for _, x := range s.DeviceSerials {
		if x == newSerial {
			has = true
			break
		}
	}
	if !has {
		s.DeviceSerials = append(s.DeviceSerials, newSerial)
	}
}

// MatchesDevice checks if a connected serial or hardware ID belongs to this backup.
// Transient serials (Wi-Fi ip:port or emulator-*) can be reused by a different device,
// so when a hardware serial is already stored, a different hardwareID is a mismatch.
func (s *BackupStatus) MatchesDevice(serial string, hardwareID string) bool {
	s.mu.Lock()
	defer s.mu.Unlock()

	if isTransientSerial(serial) && hardwareID != "" && s.hasStoredHardwareSerialLocked() {
		return s.hasSerialLocked(hardwareID)
	}
	if s.hasSerialLocked(serial) {
		return true
	}
	return hardwareID != "" && s.hasSerialLocked(hardwareID)
}

// Save writes the lightweight status checkpoint in phonebackup_status.json and the full file catalog in logs/files_catalog.json.
func (s *BackupStatus) Save() error {
	s.mu.Lock()
	defer s.mu.Unlock()

	if s.LocalDir == "" {
		return fmt.Errorf("localDir is empty")
	}
	if err := os.MkdirAll(s.LocalDir, 0755); err != nil {
		return err
	}

	logsDir := filepath.Join(s.LocalDir, "logs")
	if err := os.MkdirAll(logsDir, 0755); err != nil {
		return err
	}

	// Always sync FailedList with current failed files
	var failed []*FileItem
	for _, f := range s.Files {
		if f.Status == FileFailed {
			failed = append(failed, f)
		}
	}
	s.FailedList = failed
	s.FailedFiles = len(failed)
	s.CatalogFile = filepath.Join("logs", "files_catalog.json")
	s.UpdatedAt = time.Now().UTC().Format(time.RFC3339)

	// 1. Write logs/files_catalog.json (contains all file paths, sizes, hashes, and statuses)
	if len(s.Files) > 0 {
		catalogPath := filepath.Join(logsDir, "files_catalog.json")
		rawCatalog, err := json.MarshalIndent(s.Files, "", "  ")
		if err != nil {
			return err
		}
		if err := writeFileAtomic(catalogPath, rawCatalog, 0644); err != nil {
			return err
		}
	}

	// 2. Write logs/failed_files.json (contains current failed files for fast inspection)
	failedPath := filepath.Join(logsDir, "failed_files.json")
	rawFailed, err := json.MarshalIndent(s.FailedList, "", "  ")
	if err != nil {
		return err
	}
	if err := writeFileAtomic(failedPath, rawFailed, 0644); err != nil {
		return err
	}

	// 3. Write phonebackup_status.json inside logs/ AND at root directory WITHOUT the massive files array (checkpoint < 15KB)
	// Marshal through an alias so the mutex is never copied; the nil outer Files hides the embedded one.
	type statusAlias BackupStatus
	raw, err := json.MarshalIndent(&struct {
		*statusAlias
		Files []*FileItem `json:"files,omitempty"`
	}{statusAlias: (*statusAlias)(s)}, "", "  ")
	if err != nil {
		return err
	}

	// Write inside logs/
	logsStatusPath := filepath.Join(logsDir, "phonebackup_status.json")
	if err := writeFileAtomic(logsStatusPath, raw, 0644); err != nil {
		return err
	}

	// Clean up legacy status file at root destination folder if it exists so status json is ONLY maintained inside logs/
	rootStatus := filepath.Join(s.LocalDir, "phonebackup_status.json")
	if _, statErr := os.Stat(rootStatus); statErr == nil {
		_ = os.Remove(rootStatus)
	}
	return nil
}

// AppendLog adds an activity log entry and writes to logs/activity.log.
func (s *BackupStatus) AppendLog(status, remotePath string, size int64, errStr string) {
	s.mu.Lock()
	defer s.mu.Unlock()

	now := time.Now()
	entry := LogEntry{
		Time:       now.Format("15:04:05"),
		Status:     status,
		RemotePath: remotePath,
		Size:       size,
		Error:      errStr,
	}
	s.RecentLogs = append(s.RecentLogs, entry)
	if len(s.RecentLogs) > 60 {
		s.RecentLogs = s.RecentLogs[len(s.RecentLogs)-60:]
	}

	// Append to logs/activity.log in backup destination
	if s.LocalDir != "" {
		logsDir := filepath.Join(s.LocalDir, "logs")
		_ = os.MkdirAll(logsDir, 0755)
		logPath := filepath.Join(logsDir, "activity.log")
		logLine := fmt.Sprintf("[%s] [%-8s] %s (%s)", now.Format("2006-01-02 15:04:05"), strings.ToUpper(status), remotePath, FormatBytes(size))
		if errStr != "" {
			logLine += fmt.Sprintf(" - ERROR: %s", errStr)
		}
		logLine += "\n"

		if f, err := os.OpenFile(logPath, os.O_CREATE|os.O_APPEND|os.O_WRONLY, 0644); err == nil {
			_, _ = f.WriteString(logLine)
			_ = f.Close()
		}
	}
}

// LogUserAction writes user dashboard interactions to logs/dashboard_actions.log in the backup folder.
func (s *BackupStatus) LogUserAction(action string) {
	s.mu.Lock()
	defer s.mu.Unlock()

	if s.LocalDir == "" {
		return
	}
	logsDir := filepath.Join(s.LocalDir, "logs")
	_ = os.MkdirAll(logsDir, 0755)
	logPath := filepath.Join(logsDir, "dashboard_actions.log")
	now := time.Now()
	line := fmt.Sprintf("[%s] %s\n", now.Format("2006-01-02 15:04:05"), action)

	if f, err := os.OpenFile(logPath, os.O_CREATE|os.O_APPEND|os.O_WRONLY, 0644); err == nil {
		_, _ = f.WriteString(line)
		_ = f.Close()
	}
}

// RetryFailed resets all failed files to pending state and resets counters.
func (s *BackupStatus) RetryFailed() int {
	s.mu.Lock()
	defer s.mu.Unlock()

	count := 0
	for _, f := range s.Files {
		if f.Status == FileFailed {
			f.Status = FilePending
			f.Error = ""
			f.Integrity = ""
			count++
		}
	}

	s.FailedFiles = 0
	s.FailedList = nil
	if count > 0 && s.Status == StatusFailed {
		s.Status = StatusPaused
	}
	return count
}

// FormatBytes converts bytes into human-readable representation.
func FormatBytes(b int64) string {
	const unit = 1024
	if b < unit {
		return fmt.Sprintf("%d B", b)
	}
	div, exp := int64(unit), 0
	for n := b / unit; n >= unit; n /= unit {
		div *= unit
		exp++
	}
	return fmt.Sprintf("%.2f %cB", float64(b)/float64(div), "KMGTPE"[exp])
}
