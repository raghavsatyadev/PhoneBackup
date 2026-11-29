package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.backup.data.AdbDevice
import io.github.raghavsatyadev.phonebackup.shared.backup.data.BackupFilters
import io.github.raghavsatyadev.phonebackup.shared.backup.data.FileItem
import io.github.raghavsatyadev.phonebackup.shared.backup.data.LogEntry
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.backup_folder_ready
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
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

private fun previewBackupState(
  connected: Boolean = true,
  wifiOpen: Boolean = false,
  mismatch: DeviceMismatch? = null,
): BackupUiState =
  if (!connected) {
    BackupUiState(connected = false, devicesLoaded = true)
  } else {
    BackupUiState(
      connected = true,
      devices =
        persistentListOf(
          AdbDevice("R5CX109ABCD", state = "device", model = "Galaxy S25 Ultra", transport = "usb"),
          AdbDevice("192.168.1.42:5555", state = "device", model = "Pixel 9 Pro", transport = "wifi"),
        ),
      devicesLoaded = true,
      selectedSerial = "R5CX109ABCD",
      sources = persistentListOf(QuickSource.Dcim.path, QuickSource.Pictures.path),
      filter = FilterPreset.Photos.patterns,
      destination = "D:\\PhoneBackup\\GalaxyS25",
      destinationNote = Res.string.backup_folder_ready,
      detected = previewCompletedTransfer().copy(status = Transfer.STATUS_PAUSED, doneFiles = 190, totalFiles = 312),
      transfers = persistentListOf(previewRunningTransfer(), previewCompletedTransfer()),
      wifiOpen = wifiOpen,
      wifiAddress = if (wifiOpen) "192.168.1.42:5555" else "",
      wifiError = if (wifiOpen) "Connection refused (10061)" else null,
      mismatch = mismatch,
    )
  }

@Preview(name = "Backup Wide - Light", showBackground = true, widthDp = 1200, heightDp = 820)
@Composable
private fun BackupWideLightPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(
  name = "Backup Wide - Dark",
  showBackground = true,
  widthDp = 1200,
  heightDp = 820,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun BackupWideDarkPreview() {
  PreviewTheme(dark = true) {
    BackupContent(
      state = previewBackupState(),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Backup Compact", showBackground = true, widthDp = 760, heightDp = 900)
@Composable
private fun BackupCompactPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Backup Offline Empty", showBackground = true, widthDp = 1100, heightDp = 760)
@Composable
private fun BackupOfflineEmptyPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(connected = false),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Wi-Fi Connect Dialog", showBackground = true, widthDp = 640, heightDp = 560)
@Composable
private fun BackupWifiDialogPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(wifiOpen = true),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Device Mismatch Dialog", showBackground = true, widthDp = 640, heightDp = 560)
@Composable
private fun BackupMismatchDialogPreview() {
  val mismatch = DeviceMismatch(previewCompletedTransfer(), "Pixel 9 Pro", "R5CX109ABCD", "Galaxy S25 Ultra")
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(mismatch = mismatch),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}
