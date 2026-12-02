<div align="center">

# 📱 PhoneBackup

**Fast, private Android-to-PC folder backups and Wi-Fi photo sharing — with resume support, live speed charts, and optional local AI photo organizing.**

[![CodeQL Security Scan](https://github.com/raghavsatyadev/PhoneBackup/actions/workflows/codeql.yml/badge.svg)](https://github.com/raghavsatyadev/PhoneBackup/actions/workflows/codeql.yml)
[![Latest Release](https://img.shields.io/github/v/release/raghavsatyadev/PhoneBackup?style=flat-square&label=Release&color=2563eb)](https://github.com/raghavsatyadev/PhoneBackup/releases/latest)
[![Platforms](https://img.shields.io/badge/Platforms-Windows%20%7C%20macOS%20%7C%20Linux%20%7C%20Android-0f766e?style=flat-square)](#get-started)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-f59e0b?style=flat-square)](LICENSE)

[Download](https://github.com/raghavsatyadev/PhoneBackup/releases/latest) · [Full Setup &amp; AI Guide](docs/guide.md)

</div>

<p align="center">
  <img src="docs/screenshots/desktop-backup.jpg" width="740" alt="PhoneBackup desktop app copying a phone folder with live speed, progress, and time remaining">
</p>

<p align="center">
  <img src="docs/store/play/screenshots/06-share.png" width="23%" alt="Android share screen with album name and tags">
  <img src="docs/store/play/screenshots/01-library.png" width="23%" alt="Library grid of uploaded photos">
  <img src="docs/store/play/screenshots/02-photo-details.png" width="23%" alt="Photo details with capture date and tags">
  <img src="docs/store/play/screenshots/04-pairing.png" width="23%" alt="6-digit Wi-Fi pairing confirmation">
</p>

---

## What It Does

<table>
  <tr>
    <td width="50%">
      <strong>💾 Reliable Folder Backups</strong><br>
      Back up photos, music, and documents over USB or Wi-Fi with live transfer speeds, pause/resume, and one-click retry for failed files.
    </td>
    <td width="50%">
      <strong>📸 Send Photos from Your Phone</strong><br>
      Pair your phone and PC with a 6-digit code, then share photos directly into albums with tags and preserved capture dates.
    </td>
  </tr>
  <tr>
    <td>
      <strong>🧠 Optional Local AI Organizing</strong><br>
      Pair with a local Ollama model to auto-caption photos, group similar burst shots, and sort events (trips, festivals, milestones) into folders without duplicating files.
    </td>
    <td>
      <strong>🔒 100% Local &amp; Private</strong><br>
      Zero cloud accounts, zero tracking, zero outbound calls. Files move straight from your phone to your own PC and stay under your control.
    </td>
  </tr>
</table>

---

## Get Started

1. Download the package for your computer from **[Releases](https://github.com/raghavsatyadev/PhoneBackup/releases/latest)** (Windows, macOS, or Linux).
2. Make sure **ADB** is installed and **USB Debugging** is turned on in your phone's settings.
3. Open **PhoneBackup** on your PC to back up folders — or install the Android app to pair over Wi-Fi and browse your photo library.

Need CLI commands, build steps, or local AI setup? Read the **[Full Setup, CLI &amp; AI Guide](docs/guide.md)**.

AI agents can read or set every setting as one JSON file: see **[Settings for AI agents](docs/agent-settings.md)**.

---

## Security & Privacy

- **Automated security scanning:** Every commit is checked by [GitHub CodeQL](.github/workflows/codeql.yml).
- **Minimal dependencies:** The backup engine is written in Go using the standard library plus a single WebSocket dependency.
- **Direct local transfer:** Data moves straight over USB or your local Wi-Fi network with token-protected pairing — never through external servers.

## Acknowledgements

Inspired by [bkrajendra/android_backup](https://github.com/bkrajendra/android_backup) and [riyad/android-backup](https://github.com/riyad/android-backup).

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

## License

Licensed under the [Apache License 2.0](LICENSE).
