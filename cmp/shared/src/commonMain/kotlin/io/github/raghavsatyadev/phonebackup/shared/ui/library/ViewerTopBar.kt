@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.phonebackup.shared.ImageHttp
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_back
import io.github.raghavsatyadev.phonebackup.shared.resources.action_info
import io.github.raghavsatyadev.phonebackup.shared.resources.action_more
import io.github.raghavsatyadev.phonebackup.shared.resources.action_next_photo
import io.github.raghavsatyadev.phonebackup.shared.resources.action_previous
import io.github.raghavsatyadev.phonebackup.shared.resources.action_zoom_in
import io.github.raghavsatyadev.phonebackup.shared.resources.action_zoom_out
import io.github.raghavsatyadev.phonebackup.shared.resources.action_zoom_reset
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_arrow_back
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_chevron_left
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_chevron_right
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_fit_screen
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_info
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_more_vert
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_zoom_in
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_zoom_out
import io.github.raghavsatyadev.phonebackup.shared.resources.photo_action_failed
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The viewer's smoked-glass top bar: back, file name, desktop zoom/paging, share/copy, details. */
@Composable
internal fun ViewerTopBar(
  title: String,
  page: Int,
  count: Int,
  showDesktopControls: Boolean,
  controls: ViewerControls,
  actions: List<PhotoAction>,
  busy: Boolean,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(Color.Black.copy(alpha = 0.62f))
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    BarButton(Res.drawable.ic_arrow_back, Res.string.action_back, onClick = controls.back)
    Text(
      title,
      style = MaterialTheme.typography.titleMedium,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
    )
    if (showDesktopControls) {
      BarButton(Res.drawable.ic_zoom_out, Res.string.action_zoom_out) {
        controls.zoom(1f / ZoomStep)
      }
      BarButton(Res.drawable.ic_fit_screen, Res.string.action_zoom_reset) { controls.zoom(0f) }
      BarButton(Res.drawable.ic_zoom_in, Res.string.action_zoom_in) { controls.zoom(ZoomStep) }
      BarButton(Res.drawable.ic_chevron_left, Res.string.action_previous, enabled = page > 0) {
        controls.go(-1)
      }
      BarButton(
        Res.drawable.ic_chevron_right,
        Res.string.action_next_photo,
        enabled = page < count - 1,
      ) {
        controls.go(1)
      }
    }
    PhotoActionButtons(actions, busy, controls.action)
    BarButton(Res.drawable.ic_info, Res.string.action_info, onClick = controls.toggleInfo)
  }
}

/** Share / copy as icon buttons, with the rest in a More menu; an open ring while downloading. */
@Composable
internal fun RowScope.PhotoActionButtons(
  actions: List<PhotoAction>,
  busy: Boolean,
  onAction: (PhotoAction) -> Unit,
) {
  if (actions.isEmpty()) return
  if (busy) {
    Box(Modifier.padding(horizontal = 8.dp)) { EnergyOpenRing(hue = EnergyHue.Aqua, size = 28.dp) }
    return
  }
  actions.filterNot { it.overflow }.forEach { a -> BarButton(a.icon, a.label) { onAction(a) } }
  val more = actions.filter { it.overflow }
  if (more.isEmpty()) return
  var open by remember { mutableStateOf(false) }
  Box {
    BarButton(Res.drawable.ic_more_vert, Res.string.action_more) { open = true }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
      more.forEach { a ->
        DropdownMenuItem(
          text = { Text(stringResource(a.label)) },
          leadingIcon = { Icon(painterResource(a.icon), null) },
          onClick = {
            open = false
            onAction(a)
          },
        )
      }
    }
  }
}

@Preview(name = "Viewer top bar - phone", widthDp = 412)
@Composable
private fun ViewerTopBarPhonePreview() {
  PreviewTheme(dark = true) {
    ViewerTopBar(
      "PXL_20260502_173010.jpg",
      1,
      5,
      false,
      PreviewControls,
      listOf(PhotoAction.Share, PhotoAction.CopyImage),
      busy = false,
    )
  }
}

@Preview(name = "Viewer top bar - downloading", widthDp = 412)
@Composable
private fun ViewerTopBarBusyPreview() {
  PreviewTheme(dark = false) {
    ViewerTopBar(
      "PXL_20260502_173010.jpg",
      1,
      5,
      false,
      PreviewControls,
      listOf(PhotoAction.Share, PhotoAction.CopyImage),
      busy = true,
    )
  }
}

@Preview(name = "Viewer top bar - desktop", widthDp = 1100)
@Composable
private fun ViewerTopBarDesktopPreview() {
  PreviewTheme(dark = true) {
    ViewerTopBar(
      "goa_beach_1.jpg",
      0,
      5,
      true,
      PreviewControls,
      listOf(PhotoAction.CopyImage, PhotoAction.CopyFile),
      busy = false,
    )
  }
}

private val PreviewControls =
  ViewerControls(back = {}, go = {}, zoom = {}, toggleInfo = {}, action = {})

@Composable
internal fun BarButton(
  icon: DrawableResource,
  label: StringResource,
  enabled: Boolean = true,
  onClick: () -> Unit,
) {
  val text = stringResource(label)
  IconTooltip(text) {
    EnergyIconButton(onClick = onClick, enabled = enabled, hue = EnergyHue.Aqua) {
      Icon(painterResource(icon), text, tint = Color.White)
    }
  }
}

/**
 * Runs share / copy for the viewer: one at a time, busy while downloading, result in [snackbar].
 */
@Stable
class PhotoActionRunner
internal constructor(
  val platform: PhotoActions,
  private val files: () -> OriginalFiles,
  private val scope: CoroutineScope,
  val snackbar: SnackbarHostState,
) {
  var busy by mutableStateOf(false)
    private set

  fun run(action: PhotoAction, photo: GalleryPhoto) {
    if (busy) return
    busy = true
    scope.launch {
      val message =
        try {
          platform.run(action, photo, files())?.let { getString(it) }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          getString(Res.string.photo_action_failed, e.message ?: e::class.simpleName.orEmpty())
        } finally {
          busy = false
        }
      if (message != null) snackbar.showSnackbar(message)
    }
  }
}

@Composable
fun rememberPhotoActionRunner(config: ServerConfig): PhotoActionRunner {
  val platform = rememberPhotoActions()
  val http = koinInject<HttpClient>(qualifier = ImageHttp)
  val current by rememberUpdatedState(config)
  val scope = rememberCoroutineScope()
  return remember(platform, http, scope) {
    PhotoActionRunner(platform, { OriginalFiles(http, current) }, scope, SnackbarHostState())
  }
}
