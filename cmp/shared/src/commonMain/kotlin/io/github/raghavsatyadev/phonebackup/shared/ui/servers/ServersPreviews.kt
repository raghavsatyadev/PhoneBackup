package io.github.raghavsatyadev.phonebackup.shared.ui.servers

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.data.FoundServer
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.persistentListOf

private fun previewServersState(canSearch: Boolean = true): ServersUiState =
  ServersUiState(
    saved =
      persistentListOf(
        SavedRow("pc-1", "Living Room PC", "192.168.1.20", paired = true, active = true),
        SavedRow("pc-2", "Workstation", "192.168.1.35", paired = true, active = false),
        SavedRow("pc-3", "Media Server", "192.168.1.48:9878", paired = false, active = false),
      ),
    found =
      if (canSearch) {
        persistentListOf(
          FoundRow(FoundServer("srv-1", "Living Room PC", listOf("192.168.1.20"), 9877), "pc-1", paired = true),
          FoundRow(FoundServer("srv-4", "Studio-Desktop", listOf("192.168.1.62"), 9877), null, paired = false),
        )
      } else {
        persistentListOf()
      },
    canSearch = canSearch,
  )

@Preview(name = "Servers - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ServersLightPreview() {
  PreviewTheme(dark = false) {
    ServersContent(
      state = previewServersState(),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = true,
    )
  }
}

@Preview(
  name = "Servers - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ServersDarkPreview() {
  PreviewTheme(dark = true) {
    ServersContent(
      state = previewServersState(),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = true,
    )
  }
}

@Preview(name = "Searching & Empty", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ServersSearchingEmptyPreview() {
  PreviewTheme(dark = false) {
    ServersContent(
      state = ServersUiState(canSearch = true),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = true,
    )
  }
}

@Preview(name = "Desktop Mode", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun ServersDesktopPreview() {
  PreviewTheme(dark = false) {
    ServersContent(
      state = previewServersState(canSearch = false),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = false,
    )
  }
}
