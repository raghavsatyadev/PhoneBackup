package io.github.raghavsatyadev.phonebackup.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.nav.LibraryKey
import io.github.raghavsatyadev.phonebackup.shared.nav.ShareKey
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryContent
import io.github.raghavsatyadev.phonebackup.shared.ui.library.previewLibraryState
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareContent
import io.github.raghavsatyadev.phonebackup.shared.ui.share.previewShareQueueState

@Preview(name = "Phone Shell - Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun AppPhoneLightPreview() {
  PreviewTheme(dark = false) {
    AppContent(
      selectedTab = ShareKey,
      onTab = true,
      sampleBannerVisible = false,
      onSelectTab = {},
      onExitSample = {},
    ) {
      ShareContent(state = previewShareQueueState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
    }
  }
}

@Preview(
  name = "Phone Shell - Dark (Sample Mode)",
  showBackground = true,
  widthDp = 412,
  heightDp = 915,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun AppPhoneSampleDarkPreview() {
  PreviewTheme(dark = true) {
    AppContent(
      selectedTab = LibraryKey,
      onTab = true,
      sampleBannerVisible = true,
      onSelectTab = {},
      onExitSample = {},
    ) {
      LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
    }
  }
}

@Preview(name = "Desktop Shell - Light", showBackground = true, widthDp = 1100, heightDp = 720)
@Composable
private fun ViewerAppLightPreview() {
  PreviewTheme(dark = false) {
    ViewerAppContent(inBackup = false, onSelectTab = {}) {
      LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
    }
  }
}

@Preview(
  name = "Desktop Shell - Dark (Backup Tab)",
  showBackground = true,
  widthDp = 1100,
  heightDp = 720,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ViewerAppBackupDarkPreview() {
  PreviewTheme(dark = true) {
    ViewerAppContent(inBackup = true, onSelectTab = {}) {
      LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
    }
  }
}
