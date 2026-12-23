package main

import (
	"encoding/json"
	"fmt"
	"net/http"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"time"
)

func registerTransferRoutes(mux *http.ServeMux) {
	mux.HandleFunc("/api/transfer/list", handleTransferList)
	mux.HandleFunc("/api/transfer/import", requirePOST(handleTransferImport))
	mux.HandleFunc("/api/transfer/resume/", requirePOST(handleTransferResume))
	mux.HandleFunc("/api/transfer/retry-failed/", requirePOST(handleTransferRetryFailed))
	mux.HandleFunc("/api/transfer/pause/", requirePOST(handleTransferPause))
	mux.HandleFunc("/api/transfer/start", requirePOST(handleTransferStart))
	mux.HandleFunc("/api/transfer/cancel/", requirePOST(handleTransferCancel))
	mux.HandleFunc("/api/transfer/", handleTransferGet)
}

func handleTransferList(w http.ResponseWriter, r *http.Request) {
	transfersMu.RLock()
	list := make([]map[string]interface{}, 0, len(activeTransfers))
	for _, t := range activeTransfers {
		list = append(list, t.ToSummary())
	}
	transfersMu.RUnlock()
	writeUploadJSON(w, http.StatusOK, list)
}

func handleTransferImport(w http.ResponseWriter, r *http.Request) {
	var body struct {
		FilePath   string        `json:"filePath"`
		StatusData *BackupStatus `json:"statusData"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)
	if body.FilePath == "" {
		body.FilePath = strings.TrimSpace(r.URL.Query().Get("filePath"))
	}

	var status *BackupStatus

	if body.StatusData != nil && body.StatusData.LocalDir != "" {
		if live := findLiveTransferByDir(body.StatusData.LocalDir); live != nil {
			status = live
		} else {
			status = body.StatusData
			if len(status.Files) == 0 {
				candidates := []string{
					filepath.Join(status.LocalDir, "logs", "files_catalog.json"),
					filepath.Join(status.LocalDir, "files_catalog.json"),
				}
				for _, cp := range candidates {
					if rawCatalog, rerr := os.ReadFile(cp); rerr == nil {
						var files []*FileItem
						if jerr := json.Unmarshal(rawCatalog, &files); jerr == nil && len(files) > 0 {
							status.Files = files
							status.CatalogFile = cp
							break
						}
					}
				}
			}
			if status.Status == StatusRunning || status.Status == StatusScanning {
				status.Status = StatusPaused
			}
			RegisterTransfer(status)
		}
	} else if body.FilePath != "" {
		loaded, lerr := LoadStatusFile(body.FilePath)
		if lerr != nil {
			writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "Failed to parse status file: " + lerr.Error()})
			return
		}
		// B8: if this folder already has a live transfer, return it and do not overwrite.
		if live := findLiveTransferByDir(loaded.LocalDir); live != nil {
			status = live
		} else {
			status = loaded
			if status.Status == StatusRunning || status.Status == StatusScanning {
				status.Status = StatusPaused
			}
			RegisterTransfer(status)
		}
	} else {
		writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "filePath or statusData required"})
		return
	}

	summary := status.ToSummary()
	status.LogUserAction(fmt.Sprintf("User imported backup status on Dashboard from '%s' (%v files in catalog)", body.FilePath, summary["total_files"]))

	writeUploadJSON(w, http.StatusOK, map[string]interface{}{
		"success":       true,
		"id":            summary["id"],
		"transfer":      summary,
		"sources":       summary["sources"],
		"local_dir":     summary["local_dir"],
		"localDir":      summary["local_dir"],
		"filters":       summary["filters"],
		"active_serial": summary["active_serial"],
		"deviceSerial":  summary["active_serial"],
		"known_serials": summary["known_serials"],
		"deviceSerials": summary["known_serials"],
		"device_model":  summary["device_model"],
		"deviceModel":   summary["device_model"],
	})
}

func writeDeviceMismatch(w http.ResponseWriter, code int, expected, actual, msg string) {
	writeUploadJSON(w, code, map[string]string{
		"error": msg, "code": "device_mismatch", "expected_device": expected, "actual_device": actual,
	})
}

func checkStatusConflicts(id string, status *BackupStatus, targetSerial string) (int, string) {
	status.mu.Lock()
	localDir := status.LocalDir
	serial := targetSerial
	if serial == "" {
		serial = status.ActiveSerial
	}
	status.mu.Unlock()
	return checkTransferConflicts(id, localDir, serial)
}

func parseTransferTarget(r *http.Request) (string, bool) {
	var body struct {
		ActiveSerial string `json:"active_serial"`
		DeviceSerial string `json:"deviceSerial"`
		Confirm      bool   `json:"confirm"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)
	for _, v := range []string{body.ActiveSerial, body.DeviceSerial, r.URL.Query().Get("active_serial"), r.URL.Query().Get("deviceSerial")} {
		if s := strings.TrimSpace(v); s != "" {
			return s, body.Confirm || strings.EqualFold(strings.TrimSpace(r.URL.Query().Get("confirm")), "true")
		}
	}
	return "", body.Confirm || strings.EqualFold(strings.TrimSpace(r.URL.Query().Get("confirm")), "true")
}

func handleTransferResume(w http.ResponseWriter, r *http.Request) {
	id := strings.TrimPrefix(r.URL.Path, "/api/transfer/resume/")
	transfersMu.RLock()
	status, exists := activeTransfers[id]
	transfersMu.RUnlock()
	if !exists {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "transfer not found"})
		return
	}

	targetSerial, confirm := parseTransferTarget(r)

	startTransferMu.Lock()
	defer startTransferMu.Unlock()

	if isTransferRunning(id) {
		if matched, _ := matchesTargetDevice(status, targetSerial); !matched {
			writeUploadJSON(w, http.StatusConflict, map[string]string{"error": "Transfer is already running on another device. Pause it first."})
			return
		}
		writeUploadJSON(w, http.StatusOK, status.ToSummary())
		return
	}

	if code, msg := checkStatusConflicts(id, status, targetSerial); code != 0 {
		writeUploadJSON(w, code, map[string]string{"error": msg})
		return
	}

	if _, code, expected, msg := applyTargetDevice(status, targetSerial, confirm); code != 0 {
		writeDeviceMismatch(w, code, expected, targetSerial, msg)
		return
	}

	status.mu.Lock()
	serial := status.ActiveSerial
	model := status.DeviceModel
	status.Status = StatusRunning
	status.mu.Unlock()
	status.LogUserAction(fmt.Sprintf("User clicked Resume on Dashboard (target device: %s, model: %s)", serial, model))
	saveStatusOrRecordError(status)
	BroadcastTransferUpdate(status)

	startTransferEngine(status)
	writeUploadJSON(w, http.StatusOK, status.ToSummary())
}

func handleTransferRetryFailed(w http.ResponseWriter, r *http.Request) {
	id := strings.TrimPrefix(r.URL.Path, "/api/transfer/retry-failed/")
	transfersMu.RLock()
	status, exists := activeTransfers[id]
	transfersMu.RUnlock()
	if !exists {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "transfer not found"})
		return
	}

	targetSerial, confirm := parseTransferTarget(r)

	startTransferMu.Lock()
	defer startTransferMu.Unlock()

	running := isTransferRunning(id)
	if matched, _ := matchesTargetDevice(status, targetSerial); running && !matched {
		writeUploadJSON(w, http.StatusConflict, map[string]string{"error": "Transfer is already running on another device. Pause it first."})
		return
	}

	var switched bool
	if !running {
		if code, msg := checkStatusConflicts(id, status, targetSerial); code != 0 {
			writeUploadJSON(w, code, map[string]string{"error": msg})
			return
		}
		var code int
		var expected, msg string
		switched, code, expected, msg = applyTargetDevice(status, targetSerial, confirm)
		if code != 0 {
			writeDeviceMismatch(w, code, expected, targetSerial, msg)
			return
		}
	}

	retriedCount := status.RetryFailed()
	status.LogUserAction(fmt.Sprintf("User clicked Retry Failed on Dashboard (%d files re-queued)", retriedCount))
	saveStatusOrRecordError(status)
	BroadcastTransferUpdate(status)

	if (retriedCount > 0 || switched) && !running {
		status.mu.Lock()
		status.Status = StatusRunning
		status.mu.Unlock()
		BroadcastTransferUpdate(status)
		startTransferEngine(status)
	}

	writeUploadJSON(w, http.StatusOK, map[string]interface{}{
		"success":      true,
		"retriedCount": retriedCount,
		"transfer":     status.ToSummary(),
	})
}

func handleTransferPause(w http.ResponseWriter, r *http.Request) {
	id := strings.TrimPrefix(r.URL.Path, "/api/transfer/pause/")
	stopTransferEngine(id)

	transfersMu.RLock()
	status, exists := activeTransfers[id]
	transfersMu.RUnlock()
	if !exists {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "transfer not found"})
		return
	}

	status.mu.Lock()
	if status.Status != StatusCancelled {
		status.Status = StatusPaused
	}
	status.CurrentFile = ""
	status.CurrentFileSize = 0
	status.CurrentFileDone = 0
	status.SpeedBps = 0
	status.EtaSeconds = 0
	doneCount := status.DoneFiles + status.SkippedFiles
	totalCount := status.TotalFiles
	doneBytes := status.DoneBytes
	totalBytes := status.TotalBytes
	status.mu.Unlock()

	status.LogUserAction(fmt.Sprintf("User clicked Pause on Dashboard at %d/%d files (%s/%s processed)", doneCount, totalCount, FormatBytes(doneBytes), FormatBytes(totalBytes)))
	saveStatusOrRecordError(status)
	BroadcastTransferUpdate(status)

	writeUploadJSON(w, http.StatusOK, status.ToSummary())
}

func handleTransferStart(w http.ResponseWriter, r *http.Request) {
	var body struct {
		ActiveSerial string       `json:"active_serial"`
		DeviceSerial string       `json:"deviceSerial"`
		RemoteDirs   []string     `json:"remote_dirs"`
		RemoteDir    string       `json:"remote_dir"`
		Sources      []string     `json:"sources"`
		LocalDir     string       `json:"local_dir"`
		LegacyLocal  string       `json:"localDir"`
		Filters      BackupFilter `json:"filters"`
		Confirm      bool         `json:"confirm"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)

	targetSerial := strings.TrimSpace(body.ActiveSerial)
	if targetSerial == "" {
		targetSerial = strings.TrimSpace(body.DeviceSerial)
	}
	localDir := strings.TrimSpace(body.LocalDir)
	if localDir == "" {
		localDir = strings.TrimSpace(body.LegacyLocal)
	}

	sources := body.RemoteDirs
	if len(sources) == 0 {
		sources = body.Sources
	}
	if len(sources) == 0 && body.RemoteDir != "" {
		sources = strings.Split(body.RemoteDir, ",")
	}
	seenSrc := make(map[string]bool, len(sources))
	cleanedSources := make([]string, 0, len(sources))
	for _, s := range sources {
		if trimmed := strings.TrimSpace(s); trimmed != "" && !seenSrc[trimmed] {
			seenSrc[trimmed] = true
			cleanedSources = append(cleanedSources, trimmed)
		}
	}
	sources = cleanedSources

	if targetSerial == "" || len(sources) == 0 || localDir == "" {
		writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "active_serial, sources, and local_dir required"})
		return
	}

	startTransferMu.Lock()
	defer startTransferMu.Unlock()

	if code, msg := checkTransferConflicts("", localDir, targetSerial); code != 0 {
		writeUploadJSON(w, code, map[string]string{"error": msg})
		return
	}

	absLocal, absErr := filepath.Abs(localDir)
	if absErr != nil {
		absLocal = filepath.Clean(localDir)
	}

	var status *BackupStatus
	transfersMu.RLock()
	for _, existing := range activeTransfers {
		existing.mu.Lock()
		exLocal := existing.LocalDir
		existing.mu.Unlock()
		if sameCleanPath(exLocal, absLocal) {
			status = existing
			break
		}
	}
	transfersMu.RUnlock()

	if status == nil {
		if existingStatus, err := LoadStatusFile(localDir); err == nil && sameCleanPath(existingStatus.LocalDir, absLocal) && (len(existingStatus.Files) > 0 || existingStatus.ActiveSerial != "") {
			status = existingStatus
		}
	}

	if status != nil {
		if _, code, expected, msg := applyTargetDevice(status, targetSerial, body.Confirm); code != 0 {
			writeDeviceMismatch(w, code, expected, targetSerial, msg)
			return
		}
		// B1 & B10: Start always rescans and merges by remote path + size; always apply filters and sources.
		status.mu.Lock()
		status.Sources = append([]string(nil), sources...)
		status.RemoteDirs = append([]string(nil), sources...)
		status.RemoteDir = strings.Join(sources, ", ")
		status.Filters = body.Filters
		status.NeedsScan = true
		status.Status = StatusPending
		status.mu.Unlock()
		saveStatusOrRecordError(status)
	} else {
		status = &BackupStatus{
			Version:      1,
			ID:           newTransferID(),
			ActiveSerial: targetSerial,
			Sources:      sources,
			RemoteDirs:   sources,
			RemoteDir:    strings.Join(sources, ", "),
			LocalDir:     absLocal,
			Filters:      body.Filters,
			Status:       StatusPending,
			NeedsScan:    true,
			CreatedAt:    time.Now().UTC().Format(time.RFC3339),
			UpdatedAt:    time.Now().UTC().Format(time.RFC3339),
			Files:        make([]*FileItem, 0),
		}
		status.AddDeviceSerial(targetSerial)
		if hw := GetDeviceHardwareSerial(targetSerial); hw != "" {
			status.AddKnownSerial(hw)
		}
		if m := GetDeviceModel(targetSerial); m != "" {
			status.DeviceModel = m
		}
	}

	RegisterTransfer(status)
	status.mu.Lock()
	serial := status.ActiveSerial
	srcs := append([]string(nil), status.Sources...)
	status.mu.Unlock()
	status.LogUserAction(fmt.Sprintf("User initiated backup via Dashboard (device: %s, sources: %v)", serial, srcs))

	startTransferEngine(status)
	writeUploadJSON(w, http.StatusOK, status.ToSummary())
}

func handleTransferCancel(w http.ResponseWriter, r *http.Request) {
	id := strings.TrimPrefix(r.URL.Path, "/api/transfer/cancel/")
	stopTransferEngine(id)

	transfersMu.RLock()
	status, exists := activeTransfers[id]
	transfersMu.RUnlock()
	if !exists {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "transfer not found"})
		return
	}

	status.mu.Lock()
	status.Status = StatusCancelled
	doneCount := status.DoneFiles + status.SkippedFiles
	totalCount := status.TotalFiles
	status.mu.Unlock()

	status.LogUserAction(fmt.Sprintf("User clicked Cancel via Dashboard at %d/%d files", doneCount, totalCount))
	saveStatusOrRecordError(status)
	BroadcastTransferUpdate(status)

	writeUploadJSON(w, http.StatusOK, status.ToSummary())
}

func handleTransferGet(w http.ResponseWriter, r *http.Request) {
	subPath := strings.TrimPrefix(r.URL.Path, "/api/transfer/")
	parts := strings.Split(subPath, "/")
	id := parts[0]

	transfersMu.RLock()
	status, exists := activeTransfers[id]
	transfersMu.RUnlock()
	if !exists {
		writeUploadJSON(w, http.StatusNotFound, map[string]string{"error": "transfer not found"})
		return
	}

	if len(parts) > 1 && parts[1] == "failed" {
		status.mu.Lock()
		var failed []*FileItem
		for _, f := range status.Files {
			if f.Status == FileFailed {
				cp := *f
				failed = append(failed, &cp)
			}
		}
		status.mu.Unlock()
		writeUploadJSON(w, http.StatusOK, map[string]interface{}{
			"total": len(failed),
			"items": failed,
		})
		return
	}

	if len(parts) > 1 && parts[1] == "files" {
		offset, _ := strconv.Atoi(r.URL.Query().Get("offset"))
		limit, _ := strconv.Atoi(r.URL.Query().Get("limit"))
		if offset < 0 {
			offset = 0
		}
		if limit <= 0 {
			limit = 100
		} else if limit > 1000 {
			limit = 1000
		}
		status.mu.Lock()
		total := len(status.Files)
		if offset > total {
			offset = total
		}
		end := offset + limit
		if end > total {
			end = total
		}
		items := make([]*FileItem, end-offset)
		for i := offset; i < end; i++ {
			cp := *status.Files[i]
			items[i-offset] = &cp
		}
		status.mu.Unlock()
		writeUploadJSON(w, http.StatusOK, map[string]interface{}{
			"total": total,
			"items": items,
		})
		return
	}

	writeUploadJSON(w, http.StatusOK, status.ToSummary())
}
