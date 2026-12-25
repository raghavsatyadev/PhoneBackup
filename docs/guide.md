# PhoneBackup: Setup, CLI and Local AI Guide

Detailed instructions for building from source, using the CLI directly, configuring Wi-Fi photo transfers, and running optional local AI photo tagging and organizing.

---

## Prerequisites

1. **ADB (Android Debug Bridge)** on your system `PATH`:
   - **Windows:** `winget install Google.PlatformTools`
   - **macOS:** `brew install android-platform-tools`
   - **Linux (Ubuntu/Debian):** `sudo apt install adb`
2. **USB Debugging** enabled on your Android phone (**Settings > Developer options > USB debugging**).
3. **Go 1.27.5+** *(only if building the server from source)*: download from [go.dev/dl](https://go.dev/dl/), or install via `winget install GoLang.Go` / `brew install go`.

---

## Building and Running from Source

The repository has two parts: `server/` (the Go backup engine and upload API) and `cmp/` (the Compose Multiplatform desktop and Android apps).

### 1. Build the engine binary

```bash
cd server
go build -o phonebackup .       # Linux / macOS
go build -o phonebackup.exe .   # Windows
```

### 2. Run the PC app

```bash
cd cmp
./gradlew :desktopApp:run       # or :desktopApp:packageMsi / packageMsix / packageDeb
```

The PC app starts the bundled `phonebackup` engine in the background and stays in the system tray. By default, the backup API listens only on `127.0.0.1:9876`. Passing `phonebackup server -lan` opens it to your local network (use only on a trusted Wi-Fi network). The photo upload API for the Android app listens on port `9877` with token-based pairing.

To run an isolated desktop profile for development or testing (without touching your normal settings, registry preferences, or single-instance lock), set:

- `PHONEBACKUP_INSTANCE_DIR` — folder for the single-instance lock (lets another build run beside the installed app).
- `PHONEBACKUP_PREFS_DIR` — folder for `preferences.properties` instead of Java preferences (`HKCU\Software\JavaSoft\Prefs\io\github\raghavsatyadev\phonebackup` on Windows).
- `APPDATA` (Windows) / `XDG_CONFIG_HOME` (Linux) — overrides the shared config directory used by the desktop app and Go server (`upload_token`, `server_id`, `server.log`).

### 3. CLI backup and resume

```bash
# Start a new backup
./phonebackup backup -dest "/path/to/backup" -sources "/sdcard/DCIM,/sdcard/Documents"

# Resume an interrupted backup from a folder or status file
./phonebackup resume "/path/to/backup"
./phonebackup resume "/path/to/backup/phonebackup_status.json"
```

---

## Android Photo Share App

1. Start the PC app (allow it through your firewall on first run).
2. Install the Android app (`cd cmp && ./gradlew :androidApp:installDevDebug`, or install a release APK from [Releases](../../releases)). Only `DevDebug`, `GitRelease`, and `ProdRelease` variants are configured.
3. Open the app, allow local network discovery, and tap **Pair** next to your PC. Confirm the matching 6-digit code on the PC. (If your PC is not auto-discovered, use **Add by address**, for example `192.168.1.20:9877`.)
4. Share photos (`image/*`) to **PhoneBackup** from any app, add an album name, tags, or updated dates, and tap **Upload to PC**.

Photos are saved unchanged to `D:\PhoneBackup\<album>\` on Windows (`~/Pictures/PhoneBackup` on macOS/Linux). Change this folder in the desktop app under **Settings > This PC > Photo folder** (or override once with `-upload-dir`). File timestamps match each photo's capture date, and metadata lives in `<upload-dir>/.phonebackup/library.db` (SQLite, WAL mode). Older per-album JSON sidecars are imported automatically on first open.

---

## Optional Local AI Captions, Event Categories and Auto-Organize

Start the server with a local [Ollama](https://ollama.com) vision model so uploaded photos automatically receive searchable captions, tags, readable text, and event categories (stored locally in `.phonebackup/library.db`; your own tags are never overwritten):

```bash
ollama pull qwen3-vl:30b-a3b-instruct
phonebackup server -vision-model qwen3-vl:30b-a3b-instruct
```

- **GPU sizing:** `qwen3-vl:30b-a3b-instruct` (or `qwen3.6:35b-a3b`) is recommended for 16 GB GPUs (~4-5 s per photo); use `qwen3-vl:8b` on smaller GPUs.
- **HEIC and videos:** Install [ffmpeg](https://ffmpeg.org) on `PATH` to support HEIC conversion and multi-frame video descriptions.
- **Custom categories:** Place a `categories.json` file in your upload folder (the last entry acts as the fallback):

```json
[
  {"name": "Festival", "hint": "Diwali, Navratri, Uttarayan, Holi, ..."},
  {"name": "Everyday", "hint": "anything else"}
]
```

- **Custom Ollama URL:** Pass `-vision-url` if Ollama is not at `http://127.0.0.1:11434`.

### Sort tagged photos into folders (zero duplicate space)

```bash
phonebackup organize          # preview the plan without changing files
phonebackup organize -apply   # create _Organized/<Category>/<Year> <Event>/ using hard links
```

Originals are never moved or deleted, and rerunning adds only new photos. Pass `-dir` to target another folder.

### Similar photo grouping

Burst shots and retakes are automatically grouped so the viewer highlights the sharpest, best-exposed photo with a badge for the rest. Run `phonebackup group` to inspect groups in the console.

### Optional local face grouping

The server and Library People tab support local-only face detection and grouping using YuNet and SFace over ONNX Runtime (CPU). Release builds do not bundle the runtime library or model files; place `onnxruntime.dll` (or `libonnxruntime.so` / `libonnxruntime.dylib`), `face_detection_yunet_2023mar.onnx`, and `face_recognition_sface_2021dec.onnx` next to the `phonebackup` binary (or in a `models/` folder beside it, or pass `-face-models <folder>`), then run:

```bash
phonebackup faces
```
