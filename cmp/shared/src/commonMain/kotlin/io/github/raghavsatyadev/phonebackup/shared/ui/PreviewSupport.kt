package io.github.raghavsatyadev.phonebackup.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPerson
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.model.DateSource
import io.github.raghavsatyadev.phonebackup.shared.model.PhotoItem
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.sample.SamplePc
import io.github.raghavsatyadev.phonebackup.shared.sample.samplePhotos
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryUiState
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryView
import io.github.raghavsatyadev.phonebackup.shared.ui.library.ViewerState
import io.github.raghavsatyadev.phonebackup.shared.ui.share.PcChoice
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareUiState
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDateTime

private val PreviewPhotoColors =
  intArrayOf(
    0xFF8C5A3C.toInt(),
    0xFF4F6D7A.toInt(),
    0xFF6B705C.toInt(),
    0xFF9E6B55.toInt(),
    0xFF4A6FA5.toInt(),
    0xFF7B5E7B.toInt(),
  )

/**
 * Wraps a preview in [AppTheme], a themed surface, and a fake Coil preview handler so photo tiles
 * and thumbnails render muted colour swatches without network or disk access.
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun PreviewTheme(dark: Boolean = false, content: @Composable () -> Unit) {
  AppTheme(dark = dark) {
    val fallback = MaterialTheme.colorScheme.secondaryContainer.toArgb()
    val handler = AsyncImagePreviewHandler { request ->
      val key = request.data.toString()
      val color =
        if (key.isBlank()) fallback
        else PreviewPhotoColors[(key.hashCode() and 0x7fffffff) % PreviewPhotoColors.size]
      ColorImage(color = color, width = 600, height = 450)
    }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides handler) {
      Box(Modifier.background(MaterialTheme.colorScheme.background)) { content() }
    }
  }
}

internal fun previewLibraryState(
  view: LibraryView = LibraryView.All,
  bucket: String? = null,
  hideSimilar: Boolean = true,
  loading: Boolean = false,
  error: String? = null,
  empty: Boolean = false,
  facesScanning: Boolean = false,
): LibraryUiState {
  val people =
    if (empty) {
      emptyList()
    } else {
      listOf(
        GalleryPerson(id = 1L, name = "Aarav", photos = 8, face = 101L),
        GalleryPerson(id = 2L, name = "Meera", photos = 5, face = 102L),
        GalleryPerson(id = 3L, name = "", photos = 3, face = 103L),
      )
    }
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
        samplePhotos.mapIndexed { idx, item ->
          val base =
            if (item.photo.fileName == "receipt.jpg") {
              item.photo.copy(text = "Kiran General Store\nTotal Rs. 480.00")
            } else {
              item.photo
            }
          if (idx == 0) base.copy(people = listOf(1L, 2L)) else base
        }
    }
  return LibraryUiState(
    config = ServerConfig(SamplePc.HOST, SamplePc.TOKEN),
    loading = loading,
    error = error,
    photos = photos.toImmutableList(),
    people = people.toImmutableList(),
    facesScanned = if (facesScanning) 14 else photos.size,
    facesTotal = if (facesScanning) 42 else photos.size,
    facesScanning = facesScanning,
    facesEnabled = true,
    view = view,
    bucket = bucket,
    hideSimilar = hideSimilar,
  )
}

internal fun previewViewerPair(): Pair<LibraryUiState, ViewerState> {
  val state = previewLibraryState(hideSimilar = false)
  val targetIndex = state.photos.indexOfFirst { it.groupSize > 1 }.coerceAtLeast(0)
  val viewer = ViewerState(ids = state.photos.map { it.id }.toImmutableList(), index = targetIndex)
  return state to viewer
}

internal fun previewShareQueueState(
  isUploading: Boolean = true,
  allDone: Boolean = false,
): ShareUiState {
  val photos =
    if (allDone) {
      persistentListOf(
        PhotoItem(
          "1",
          "IMG_20261108_194200.jpg",
          "sample/1.jpg",
          2_400_000,
          LocalDateTime(2026, 11, 8, 19, 42),
          DateSource.Exif,
          UploadStatus.Done,
        ),
        PhotoItem(
          "2",
          "IMG_20261108_194512.jpg",
          "sample/2.jpg",
          3_100_000,
          LocalDateTime(2026, 11, 8, 19, 45),
          DateSource.Exif,
          UploadStatus.Skipped,
        ),
      )
    } else {
      persistentListOf(
        PhotoItem(
          "1",
          "IMG_20261108_194200.jpg",
          "sample/1.jpg",
          2_400_000,
          LocalDateTime(2026, 11, 8, 19, 42),
          DateSource.Exif,
          UploadStatus.Uploading,
        ),
        PhotoItem(
          "2",
          "IMG_20261108_194512.jpg",
          "sample/2.jpg",
          3_100_000,
          LocalDateTime(2026, 11, 8, 19, 45),
          DateSource.MediaStore,
          UploadStatus.Pending,
        ),
        PhotoItem(
          "3",
          "IMG_20261108_200105.jpg",
          "sample/3.jpg",
          1_900_000,
          LocalDateTime(2026, 11, 8, 20, 1),
          DateSource.Manual,
          UploadStatus.Done,
        ),
        PhotoItem(
          "4",
          "WA_20261108.jpg",
          "sample/4.jpg",
          850_000,
          LocalDateTime(2026, 11, 8, 21, 10),
          DateSource.Unknown,
          UploadStatus.Failed,
          error = "Connection reset",
        ),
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
    uploadFraction =
      when {
        allDone -> 1f
        isUploading -> 0.42f
        else -> 0f
      },
    serverConfigured = true,
    serverReachable = true,
    pcs = persistentListOf(PcChoice("pc-1", "Living Room PC"), PcChoice("pc-2", "Workstation")),
    activePc = "pc-1",
  )
}
