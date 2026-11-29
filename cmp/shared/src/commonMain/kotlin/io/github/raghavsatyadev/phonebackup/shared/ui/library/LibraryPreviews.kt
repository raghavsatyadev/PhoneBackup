package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.sample.SamplePc
import io.github.raghavsatyadev.phonebackup.shared.sample.samplePhotos
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.toImmutableList

internal fun previewLibraryState(
  view: LibraryView = LibraryView.All,
  bucket: String? = null,
  hideSimilar: Boolean = true,
  loading: Boolean = false,
  error: String? = null,
  empty: Boolean = false,
): LibraryUiState {
  val photos =
    if (empty) {
      emptyList()
    } else {
      val videoClip =
        GalleryPhoto(
          id = "Goa Trip/sunset_timelapse.mp4",
          album = "Goa Trip",
          fileName = "sunset_timelapse.mp4",
          takenAt = "2026-05-02T17:45:00+05:30",
          uploadedAt = "2026-05-02T18:10:00+05:30",
          size = 18_500_000,
          isVideo = true,
          tags = listOf("vacation"),
          aiTags = listOf("sunset", "ocean", "timelapse"),
          caption = "Evening waves rolling onto the sand.",
          category = "Trip",
          event = "Goa",
        )
      listOf(videoClip) +
        samplePhotos.map { item ->
          if (item.photo.fileName == "receipt.jpg") {
            item.photo.copy(text = "Kiran General Store\nTotal Rs. 480.00")
          } else {
            item.photo
          }
        }
    }
  return LibraryUiState(
    config = ServerConfig(SamplePc.HOST, SamplePc.TOKEN),
    loading = loading,
    error = error,
    photos = photos.toImmutableList(),
    view = view,
    bucket = bucket,
    hideSimilar = hideSimilar,
  )
}

@Preview(name = "All Photos - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryAllLightPreview() {
  PreviewTheme(dark = false) { LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {}) }
}

@Preview(
  name = "All Photos - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun LibraryAllDarkPreview() {
  PreviewTheme(dark = true) { LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {}) }
}

@Preview(name = "Albums Grid", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryAlbumsPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(state = previewLibraryState(view = LibraryView.Albums), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(name = "Inside Album", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryInsideAlbumPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(
      state = previewLibraryState(view = LibraryView.Albums, bucket = "Diwali 2026", hideSimilar = false),
      onEvent = {},
      onOpenSettings = {},
    )
  }
}

@Preview(name = "Loading", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryLoadingPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(state = previewLibraryState(loading = true, empty = true), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(name = "Empty", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryEmptyPreview() {
  PreviewTheme(dark = false) { LibraryContent(state = previewLibraryState(empty = true), onEvent = {}, onOpenSettings = {}) }
}

@Preview(name = "Error", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryErrorPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(
      state = previewLibraryState(empty = true, error = "Could not reach 192.168.1.20:9877"),
      onEvent = {},
      onOpenSettings = {},
    )
  }
}
