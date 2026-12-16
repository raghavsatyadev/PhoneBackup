package main

import (
	"encoding/json"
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
	RemotePath string `json:"remote_path"`
	RemoteBase string `json:"remote_base,omitempty"`
	LocalPath  string `json:"local_path"`
	Size       int64  `json:"size"`
	Status     string `json:"status"`
	Hash       string `json:"hash,omitempty"`
	Integrity  string `json:"integrity,omitempty"` // 'verified' | 'failed'
	Error      string `json:"error,omitempty"`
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
	Files           []*FileItem  `json:"files,omitempty"`

	mu sync.Mutex `json:"-"`
}

// ToSummary returns a lightweight map representation of the transfer state without the large file catalog.
func (s *BackupStatus) ToSummary() map[string]interface{} {
	s.mu.Lock()
	defer s.mu.Unlock()

	return map[string]interface{}{
		"version":           s.Version,
		"id":                s.ID,
		"active_serial":     s.ActiveSerial,
		"known_serials":     s.DeviceSerials,
		"device_model":      s.DeviceModel,
		"sources":           s.Sources,
		"remote_dirs":       s.RemoteDirs,
		"remote_dir":        s.RemoteDir,
		"local_dir":         s.LocalDir,
		"filters":           s.Filters,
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
		"recent_logs":       s.RecentLogs,
		"failed_list":       s.FailedList,
		"catalog_file":      s.CatalogFile,
	}
}

// ComputeLocalPath maps an Android remote path to a local PC path, preserving folder hierarchy.
func ComputeLocalPath(remoteBase, remotePath, localBase string) string {
	if remotePath == remoteBase {
		return filepath.Join(localBase, path.Base(remotePath))
	}

	relative := remotePath
	if strings.HasPrefix(remotePath, remoteBase) {
		relative = strings.TrimPrefix(remotePath, remoteBase)
	}
	relative = strings.TrimPrefix(relative, "/")

	baseName := path.Base(remoteBase)
	if baseName == "" || remoteBase == "/" || remoteBase == "/sdcard" || remoteBase == "/storage/emulated/0" {
		return filepath.Join(localBase, filepath.FromSlash(relative))
	}
	return filepath.Join(localBase, baseName, filepath.FromSlash(relative))
}
