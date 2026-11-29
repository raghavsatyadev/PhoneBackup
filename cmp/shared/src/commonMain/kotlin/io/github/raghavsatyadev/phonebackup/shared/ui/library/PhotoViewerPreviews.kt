package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.toImmutableList

private fun previewViewerPair(): Pair<LibraryUiState, ViewerState> {
  val state = previewLibraryState(hideSimilar = false)
  val targetIndex = state.photos.indexOfFirst { it.groupSize > 1 }.coerceAtLeast(0)
  val viewer = ViewerState(ids = state.photos.map { it.id }.toImmutableList(), index = targetIndex)
  return state to viewer
}

@Preview(name = "Viewer Phone - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun PhotoViewerPhoneLightPreview() {
  val (state, viewer) = previewViewerPair()
  PreviewTheme(dark = false) {
    PhotoViewerContent(
      state = state,
      viewer = viewer,
      bars = true,
      info = true,
      onToggleBars = {},
      onToggleInfo = {},
      onEvent = {},
      showDesktopControls = false,
    )
  }
}

@Preview(
  name = "Viewer Phone - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhotoViewerPhoneDarkPreview() {
  val (state, viewer) = previewViewerPair()
  PreviewTheme(dark = true) {
    PhotoViewerContent(
      state = state,
      viewer = viewer,
      bars = true,
      info = true,
      onToggleBars = {},
      onToggleInfo = {},
      onEvent = {},
      showDesktopControls = false,
    )
  }
}

@Preview(
  name = "Viewer Desktop - Dark",
  showBackground = true,
  widthDp = 1100,
  heightDp = 720,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhotoViewerDesktopPreview() {
  val (state, viewer) = previewViewerPair()
  PreviewTheme(dark = true) {
    PhotoViewerContent(
      state = state,
      viewer = viewer,
      bars = true,
      info = true,
      onToggleBars = {},
      onToggleInfo = {},
      onEvent = {},
      showDesktopControls = true,
    )
  }
}

@Preview(name = "Photo Details - Light", showBackground = true, widthDp = 380)
@Composable
private fun PhotoDetailsLightPreview() {
  val (state, viewer) = previewViewerPair()
  val photo = state.photos[viewer.index]
  PreviewTheme(dark = false) { PhotoDetails(state = state, photo = photo, viewer = viewer, onEvent = {}, modifier = Modifier) }
}
