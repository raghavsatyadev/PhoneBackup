package io.github.raghavsatyadev.phonebackup.shared.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme

private fun previewSettingsState(test: TestResult? = null, saved: Boolean = true) =
  SettingsUiState(
    name = "Living Room PC",
    address = "192.168.1.20",
    token = "pb_live_49a2f8b1c",
    saved = saved,
    test = test,
  )

@Preview(name = "Add PC - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsNewLightPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(state = SettingsUiState(saved = false), isNew = true, onEvent = {}, onBack = {}, onPair = {})
  }
}

@Preview(
  name = "Add PC - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SettingsNewDarkPreview() {
  PreviewTheme(dark = true) {
    SettingsContent(state = SettingsUiState(saved = false), isNew = true, onEvent = {}, onBack = {}, onPair = {})
  }
}

@Preview(name = "Test OK", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsTestOkPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Ok("Raghav-PC", "D:\\PhoneBackup\\Photos")),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
    )
  }
}

@Preview(name = "Test Failed", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsTestFailedPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Failed("HTTP 401: invalid upload token"), saved = false),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
    )
  }
}

@Preview(name = "Test Running", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsTestRunningPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Running),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
    )
  }
}

@Preview(name = "Desktop Edit + Folder Card", showBackground = true, widthDp = 720, heightDp = 960)
@Composable
private fun SettingsDesktopWithFolderPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Ok("Raghav-PC", "D:\\PhoneBackup\\Photos")),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
      extra = {
        FolderCardContent(
          state =
            FolderUiState(
              current = "D:\\PhoneBackup\\Photos",
              canChange = true,
              draft = "E:\\Archive\\PhonePhotos",
              message = FolderMessage.Changed("D:\\PhoneBackup\\Photos"),
            ),
          onEvent = {},
        )
      },
    )
  }
}

@Preview(name = "Folder Card - Remote", showBackground = true, widthDp = 480)
@Composable
private fun FolderCardRemotePreview() {
  PreviewTheme(dark = true) {
    FolderCardContent(
      state = FolderUiState(current = "D:\\PhoneBackup\\Photos", canChange = false),
      onEvent = {},
    )
  }
}
