# 📱 PhoneBackup

[![CodeQL Security Scan](https://github.com/raghavsatyadev/PhoneBackup/actions/workflows/codeql.yml/badge.svg)](https://github.com/raghavsatyadev/PhoneBackup/actions/workflows/codeql.yml)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Go Report Card](https://goreportcard.com/badge/github.com/raghavsatyadev/PhoneBackup)](https://goreportcard.com/report/github.com/raghavsatyadev/PhoneBackup)

A robust, cross-platform Android backup tool powered by ADB, with a Windows PC app as its interface. Features zero-flash background execution on Windows, real-time speed charts, resume capabilities, file integrity verification, and failed file tracking with one-click retry.

Supports **Windows**, **macOS**, and **Linux**.

<p align="center">
  <img src="docs/screenshots/desktop-backup.jpg" width="704" alt="PhoneBackup desktop app copying a phone's Music folder, with speed, files done and time left">
</p>

## ⬇️ Download

Get the archive for your system from the [latest release](https://github.com/raghavsatyadev/PhoneBackup/releases/latest)
(`windows-amd64.zip`, `linux-amd64` / `linux-arm64`, `darwin-arm64` for Apple silicon Macs,
`darwin-amd64` for Intel Macs), unpack it and run `phonebackup` from that folder. The PC app (`cmp/desktopApp`) is
the interface; the program alone runs the CLI and the API the app uses. You still need ADB (see below). On macOS, if Gatekeeper blocks it, run
`xattr -d com.apple.quarantine phonebackup` once.

---

## ⚡ Prerequisites

1. **Go (1.20+)** installed to build from source : download from [go.dev/dl](https://go.dev/dl/) OR
   - **Windows**: Install via `winget install GoLang.Go`.
   - **macOS**: `brew install go`
   - **Linux (Ubuntu/Debian)**: `sudo apt install golang-go`
2. **ADB (Android Debug Bridge)** installed and accessible in your system `PATH`:
   - **Windows**: Install via `winget install Google.PlatformTools` or download Android SDK Platform-Tools.
   - **macOS**: `brew install android-platform-tools`
   - **Linux (Ubuntu/Debian)**: `sudo apt install adb`
3. **USB Debugging** enabled on your Android device (**Settings** > **Developer Options** > **USB Debugging**).

---

## 🚀 Quick Start

The repository has two parts: `server/` (the Go backup engine, its API for the PC app, and the upload API) and `cmp/` (the Compose Multiplatform phone and PC apps).

### 1. Build Binary
```bash
cd server

# Linux / macOS:
go build -o phonebackup .

# Windows:
go build -o phonebackup.exe .
```

### 2. Back Up with the PC App
```bash
cd cmp
./gradlew :desktopApp:run          # or :desktopApp:packageMsi for an installer
```
The PC app starts the bundled `phonebackup.exe server` in the background (build it first, step 1) and stays in the tray. Its **Backup** tab picks the phone (USB or Wi-Fi), the phone folders and the PC folder, then starts, pauses, resumes or cancels backups with live progress, lists failed files with **Retry failed**, and **Open status file** carries on from a saved `phonebackup_status.json`.

The engine's API only answers on this PC. `phonebackup server -lan` opens it to your network (it has no login, so only do this on a network you trust). The photo upload API for the Android app is separate and always on your network (port 9877, token protected).

### 3. CLI Backup & Resume
```bash
# Start a new backup:
./phonebackup backup -dest "/path/to/backup" -sources "/sdcard/DCIM,/sdcard/Documents"

# Resume an existing backup from directory or status JSON:
./phonebackup resume "/path/to/backup"
./phonebackup resume "/path/to/backup/phonebackup_status.json"
```

### 4. Share Photos from Your Phone (Android app)
The `cmp/` folder holds the **PhoneBackup** app, an Android app that sends photos to your PC over Wi-Fi.

<p align="center">
  <img src="docs/store/play/screenshots/06-share.png" width="24%" alt="Share screen with album name, tags and photos ready to upload to the PC">
  <img src="docs/store/play/screenshots/01-library.png" width="24%" alt="Library grid of uploaded photos">
  <img src="docs/store/play/screenshots/02-photo-details.png" width="24%" alt="Photo details with date, your tags and AI tags">
  <img src="docs/store/play/screenshots/04-pairing.png" width="24%" alt="Pairing screen showing a 6-digit code to confirm on the PC">
</p>

1. Start the PC app (it runs the server). Allow it through the firewall on first run.
2. Build and install the app: `cd cmp && ./gradlew :androidApp:installDebug`.
3. Open the app and allow it to find devices on your network. Your PC shows up under **On this Wi-Fi**; tap **Pair**. The phone and the PC app show the same 6-digit code: click **Allow** on the PC. If the PC isn't found, use **Add by address** (e.g. `192.168.1.20:9877`).
4. You can pair several PCs; the selected one gets the photos. Switch it from **Send to** on the share screen.
5. Share photos to **PhoneBackup** (Send to PC) from any app (or pick them in the app). Set an album name and tags, check or edit the dates, and tap **Upload to PC**.

Photos are saved unchanged in `D:\PhoneBackup\<album>\` on Windows (`~/Pictures/PhoneBackup` elsewhere). Change the folder in the desktop app: Settings → edit "This PC" → Photo folder (only the PC itself can change it, not phones). `-upload-dir` overrides it for one run. Each file's modified time is set to the photo's date, and tags and dates are stored in `<album>/.phonebackup/<file>.json`.

**AI captions and tags (optional).** Start the server with a local [Ollama](https://ollama.com) vision model and every uploaded photo gets a caption, tags and any readable text, saved in the photo folder's library database (`.phonebackup/library.db`). Your own tags are never changed. It runs in the background after each upload, and on start it also tags earlier uploads that have none yet. HEIC photos and videos need [ffmpeg](https://ffmpeg.org) on PATH: HEIC is converted, and a video is described from 3 frames (at 20%, 50% and 80% of its length; 1 frame for clips under 2 s, 5 for clips over a minute).

```bash
ollama pull qwen3-vl:30b-a3b-instruct
phonebackup server -vision-model qwen3-vl:30b-a3b-instruct
```

`qwen3-vl:30b-a3b-instruct` is the recommended model for a 16 GB GPU (about 4-5 s per photo once loaded; part of it runs on the CPU). `qwen3.6:35b-a3b` works too. On smaller GPUs use `qwen3-vl:8b`.

**Festivals, trips and baby milestones.** The model also puts each photo in one category (Festival, Baby, Trip, Wedding & Function, Celebration, Documents, Everyday) and names the occasion ("Diwali", "Navratri", "Uttarayan", "First steps", "Goa trip"). The photo date and album name are given to it as clues. To change the categories, put a `categories.json` in the upload folder:

```json
[{"name": "Festival", "hint": "Diwali, Navratri, Uttarayan, Holi, ..."}, {"name": "Everyday", "hint": "anything else"}]
```

The last entry is the fallback. Photos tagged before categories existed are tagged again on the next start.

To sort the tagged photos into folders, run:

```bash
phonebackup organize
phonebackup organize -apply
```

The first command only prints the plan. `-apply` builds `_Organized\<Category>\<Year> <Event>\` inside the upload folder with hard links (no extra disk space; a copy when linking isn't possible). Originals are never moved or deleted, and running it again only adds new photos. Use `-dir` for a different upload folder.

Use `-vision-url` if Ollama runs somewhere other than `http://127.0.0.1:11434`.

**Photo viewer.** The Android app's Library tab and the desktop viewer browse everything on the PC by album, category or event. Swipe (or use the arrow buttons and keys on desktop) for next and previous, pinch or double-tap (or the zoom buttons) to zoom, and open details for the caption and tags. Run the desktop viewer with `cd cmp; ./gradlew :desktopApp:run`, then add and pair the PC from Settings.

**Similar photos.** Bursts and retakes are grouped automatically (on start, and shortly after uploads stop), and the sharpest, best-exposed shot of each group is picked. The viewer shows only that one, with a badge for the rest. To see the groups in the console, run `phonebackup group`. Eyes-open is not checked yet.

---

## ✨ Features

- **PC App Backup Tab**: Monitor active transfers, view live throughput speed charts (MB/s), and inspect file activity logs.
- **Resumable & Incremental**: Safely skips already transferred files and resumes interrupted backups via `phonebackup_status.json`.
- **Failed Files Box & Retry**: Failed files are highlighted in their own section, preserved in the status JSON, and can be retried with one click.
- **Silent Windows Execution**: Native process flags (`CREATE_NO_WINDOW`) prevent console window flashing during ADB file pulls.
- **WiFi ADB Support**: Connect wirelessly over your local WiFi network from the PC app.
- **Android Share App**: Share photos from any app to your PC over Wi-Fi, grouped into an album with tags and editable dates (read from photo data). The upload API listens on your LAN (port 9877) and needs a token.

---

## 🔒 Security, Privacy & Code Quality

Your privacy and code security are verified through automated audits and transparent design:

- **Automated Repository Security Scanning (GitHub CodeQL)**:
  This repository includes continuous static analysis via [GitHub CodeQL](https://codeql.github.com/) (`.github/workflows/codeql.yml`). Every commit and pull request is scanned for vulnerabilities, CWE security flaws, injection risks, and malicious patterns.
- **Zero Supply-Chain Risk (Standard Library First)**:
  Unlike projects with hundreds of nested dependencies, PhoneBackup uses standard Go libraries and exactly **one** audited dependency (`gorilla/websocket`). There are no obfuscated scripts, no minified mystery bundles, and no telemetry SDKs.
- **100% Offline & Local**:
  Zero tracking, zero analytics, and zero outbound network calls. The backup API listens on `127.0.0.1:9876` only unless you add `-lan`.
- **Direct P2P Transfer**:
  All file transfers occur directly between your device and your PC over your private USB cable or local WiFi network via Google's official Android Debug Bridge (`adb`).
- **Transparent & Auditable**:
  Every file in this repository is clean, readable source code. Users can inspect every line and compile the executable directly using standard `go build`.

---

## 🙏 Acknowledgements & Attribution

This project draws inspiration from and acknowledges the following open-source projects:

- [bkrajendra/android_backup](https://github.com/bkrajendra/android_backup) — For architectural inspiration and patterns on executing fast, reliable Android backups natively in Go via ADB.
- [riyad/android-backup](https://github.com/riyad/android-backup) — For pioneering concepts in ADB-based Android incremental backups and directory traversal.

---

## Support

<div align="center">

<a href="https://raghavsatyadev.github.io/donate/">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raghavsatyadev.github.io/donate/card-dark.png">
    <img src="https://raghavsatyadev.github.io/donate/card-light.png" width="720" alt="Support my work: scan the QR or copy the UPI ID satyadev@goaxb">
  </picture>
</a>

</div>

```text
satyadev@goaxb
```

<div align="center">

Outside India:

[![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on-GitHub-ea4aaa?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)

</div>

## 📄 License

This project is licensed under the [Apache License 2.0](LICENSE).
