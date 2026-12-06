@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import io.github.raghavsatyadev.phonebackup.shared.ui.IconTooltip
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

/** The viewer's top bar: back, file name, desktop zoom and paging, share and copy, details. */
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
  TopAppBar(
    title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    navigationIcon = { BarButton(Res.drawable.ic_arrow_back, Res.string.action_back, onClick = controls.back) },
    actions = {
      if (showDesktopControls) {
        BarButton(Res.drawable.ic_zoom_out, Res.string.action_zoom_out) { controls.zoom(1f / ZoomStep) }
        BarButton(Res.drawable.ic_fit_screen, Res.string.action_zoom_reset) { controls.zoom(0f) }
        BarButton(Res.drawable.ic_zoom_in, Res.string.action_zoom_in) { controls.zoom(ZoomStep) }
        BarButton(Res.drawable.ic_chevron_left, Res.string.action_previous, enabled = page > 0) { controls.go(-1) }
        BarButton(Res.drawable.ic_chevron_right, Res.string.action_next_photo, enabled = page < count - 1) { controls.go(1) }
      }
      PhotoActionButtons(actions, busy, controls.action)
      BarButton(Res.drawable.ic_info, Res.string.action_info, onClick = controls.toggleInfo)
    },
    colors =
      TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Black.copy(alpha = 0.45f),
        titleContentColor = Color.White,
        navigationIconContentColor = Color.White,
        actionIconContentColor = Color.White,
      ),
  )
}

/** Share / copy as icon buttons, with the rest in a More menu; a loading indicator while downloading. */
@Composable
internal fun RowScope.PhotoActionButtons(actions: List<PhotoAction>, busy: Boolean, onAction: (PhotoAction) -> Unit) {
  if (actions.isEmpty()) return
  if (busy) {
    Box(Modifier.padding(horizontal = 4.dp)) { LoadingIndicator(Modifier.size(40.dp), color = Color.White) }
    return
  }
  actions.filterNot { it.overflow }.forEach { a -> BarButton(a.icon, a.label) { onAction(a) } }
  val more = actions.filter { it.overflow }
  if (more.isEmpty()) return
  var open by remember { mutableStateOf(false) }
  Box {
    BarButton(Res.drawable.ic_more_vert, Res.string.action_more) { open = true }
    DropdownMenuPopup(expanded = open, onDismissRequest = { open = false }) {
      DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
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
}

@Preview(name = "Viewer top bar - phone", widthDp = 412)
@Composable
private fun ViewerTopBarPhonePreview() {
  PreviewTheme(dark = true) {
    ViewerTopBar("PXL_20260502_173010.jpg", 1, 5, false, PreviewControls, listOf(PhotoAction.Share, PhotoAction.CopyImage), busy = false)
  }
}

@Preview(name = "Viewer top bar - downloading", widthDp = 412)
@Composable
private fun ViewerTopBarBusyPreview() {
  PreviewTheme(dark = false) {
    ViewerTopBar("PXL_20260502_173010.jpg", 1, 5, false, PreviewControls, listOf(PhotoAction.Share, PhotoAction.CopyImage), busy = true)
  }
}

@Preview(name = "Viewer top bar - desktop", widthDp = 1100)
@Composable
private fun ViewerTopBarDesktopPreview() {
  PreviewTheme(dark = true) {
    ViewerTopBar("goa_beach_1.jpg", 0, 5, true, PreviewControls, listOf(PhotoAction.CopyImage, PhotoAction.CopyFile), busy = false)
  }
}

private val PreviewControls = ViewerControls(back = {}, go = {}, zoom = {}, toggleInfo = {}, action = {})

@Composable
internal fun BarButton(icon: DrawableResource, label: StringResource, enabled: Boolean = true, onClick: () -> Unit) {
  val text = stringResource(label)
  IconTooltip(text) {
    IconButton(onClick = onClick, enabled = enabled, shapes = IconButtonDefaults.shapes()) {
      Icon(painterResource(icon), text)
    }
  }
}

/** Runs share / copy for the viewer: one at a time, busy while downloading, result in [snackbar]. */
@Stable
class PhotoActionRunner internal constructor(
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
