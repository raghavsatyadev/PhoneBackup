package io.github.raghavsatyadev.phonebackup.shared.backup

import io.github.raghavsatyadev.phonebackup.shared.backup.data.BackupFilters
import io.github.raghavsatyadev.phonebackup.shared.backup.data.FileItem
import io.github.raghavsatyadev.phonebackup.shared.backup.data.LogEntry
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import kotlinx.collections.immutable.persistentListOf

internal fun previewRunningTransfer(): Transfer =
  Transfer(
    id = "tx-20261129-01",
    activeSerial = "R5CX109ABCD",
    knownSerials = listOf("R5CX109ABCD", "192.168.1.42:5555"),
    deviceModel = "Galaxy S25 Ultra",
    sources = listOf("/storage/emulated/0/DCIM", "/storage/emulated/0/Pictures"),
    localDir = "D:\\PhoneBackup\\GalaxyS25",
    filters = BackupFilters(include = listOf("*.jpg", "*.mp4")),
    status = Transfer.STATUS_RUNNING,
    totalFiles = 1480,
    doneFiles = 892,
    skippedFiles = 120,
    failedFiles = 2,
    totalBytes = 8_600_000_000L,
    doneBytes = 5_420_000_000L,
    currentFile = "/storage/emulated/0/DCIM/Camera/PXL_20261128_183211.mp4",
    speedBps = 42_500_000.0,
    etaSeconds = 75,
    recentLogs =
      listOf(
        LogEntry("2026-11-29T18:01:02Z", "skipped", "/storage/emulated/0/DCIM/Camera/IMG_20261108.jpg", 3_240_000),
        LogEntry("2026-11-29T18:01:05Z", "done", "/storage/emulated/0/DCIM/Camera/IMG_20261109.jpg", 4_120_000),
        LogEntry(
          "2026-11-29T18:01:09Z",
          "failed",
          "/storage/emulated/0/Pictures/Screenshots/broken.png",
          512_000,
          error = "adb pull: permission denied",
        ),
      ),
  )

internal fun previewCompletedTransfer(): Transfer =
  Transfer(
    id = "tx-20261120-02",
    activeSerial = "192.168.1.42:5555",
    deviceModel = "Pixel 9 Pro",
    sources = listOf("/storage/emulated/0/Documents"),
    localDir = "D:\\PhoneBackup\\Pixel9Pro",
    status = Transfer.STATUS_COMPLETED,
    totalFiles = 312,
    doneFiles = 312,
    totalBytes = 640_000_000L,
    doneBytes = 640_000_000L,
  )

internal fun previewFailedItems() =
  persistentListOf(
    FileItem(
      remotePath = "/storage/emulated/0/Pictures/Screenshots/broken.png",
      size = 512_000,
      status = "failed",
      error = "adb pull: permission denied",
    ),
    FileItem(
      remotePath = "/storage/emulated/0/DCIM/Camera/corrupt.tmp",
      size = 128_000,
      status = "failed",
      error = "unexpected EOF",
    ),
  )
