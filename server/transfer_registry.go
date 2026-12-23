package main

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"fmt"
	"net/http"
	"path/filepath"
	"sync"
	"time"
)

type runningTransfer struct {
	cancel   func()
	done     chan struct{}
	stopping bool
}

// Global transfer server state
var (
	wsHub            = NewWSHub()
	activeTransfers  = make(map[string]*BackupStatus)
	transfersMu      sync.RWMutex
	runningTransfers = make(map[string]*runningTransfer)
	cancelMu         sync.Mutex
	startTransferMu  sync.Mutex
)

// newTransferID creates a random 8-hex-char transfer ID (B23).
func newTransferID() string {
	buf := make([]byte, 4)
	if _, err := rand.Read(buf); err == nil {
		return hex.EncodeToString(buf)
	}
	return fmt.Sprintf("%08x", time.Now().UnixNano()&0xffffffff)
}

// RegisterTransfer registers a transfer in memory and broadcasts its summary (B29).
// If status.ID collides with a transfer in a different folder (e.g. a copied backup folder),
// status receives a fresh ID and is saved so the live transfer is never overwritten.
func RegisterTransfer(status *BackupStatus) {
	status.mu.Lock()
	id := status.ID
	canonicalLocal := filepath.Clean(status.LocalDir)
	status.mu.Unlock()

	reassigned := false
	transfersMu.Lock()
	if id == "" {
		reassigned = true
	} else if existing, exists := activeTransfers[id]; exists && existing != status {
		existing.mu.Lock()
		existingLocal := filepath.Clean(existing.LocalDir)
		existing.mu.Unlock()
		if !sameCleanPath(existingLocal, canonicalLocal) {
			reassigned = true
		}
	}
	if reassigned {
		for {
			candidate := newTransferID()
			if _, taken := activeTransfers[candidate]; !taken {
				id = candidate
				break
			}
		}
		status.mu.Lock()
		status.ID = id
		status.mu.Unlock()
	}
	for existingID, existingStatus := range activeTransfers {
		if existingID != id {
			existingStatus.mu.Lock()
			existingLocal := filepath.Clean(existingStatus.LocalDir)
			existingStatus.mu.Unlock()
			if sameCleanPath(existingLocal, canonicalLocal) {
				delete(activeTransfers, existingID)
			}
		}
	}
	activeTransfers[id] = status
	transfersMu.Unlock()

	if reassigned {
		saveStatusOrRecordError(status)
	}
	BroadcastTransferUpdate(status)
}

// RegisterCancelFunc registers a context cancel func for a CLI transfer ID.
func RegisterCancelFunc(id string, cancel func()) {
	cancelMu.Lock()
	defer cancelMu.Unlock()
	runningTransfers[id] = &runningTransfer{
		cancel: cancel,
		done:   make(chan struct{}),
	}
}

// UnregisterCancelFunc unregisters the cancel func for a CLI transfer ID.
func UnregisterCancelFunc(id string) {
	cancelMu.Lock()
	rt, ok := runningTransfers[id]
	if ok {
		delete(runningTransfers, id)
	}
	cancelMu.Unlock()
	if ok {
		close(rt.done)
	}
}

// BroadcastTransferUpdate sends lightweight live progress over WebSocket (B20, B29).
func BroadcastTransferUpdate(status *BackupStatus) {
	wsHub.Broadcast(map[string]interface{}{
		"type":     "transfer_update",
		"transfer": status.ToSummary(),
	})
}

func isTransferRunning(id string) bool {
	cancelMu.Lock()
	defer cancelMu.Unlock()
	rt, ok := runningTransfers[id]
	return ok && !rt.stopping
}

func findLiveTransferByDir(dir string) *BackupStatus {
	transfersMu.RLock()
	defer transfersMu.RUnlock()
	for id, t := range activeTransfers {
		t.mu.Lock()
		localDir := t.LocalDir
		st := t.Status
		t.mu.Unlock()
		if sameCleanPath(localDir, dir) {
			if st == StatusRunning || st == StatusScanning || isTransferRunning(id) {
				return t
			}
		}
	}
	return nil
}

// startTransferEngine launches RunTransferEngine for status if not already running.
// If a previous goroutine for the same ID is stopping, it waits for it to exit first (B7).
func startTransferEngine(status *BackupStatus) bool {
	status.mu.Lock()
	id := status.ID
	status.mu.Unlock()

	for {
		cancelMu.Lock()
		rt, exists := runningTransfers[id]
		if !exists {
			ctx, cancel := context.WithCancel(context.Background())
			newRT := &runningTransfer{
				cancel: cancel,
				done:   make(chan struct{}),
			}
			runningTransfers[id] = newRT
			cancelMu.Unlock()

			go func() {
				defer func() {
					cancelMu.Lock()
					if runningTransfers[id] == newRT {
						delete(runningTransfers, id)
					}
					cancelMu.Unlock()
					close(newRT.done)
					BroadcastTransferUpdate(status)
				}()
				_ = RunTransferEngine(ctx, status, func(s *BackupStatus) {
					BroadcastTransferUpdate(s)
				})
			}()
			return true
		}
		if !rt.stopping {
			cancelMu.Unlock()
			return false
		}
		doneCh := rt.done
		cancelMu.Unlock()
		<-doneCh
	}
}

func stopTransferEngine(id string) {
	cancelMu.Lock()
	if rt, ok := runningTransfers[id]; ok {
		rt.stopping = true
		rt.cancel()
	}
	cancelMu.Unlock()
}

func checkTransferConflicts(excludeID, localDir, serial string) (int, string) {
	transfersMu.RLock()
	defer transfersMu.RUnlock()
	for otherID, existing := range activeTransfers {
		if otherID == excludeID {
			continue
		}
		existing.mu.Lock()
		st := existing.Status
		exLocal := existing.LocalDir
		exSerial := existing.ActiveSerial
		existing.mu.Unlock()
		if st == StatusRunning || st == StatusScanning || isTransferRunning(otherID) {
			if sameCleanPath(exLocal, localDir) {
				return http.StatusConflict, fmt.Sprintf("Destination '%s' is already being backed up by transfer #%s", localDir, otherID)
			}
			if exSerial != "" && exSerial == serial {
				return http.StatusConflict, fmt.Sprintf("Device [%s] is already active in transfer #%s. Pause it first.", serial, otherID)
			}
		}
	}
	return 0, ""
}
