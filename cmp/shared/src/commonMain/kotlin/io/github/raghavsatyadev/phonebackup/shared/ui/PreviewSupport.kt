package io.github.raghavsatyadev.phonebackup.shared.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toArgb
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme

private val PreviewPhotoColors =
  intArrayOf(0xFF8C5A3C.toInt(), 0xFF4F6D7A.toInt(), 0xFF6B705C.toInt(), 0xFF9E6B55.toInt(), 0xFF4A6FA5.toInt(), 0xFF7B5E7B.toInt())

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
      Surface(color = MaterialTheme.colorScheme.background) { content() }
    }
  }
}
