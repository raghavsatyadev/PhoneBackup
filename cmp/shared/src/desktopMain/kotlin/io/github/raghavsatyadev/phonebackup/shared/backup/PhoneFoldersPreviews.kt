package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.backup.data.RemoteEntry
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

private fun previewPhoneFoldersState() =
  PhoneFoldersUiState(
    path = "/sdcard/Android/media",
    loading = false,
    entries =
      persistentListOf(
        RemoteEntry("com.whatsapp", "/sdcard/Android/media/com.whatsapp", isDir = true),
        RemoteEntry("DCIM", "/sdcard/Android/media/DCIM", isDir = true),
        RemoteEntry("VoiceNotes", "/sdcard/Android/media/VoiceNotes", isDir = true),
        RemoteEntry(".nomedia", "/sdcard/Android/media/.nomedia", isDir = false, size = 0),
        RemoteEntry("index.json", "/sdcard/Android/media/index.json", isDir = false, size = 1024),
      ),
    checked = persistentSetOf("/sdcard/Android/media/com.whatsapp", "/sdcard/Android/media/DCIM"),
  )

@Preview(name = "Folders - Light", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersLightPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(state = previewPhoneFoldersState(), onEvent = {}, onBack = {}, onAdd = {})
  }
}

@Preview(
  name = "Folders - Dark",
  showBackground = true,
  widthDp = 720,
  heightDp = 640,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhoneFoldersDarkPreview() {
  PreviewTheme(dark = true) {
    PhoneFoldersContent(state = previewPhoneFoldersState(), onEvent = {}, onBack = {}, onAdd = {})
  }
}

@Preview(name = "Loading", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersLoadingPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(state = PhoneFoldersUiState(loading = true), onEvent = {}, onBack = {}, onAdd = {})
  }
}

@Preview(name = "Error", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersErrorPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(
      state = PhoneFoldersUiState(loading = false, error = "device 'R5CX109ABCD' not found"),
      onEvent = {},
      onBack = {},
      onAdd = {},
    )
  }
}

@Preview(name = "Empty", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersEmptyPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(
      state = PhoneFoldersUiState(path = "/sdcard/EmptyFolder", loading = false),
      onEvent = {},
      onBack = {},
      onAdd = {},
    )
  }
}
