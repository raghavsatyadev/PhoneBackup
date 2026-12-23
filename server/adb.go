package main

import (
	"bytes"
	"context"
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"strconv"
	"strings"
	"time"
)

// Device represents an ADB device.
type Device struct {
	Serial    string `json:"serial"`
	State     string `json:"state"`
	Model     string `json:"model"`
	Transport string `json:"transport"`
}

// RemoteHash represents a hash computed on the device.
type RemoteHash struct {
	Hash      string `json:"hash"`
	Algorithm string `json:"algorithm"`
}

// getADBPath resolves the absolute path to adb to avoid dot-lookup conflicts with adb.js in the directory.
func getADBPath() string {
	if p := os.Getenv("ADB_PATH"); p != "" {
		return p
	}
	name := "adb"
	if runtime.GOOS == "windows" {
		name = "adb.exe"
	}
	if p, err := exec.LookPath(name); err == nil && filepath.IsAbs(p) {
		return p
	}
	home, _ := os.UserHomeDir()
	candidates := []string{
		filepath.Join(os.Getenv("ANDROID_HOME"), "platform-tools", name),
		filepath.Join(os.Getenv("ANDROID_SDK_ROOT"), "platform-tools", name),
		filepath.Join(os.Getenv("LOCALAPPDATA"), "Android", "Sdk", "platform-tools", name),
		filepath.Join(os.Getenv("PROGRAMFILES"), "Android", "platform-tools", name),
		filepath.Join(home, "Library", "Android", "sdk", "platform-tools", name),
		filepath.Join(home, "Android", "Sdk", "platform-tools", name),
	}
	for _, c := range candidates {
		if _, err := os.Stat(c); err == nil {
			return c
		}
	}
	return name
}

// getADBCommand creates an exec.Cmd that never flashes a console window on Windows.
func getADBCommand(ctx context.Context, args ...string) *exec.Cmd {
	cmd := exec.CommandContext(ctx, getADBPath(), args...)
	hideConsoleWindow(cmd)
	return cmd
}

// RunADBContext executes an ADB command with parent context and timeout and returns stdout.
func RunADBContext(ctx context.Context, timeout time.Duration, args ...string) (string, error) {
	runCtx, cancel := context.WithTimeout(ctx, timeout)
	defer cancel()

	cmd := getADBCommand(runCtx, args...)
	var stdout, stderr bytes.Buffer
	cmd.Stdout = &stdout
	cmd.Stderr = &stderr

	err := cmd.Run()
	if err != nil {
		if ctx.Err() != nil {
			return "", ctx.Err()
		}
		if runCtx.Err() != nil {
			return "", fmt.Errorf("adb %s timed out: %w", strings.Join(args, " "), runCtx.Err())
		}
		errStr := strings.TrimSpace(stderr.String())
		if errStr == "" {
			errStr = err.Error()
		}
		return "", fmt.Errorf("adb %s failed: %s", strings.Join(args, " "), errStr)
	}
	return strings.TrimSpace(stdout.String()), nil
}

// RunADB executes an ADB command with timeout and returns stdout.
func RunADB(timeout time.Duration, args ...string) (string, error) {
	return RunADBContext(context.Background(), timeout, args...)
}

// RunADBSerialContext executes an ADB command targeting a specific device serial with context.
func RunADBSerialContext(ctx context.Context, serial string, timeout time.Duration, args ...string) (string, error) {
	fullArgs := append([]string{"-s", serial}, args...)
	return RunADBContext(ctx, timeout, fullArgs...)
}

// RunADBSerial executes an ADB command targeting a specific device serial.
func RunADBSerial(serial string, timeout time.Duration, args ...string) (string, error) {
	return RunADBSerialContext(context.Background(), serial, timeout, args...)
}

// ListDevices returns all connected ADB devices.
func ListDevices() ([]Device, error) {
	out, err := RunADB(15*time.Second, "devices", "-l")
	if err != nil {
		return nil, err
	}

	var devices []Device
	lines := strings.Split(out, "\n")
	for _, line := range lines {
		line = strings.TrimSpace(line)
		if line == "" || strings.HasPrefix(line, "List of") {
			continue
		}
		parts := strings.Fields(line)
		if len(parts) < 2 {
			continue
		}
		serial := parts[0]
		state := parts[1]
		if state != "device" {
			continue
		}

		model := ""
		transport := "usb"
		if strings.Contains(serial, ":") {
			transport = "wifi"
		}
		for _, p := range parts[2:] {
			if strings.HasPrefix(p, "model:") {
				model = strings.TrimPrefix(p, "model:")
				model = strings.ReplaceAll(model, "_", " ")
			}
			if strings.HasPrefix(p, "transport_id:") {
				// can keep if needed
			}
		}

		devices = append(devices, Device{
			Serial:    serial,
			State:     state,
			Model:     model,
			Transport: transport,
		})
	}
	return devices, nil
}

// ConnectWifi connects to a device over WiFi ADB.
func ConnectWifi(address string) (string, error) {
	addr := strings.TrimSpace(address)
	if !strings.Contains(addr, ":") {
		addr += ":5555"
	}
	return RunADB(15*time.Second, "connect", addr)
}

// DisconnectWifi disconnects a WiFi ADB device.
func DisconnectWifi(address string) (string, error) {
	addr := strings.TrimSpace(address)
	if !strings.Contains(addr, ":") {
		addr += ":5555"
	}
	return RunADB(15*time.Second, "disconnect", addr)
}

// DirEntry represents an entry in an Android directory listing.
type DirEntry struct {
	Name    string `json:"name"`
	Path    string `json:"path"`
	IsDir   bool   `json:"isDir"`
	Size    int64  `json:"size"`
	ModTime string `json:"modTime,omitempty"`
}

// BrowseDir lists the contents of an Android directory.
func BrowseDir(serial, dirPath string) ([]DirEntry, error) {
	if !strings.HasPrefix(dirPath, "/") {
		dirPath = "/" + dirPath
	}
	pathWithSlash := dirPath
	if !strings.HasSuffix(pathWithSlash, "/") {
		pathWithSlash += "/"
	}
	quoted := ShellQuote(pathWithSlash)
	cleanBase := strings.TrimRight(dirPath, "/")

	out, err := RunADBSerial(serial, 30*time.Second, "shell", fmt.Sprintf("ls -la -L --color=never %s 2>/dev/null || ls -la %s 2>/dev/null", quoted, quoted))
	if err != nil {
		return nil, err
	}

	var entries []DirEntry
	lines := strings.Split(out, "\n")
	for _, line := range lines {
		trimmed := strings.TrimSpace(line)
		if trimmed == "" || strings.HasPrefix(trimmed, "total") || strings.HasPrefix(trimmed, "ls:") {
			continue
		}

		fields := strings.Fields(trimmed)
		if len(fields) < 8 {
			continue
		}

		perms := fields[0]
		isDir := strings.HasPrefix(perms, "d") || strings.HasPrefix(perms, "l")
		size, _ := strconv.ParseInt(fields[4], 10, 64)

		name := strings.Join(fields[7:], " ")
		if strings.Contains(name, " -> ") {
			name = strings.Split(name, " -> ")[0]
		}
		name = strings.TrimSpace(name)
		if name == "." || name == ".." || name == "" {
			continue
		}

		entryPath := name
		if !strings.HasPrefix(name, "/") {
			entryPath = cleanBase + "/" + name
		}

		entries = append(entries, DirEntry{
			Name:  filepath.Base(name),
			Path:  entryPath,
			IsDir: isDir,
			Size:  size,
		})
	}

	return entries, nil
}

// RemoteFile represents a file discovered on the Android device.
type RemoteFile struct {
	Path        string `json:"path"`
	Size        int64  `json:"size"`
	SizeUnknown bool   `json:"size_unknown,omitempty"`
}

// ShellQuote single-quotes a string safely for adb shell.
func ShellQuote(p string) string {
	return "'" + strings.ReplaceAll(p, "'", "'\\''") + "'"
}

// GetDeviceHardwareSerial queries the unique physical hardware serial (ro.serialno).
// This stays constant whether the phone is connected via USB or WiFi ADB!
func GetDeviceHardwareSerial(serial string) string {
	out, err := RunADBSerial(serial, 5*time.Second, "shell", "getprop", "ro.serialno")
	if err == nil {
		return strings.TrimSpace(out)
	}
	return ""
}

// GetDeviceModel queries the phone model (ro.product.model).
func GetDeviceModel(serial string) string {
	out, err := RunADBSerial(serial, 5*time.Second, "shell", "getprop", "ro.product.model")
	if err == nil {
		return strings.TrimSpace(out)
	}
	return ""
}
