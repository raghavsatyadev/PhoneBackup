package main

import (
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"path"
	"path/filepath"
	"strings"
	"sync"
)

// LogEntry represents an activity event for a single file.
type LogEntry struct {
	Time       string `json:"time"`
	Status     string `json:"status"` // 'done' | 'skipped' | 'failed'
	RemotePath string `json:"remote_path"`
	Size       int64  `json:"size"`
	Error      string `json:"error,omitempty"`
}

func (l *LogEntry) UnmarshalJSON(data []byte) error {
	type Alias LogEntry
	aux := struct {
		*Alias
		RemotePathCamel string `json:"remotePath"`
	}{
		Alias: (*Alias)(l),
	}
	if err := json.Unmarshal(data, &aux); err != nil {
		return err
	}
	if l.RemotePath == "" && aux.RemotePathCamel != "" {
		l.RemotePath = aux.RemotePathCamel
	}
	return nil
}

// FileItem represents a single file being transferred.
type FileItem struct {
	RemotePath  string `json:"remote_path"`
	RemoteBase  string `json:"remote_base,omitempty"`
	LocalPath   string `json:"local_path"`
	Size        int64  `json:"size"`
	SizeUnknown bool   `json:"size_unknown,omitempty"`
	Status      string `json:"status"`
	Hash        string `json:"hash,omitempty"`
	Integrity   string `json:"integrity,omitempty"` // 'verified' | 'failed'
	Error       string `json:"error,omitempty"`
}

func (f *FileItem) UnmarshalJSON(data []byte) error {
	type Alias FileItem
	aux := struct {
		*Alias
		RemotePathCamel string `json:"remotePath"`
		RemoteBaseCamel string `json:"remoteBase"`
		LocalPathCamel  string `json:"localPath"`
	}{
		Alias: (*Alias)(f),
	}
	if err := json.Unmarshal(data, &aux); err != nil {
		return err
	}
	if f.RemotePath == "" && aux.RemotePathCamel != "" {
		f.RemotePath = aux.RemotePathCamel
	}
	if f.RemoteBase == "" && aux.RemoteBaseCamel != "" {
		f.RemoteBase = aux.RemoteBaseCamel
	}
	if f.LocalPath == "" && aux.LocalPathCamel != "" {
		f.LocalPath = aux.LocalPathCamel
	}
	return nil
}

// BackupFilter represents inclusion/exclusion patterns.
type BackupFilter struct {
	Include []string `json:"include,omitempty"`
	Exclude []string `json:"exclude,omitempty"`
}

// BackupStatus represents the exact schema stored in phonebackup_status.json.
type BackupStatus struct {
	Version         int          `json:"version"`
	ID              string       `json:"id"`
	ActiveSerial    string       `json:"active_serial"`
	DeviceSerials   []string     `json:"known_serials,omitempty"`
	DeviceModel     string       `json:"device_model,omitempty"`
	Sources         []string     `json:"sources"`
	RemoteDirs      []string     `json:"remote_dirs,omitempty"`
	RemoteDir       string       `json:"remote_dir,omitempty"`
	LocalDir        string       `json:"local_dir"`
	Filters         BackupFilter `json:"filters,omitempty"`
	Status          string       `json:"status"`
	TotalFiles      int          `json:"total_files"`
	DoneFiles       int          `json:"done_files"`
	SkippedFiles    int          `json:"skipped_files"`
	FailedFiles     int          `json:"failed_files"`
	TotalBytes      int64        `json:"total_bytes"`
	DoneBytes       int64        `json:"done_bytes"`
	CreatedAt       string       `json:"created_at"`
	UpdatedAt       string       `json:"updated_at"`
	Error           string       `json:"error,omitempty"`
	CurrentFile     string       `json:"current_file,omitempty"`
	CurrentFileSize int64        `json:"current_file_size,omitempty"`
	CurrentFileDone int64        `json:"current_file_done,omitempty"`
	SpeedBps        float64      `json:"speed_bps,omitempty"`
	EtaSeconds      int64        `json:"eta_seconds,omitempty"`
	RecentLogs      []LogEntry   `json:"recent_logs,omitempty"`
	FailedList      []*FileItem  `json:"failed_list,omitempty"`
	CatalogFile     string       `json:"catalog_file,omitempty"`
	NeedsScan       bool         `json:"needs_scan,omitempty"`
	Files           []*FileItem  `json:"files,omitempty"`

	mu sync.Mutex `json:"-"`
}

func isTransientSerial(serial string) bool {
	return strings.Contains(serial, ":") || strings.HasPrefix(serial, "emulator-")
}

func (s *BackupStatus) hasSerialLocked(id string) bool {
	if id == "" {
		return false
	}
	if s.ActiveSerial == id {
		return true
	}
	for _, x := range s.DeviceSerials {
		if x == id {
			return true
		}
	}
	return false
}

func (s *BackupStatus) hasStoredHardwareSerialLocked() bool {
	if s.ActiveSerial != "" && !isTransientSerial(s.ActiveSerial) {
		return true
	}
	for _, x := range s.DeviceSerials {
		if x != "" && !isTransientSerial(x) {
			return true
		}
	}
	return false
}

// SwitchDevice replaces the backup's device identity after user confirmation and resets
// Done/Skipped entries to Pending so the previous phone's files never hide the new phone's files.
func (s *BackupStatus) SwitchDevice(newSerial, newModel string) {
	s.mu.Lock()
	defer s.mu.Unlock()

	s.ActiveSerial = newSerial
	s.DeviceSerials = []string{newSerial}
	s.DeviceModel = newModel
	for _, f := range s.Files {
		if f.Status == FileDone || f.Status == FileSkipped {
			f.Status = FilePending
			f.Integrity = ""
			f.Hash = ""
			f.Error = ""
		}
	}
	s.DoneFiles = 0
	s.DoneBytes = 0
	s.SkippedFiles = 0
	s.NeedsScan = true
}

// ToSummary returns a lightweight, race-free map representation of the transfer state without the large file catalog.
func (s *BackupStatus) ToSummary() map[string]interface{} {
	s.mu.Lock()
	defer s.mu.Unlock()

	serials := append([]string(nil), s.DeviceSerials...)
	sources := append([]string(nil), s.Sources...)
	remoteDirs := append([]string(nil), s.RemoteDirs...)
	filters := BackupFilter{
		Include: append([]string(nil), s.Filters.Include...),
		Exclude: append([]string(nil), s.Filters.Exclude...),
	}
	recentLogs := append([]LogEntry(nil), s.RecentLogs...)
	var failedList []*FileItem
	if len(s.FailedList) > 0 {
		failedList = make([]*FileItem, len(s.FailedList))
		for i, f := range s.FailedList {
			if f != nil {
				cp := *f
				failedList[i] = &cp
			}
		}
	}

	return map[string]interface{}{
		"version":           s.Version,
		"id":                s.ID,
		"active_serial":     s.ActiveSerial,
		"known_serials":     serials,
		"device_model":      s.DeviceModel,
		"sources":           sources,
		"remote_dirs":       remoteDirs,
		"remote_dir":        s.RemoteDir,
		"local_dir":         s.LocalDir,
		"filters":           filters,
		"status":            s.Status,
		"total_files":       s.TotalFiles,
		"done_files":        s.DoneFiles,
		"skipped_files":     s.SkippedFiles,
		"failed_files":      s.FailedFiles,
		"total_bytes":       s.TotalBytes,
		"done_bytes":        s.DoneBytes,
		"created_at":        s.CreatedAt,
		"updated_at":        s.UpdatedAt,
		"error":             s.Error,
		"current_file":      s.CurrentFile,
		"current_file_size": s.CurrentFileSize,
		"current_file_done": s.CurrentFileDone,
		"speed_bps":         s.SpeedBps,
		"eta_seconds":       s.EtaSeconds,
		"recent_logs":       recentLogs,
		"failed_list":       failedList,
		"catalog_file":      s.CatalogFile,
	}
}

// sanitizeLocalSegment cleans one path segment so Windows accepts it (no :, ?, *, trailing dot/space, or reserved names).
func sanitizeLocalSegment(seg string) string {
	seg = unsafeNameChars.ReplaceAllString(seg, "_")
	seg = strings.TrimRight(seg, ". ")
	if seg == "" || seg == "." || seg == ".." {
		return "_"
	}
	stem := strings.ToUpper(strings.TrimSuffix(seg, filepath.Ext(seg)))
	if reservedWinNames[stem] {
		return "_" + seg
	}
	return seg
}

// ComputeSourceFolderNames maps each source path to its destination folder name.
// Existing single-source layouts keep path.Base(src); when two sources share the same base name,
// later ones get a stable hash suffix so their files never collide.
func ComputeSourceFolderNames(sources []string) map[string]string {
	out := make(map[string]string, len(sources))
	used := make(map[string]bool, len(sources))
	for _, raw := range sources {
		src := strings.TrimSpace(raw)
		if src == "" {
			continue
		}
		if _, seen := out[src]; seen {
			continue
		}
		cleanSrc := path.Clean(src)
		baseName := path.Base(cleanSrc)
		if baseName == "" || cleanSrc == "/" || cleanSrc == "/sdcard" || cleanSrc == "/storage/emulated/0" {
			out[src] = ""
			continue
		}
		safeBase := sanitizeLocalSegment(baseName)
		key := strings.ToLower(safeBase)
		if !used[key] {
			used[key] = true
			out[src] = safeBase
		} else {
			sum := sha256.Sum256([]byte(cleanSrc))
			suffixed := fmt.Sprintf("%s_%s", safeBase, hex.EncodeToString(sum[:3]))
			used[strings.ToLower(suffixed)] = true
			out[src] = suffixed
		}
	}
	return out
}

// ComputeLocalPath maps an Android remote path to a local PC path, preserving folder hierarchy.
func ComputeLocalPath(remoteBase, remotePath, localBase string) string {
	cleanBase := path.Clean(strings.TrimSpace(remoteBase))
	baseName := path.Base(cleanBase)
	if baseName == "" || cleanBase == "/" || cleanBase == "/sdcard" || cleanBase == "/storage/emulated/0" {
		baseName = ""
	} else {
		baseName = sanitizeLocalSegment(baseName)
	}
	return ComputeLocalPathWithBase(remoteBase, remotePath, localBase, baseName)
}

// ComputeLocalPathWithBase maps an Android remote path to a local PC path using a precomputed folder name for remoteBase.
func ComputeLocalPathWithBase(remoteBase, remotePath, localBase, mappedBaseName string) string {
	if remotePath == remoteBase {
		return filepath.Join(localBase, sanitizeLocalSegment(path.Base(remotePath)))
	}

	relative := remotePath
	if strings.HasPrefix(remotePath, remoteBase) {
		relative = strings.TrimPrefix(remotePath, remoteBase)
	}
	relative = strings.TrimPrefix(relative, "/")

	rawParts := strings.Split(relative, "/")
	parts := make([]string, 0, len(rawParts)+2)
	parts = append(parts, localBase)
	if mappedBaseName != "" {
		parts = append(parts, sanitizeLocalSegment(mappedBaseName))
	}
	for _, p := range rawParts {
		if p == "" || p == "." {
			continue
		}
		parts = append(parts, sanitizeLocalSegment(p))
	}
	return filepath.Join(parts...)
}
