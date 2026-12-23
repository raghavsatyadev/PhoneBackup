package main

import (
	"encoding/json"
	"fmt"
	"net/http"
	"os"
	"path/filepath"
	"strings"
	"sync"
	"time"

	"github.com/gorilla/websocket"
)

// WSHub manages active WebSocket clients.
type WSHub struct {
	clients map[*websocket.Conn]bool
	mu      sync.Mutex
}

// The default origin check refuses pages from other websites (the PC app sends no Origin),
// so a site open in the browser can't read transfer progress.
var upgrader = websocket.Upgrader{}

func NewWSHub() *WSHub {
	return &WSHub{
		clients: make(map[*websocket.Conn]bool),
	}
}

func (h *WSHub) Add(conn *websocket.Conn) {
	h.mu.Lock()
	defer h.mu.Unlock()
	h.clients[conn] = true
}

func (h *WSHub) Remove(conn *websocket.Conn) {
	h.mu.Lock()
	defer h.mu.Unlock()
	if _, ok := h.clients[conn]; ok {
		delete(h.clients, conn)
		_ = conn.Close()
	}
}

// Broadcast sends JSON to all connected clients with a short write deadline so a stalled client
// can never block the backup engine (B30).
func (h *WSHub) Broadcast(data interface{}) {
	raw, err := json.Marshal(data)
	if err != nil {
		return
	}

	h.mu.Lock()
	defer h.mu.Unlock()

	for conn := range h.clients {
		_ = conn.SetWriteDeadline(time.Now().Add(2 * time.Second))
		if err := conn.WriteMessage(websocket.TextMessage, raw); err != nil {
			_ = conn.Close()
			delete(h.clients, conn)
		}
	}
}

// SetupHTTPServer sets up the API routes the PC app calls.
func SetupHTTPServer() http.Handler {
	mux := http.NewServeMux()

	// ── WebSocket ────────────────────────────────────────────────────────────
	mux.HandleFunc("/ws", func(w http.ResponseWriter, r *http.Request) {
		conn, err := upgrader.Upgrade(w, r, nil)
		if err != nil {
			return
		}
		wsHub.Add(conn)
		defer wsHub.Remove(conn)

		for {
			if _, _, err := conn.ReadMessage(); err != nil {
				break
			}
		}
	})

	// ── API Routes: Devices ──────────────────────────────────────────────────
	mux.HandleFunc("/api/devices", func(w http.ResponseWriter, r *http.Request) {
		devices, err := ListDevices()
		if err != nil {
			writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
			return
		}
		writeUploadJSON(w, http.StatusOK, devices)
	})

	connectHandler := func(w http.ResponseWriter, r *http.Request) {
		var body struct {
			Address string `json:"address"`
		}
		_ = json.NewDecoder(r.Body).Decode(&body)
		addr := strings.TrimSpace(body.Address)
		if addr == "" {
			addr = strings.TrimSpace(r.URL.Query().Get("address"))
		}
		if addr == "" {
			_ = r.ParseForm()
			addr = strings.TrimSpace(r.FormValue("address"))
		}
		if addr == "" {
			writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "address required"})
			return
		}
		out, err := ConnectWifi(addr)
		if err != nil {
			writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
			return
		}
		writeUploadJSON(w, http.StatusOK, map[string]string{"message": out})
	}
	mux.HandleFunc("/api/devices/connect", requirePOST(connectHandler))

	disconnectHandler := func(w http.ResponseWriter, r *http.Request) {
		var body struct {
			Address string `json:"address"`
		}
		_ = json.NewDecoder(r.Body).Decode(&body)
		addr := strings.TrimSpace(body.Address)
		if addr == "" {
			addr = strings.TrimSpace(r.URL.Query().Get("address"))
		}
		if addr == "" {
			_ = r.ParseForm()
			addr = strings.TrimSpace(r.FormValue("address"))
		}
		if addr == "" {
			writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "address required"})
			return
		}
		out, err := DisconnectWifi(addr)
		if err != nil {
			writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
			return
		}
		writeUploadJSON(w, http.StatusOK, map[string]string{"message": out})
	}
	mux.HandleFunc("/api/devices/disconnect", requirePOST(disconnectHandler))

	// ── API Routes: Device Browse ────────────────────────────────────────────
	mux.HandleFunc("/api/browse", func(w http.ResponseWriter, r *http.Request) {
		serial := r.URL.Query().Get("serial")
		dirPath := r.URL.Query().Get("path")
		if serial == "" {
			writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "serial required"})
			return
		}
		if dirPath == "" {
			dirPath = "/sdcard"
		}
		entries, err := BrowseDir(serial, dirPath)
		if err != nil {
			writeUploadJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
			return
		}
		writeUploadJSON(w, http.StatusOK, entries)
	})

	// ── API Routes: Destination Setting ──────────────────────────────────────
	mux.HandleFunc("/api/local/set-destination", requirePOST(handleSetDestination))

	// ── API Routes: Transfer Management ──────────────────────────────────────
	registerTransferRoutes(mux)

	registerPairDashboard(mux)

	// No web page: the PhoneBackup PC app is the only UI for this API.
	mux.HandleFunc("/", func(w http.ResponseWriter, r *http.Request) {
		http.Error(w, "PhoneBackup engine. Use the PhoneBackup PC app.", http.StatusNotFound)
	})

	return mux
}

func handleSetDestination(w http.ResponseWriter, r *http.Request) {
	var body struct {
		Path string `json:"path"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)
	destPath := strings.TrimSpace(body.Path)
	if destPath == "" {
		destPath = strings.TrimSpace(r.URL.Query().Get("path"))
	}
	if destPath == "" {
		_ = r.ParseForm()
		destPath = strings.TrimSpace(r.FormValue("path"))
	}
	if destPath == "" {
		writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": "path required"})
		return
	}

	resolved, err := filepath.Abs(destPath)
	if err != nil {
		writeUploadJSON(w, http.StatusBadRequest, map[string]string{"error": err.Error()})
		return
	}

	created := false
	isStatusFile := false
	statusFilePath := ""

	if fi, err := os.Stat(resolved); err == nil && !fi.IsDir() && strings.HasSuffix(strings.ToLower(resolved), ".json") {
		statusFilePath = resolved
		parent := filepath.Dir(resolved)
		if strings.EqualFold(filepath.Base(parent), "logs") {
			resolved = filepath.Dir(parent)
		} else {
			resolved = parent
		}
	} else {
		if _, err := os.Stat(resolved); os.IsNotExist(err) {
			_ = os.MkdirAll(resolved, 0755)
			created = true
		}
		if strings.EqualFold(filepath.Base(resolved), "logs") {
			candidate := filepath.Join(resolved, "phonebackup_status.json")
			if _, err := os.Stat(candidate); err == nil {
				statusFilePath = candidate
				resolved = filepath.Dir(resolved)
			}
		}
		if statusFilePath == "" {
			logsStatus := filepath.Join(resolved, "logs", "phonebackup_status.json")
			if _, err := os.Stat(logsStatus); err == nil {
				statusFilePath = logsStatus
			} else {
				rootStatus := filepath.Join(resolved, "phonebackup_status.json")
				if _, err := os.Stat(rootStatus); err == nil {
					statusFilePath = rootStatus
				}
			}
		}
	}

	var statusInfo map[string]interface{}
	var parsedStatus *BackupStatus

	// B8: if this folder already has a live transfer in memory, return it instead of loading from disk.
	if live := findLiveTransferByDir(resolved); live != nil {
		parsedStatus = live
		isStatusFile = true
	} else if statusFilePath != "" {
		if st, err := LoadStatusFile(statusFilePath); err == nil {
			parsedStatus = st
			isStatusFile = true
			if st.Status == StatusRunning || st.Status == StatusScanning {
				st.Status = StatusPaused
			}
			RegisterTransfer(st)
			if st.LocalDir != "" {
				resolved = st.LocalDir
			}
		}
	}

	if parsedStatus != nil {
		summary := parsedStatus.ToSummary()
		statusInfo = map[string]interface{}{
			"id":          summary["id"],
			"sources":     summary["sources"],
			"localDir":    summary["local_dir"],
			"local_dir":   summary["local_dir"],
			"status":      summary["status"],
			"doneFiles":   summary["done_files"],
			"done_files":  summary["done_files"],
			"totalFiles":  summary["total_files"],
			"total_files": summary["total_files"],
			"totalBytes":  summary["total_bytes"],
			"total_bytes": summary["total_bytes"],
			"doneBytes":   summary["done_bytes"],
			"done_bytes":  summary["done_bytes"],
			"updatedAt":   summary["updated_at"],
			"updated_at":  summary["updated_at"],
		}
	}

	resMap := map[string]interface{}{
		"success":      true,
		"path":         resolved,
		"local_dir":    resolved,
		"localDir":     resolved,
		"created":      created,
		"hasStatus":    statusInfo != nil,
		"statusInfo":   statusInfo,
		"isStatusFile": isStatusFile,
	}
	if isStatusFile && parsedStatus != nil {
		summary := parsedStatus.ToSummary()
		resMap["id"] = summary["id"]
		resMap["sources"] = summary["sources"]
		resMap["local_dir"] = summary["local_dir"]
		resMap["localDir"] = summary["local_dir"]
		resMap["filters"] = summary["filters"]
		resMap["active_serial"] = summary["active_serial"]
		resMap["deviceSerial"] = summary["active_serial"]
		resMap["known_serials"] = summary["known_serials"]
		resMap["deviceSerials"] = summary["known_serials"]
		resMap["device_model"] = summary["device_model"]
		resMap["deviceModel"] = summary["device_model"]
		resMap["transfer"] = summary
	}

	writeUploadJSON(w, http.StatusOK, resMap)
}

// dashboardAddr is where the backup API listens: this PC only, unless lan is set.
// The API has no login and can browse local drives, so the LAN is opt-in.
func dashboardAddr(port int, lan bool) string {
	if lan {
		return fmt.Sprintf(":%d", port)
	}
	return fmt.Sprintf("127.0.0.1:%d", port)
}

// StartWebServer starts the HTTP & WebSocket backup API the PC app uses.
func StartWebServer(port int, lan bool, initialStatus *BackupStatus) {
	if initialStatus != nil {
		RegisterTransfer(initialStatus)
	}

	handler := guardAPI(SetupHTTPServer(), lan)
	addr := dashboardAddr(port, lan)

	server := &http.Server{
		Addr:    addr,
		Handler: handler,
	}

	go func() {
		if err := server.ListenAndServe(); err != nil && err != http.ErrServerClosed {
			fmt.Printf("Backup API failed on %s: %v\n", addr, err)
		}
	}()

	fmt.Println("╔════════════════════════════════════════════════════════════╗")
	fmt.Println("║       PhoneBackup engine online                            ║")
	fmt.Println("╠════════════════════════════════════════════════════════════╣")
	fmt.Printf("║ Backup API:     http://localhost:%-25d║\n", port)
	if lan {
		fmt.Printf("║ %-59s║\n", "Also open to your local network (-lan). It has no login.")
	} else {
		fmt.Printf("║ %-59s║\n", "This PC only. Add -lan to open it to your network.")
	}
	fmt.Println("╚════════════════════════════════════════════════════════════╝")
}
