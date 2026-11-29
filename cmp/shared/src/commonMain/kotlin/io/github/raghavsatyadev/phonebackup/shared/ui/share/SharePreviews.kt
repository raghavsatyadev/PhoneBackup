package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.data.TransferPhase
import io.github.raghavsatyadev.phonebackup.shared.data.TransferProgress
import io.github.raghavsatyadev.phonebackup.shared.model.DateSource
import io.github.raghavsatyadev.phonebackup.shared.model.PhotoItem
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDateTime

internal fun previewShareQueueState(
  isUploading: Boolean = true,
  allDone: Boolean = false,
): ShareUiState {
  val photos =
    if (allDone) {
      persistentListOf(
        PhotoItem("1", "IMG_20261108_194200.jpg", "sample/1.jpg", 2_400_000, LocalDateTime(2026, 11, 8, 19, 42), DateSource.Exif, UploadStatus.Done),
        PhotoItem("2", "IMG_20261108_194512.jpg", "sample/2.jpg", 3_100_000, LocalDateTime(2026, 11, 8, 19, 45), DateSource.Exif, UploadStatus.Skipped),
      )
    } else {
      persistentListOf(
        PhotoItem("1", "IMG_20261108_194200.jpg", "sample/1.jpg", 2_400_000, LocalDateTime(2026, 11, 8, 19, 42), DateSource.Exif, UploadStatus.Uploading),
        PhotoItem("2", "IMG_20261108_194512.jpg", "sample/2.jpg", 3_100_000, LocalDateTime(2026, 11, 8, 19, 45), DateSource.MediaStore, UploadStatus.Pending),
        PhotoItem("3", "IMG_20261108_200105.jpg", "sample/3.jpg", 1_900_000, LocalDateTime(2026, 11, 8, 20, 1), DateSource.Manual, UploadStatus.Done),
        PhotoItem("4", "WA_20261108.jpg", "sample/4.jpg", 850_000, LocalDateTime(2026, 11, 8, 21, 10), DateSource.Unknown, UploadStatus.Failed, error = "Connection reset"),
      )
    }
  return ShareUiState(
    photos = photos,
    album = "Diwali 2026",
    albums = persistentListOf("Diwali 2026", "Goa Trip", "Home"),
    tagInput = "lights",
    tags = persistentListOf("family", "evening"),
    isUploading = isUploading,
    currentProgress = if (isUploading) 0.62f else 0f,
    serverConfigured = true,
    pcs = persistentListOf(PcChoice("pc-1", "Living Room PC"), PcChoice("pc-2", "Workstation")),
    activePc = "pc-1",
  )
}

@Preview(name = "Empty Setup Needed - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareEmptySetupLightPreview() {
  PreviewTheme(dark = false) { ShareContent(state = ShareUiState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {}) }
}

@Preview(
  name = "Empty Setup Needed - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ShareEmptySetupDarkPreview() {
  PreviewTheme(dark = true) { ShareContent(state = ShareUiState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {}) }
}

@Preview(name = "Copying Shared Photos", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareCopyingPreview() {
  PreviewTheme(dark = false) {
    ShareContent(
      state = ShareUiState(serverConfigured = true, copying = TransferProgress(TransferPhase.Copying, done = 3, total = 8)),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
    )
  }
}

@Preview(name = "Uploading Queue - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareUploadingLightPreview() {
  PreviewTheme(dark = false) {
    ShareContent(state = previewShareQueueState(isUploading = true), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
  }
}

@Preview(
  name = "Uploading Queue - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ShareUploadingDarkPreview() {
  PreviewTheme(dark = true) {
    ShareContent(state = previewShareQueueState(isUploading = true), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
  }
}

@Preview(name = "All Done", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareAllDonePreview() {
  PreviewTheme(dark = false) {
    ShareContent(
      state = previewShareQueueState(isUploading = false, allDone = true),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
    )
  }
}

@Preview(name = "Date Picker Dialog", showBackground = true, widthDp = 420, heightDp = 620)
@Composable
private fun ShareDateTimeDialogPreview() {
  PreviewTheme(dark = false) {
    DateTimeDialog(initial = LocalDateTime(2026, 11, 8, 19, 42), onDismiss = {}, onConfirm = {})
  }
}
