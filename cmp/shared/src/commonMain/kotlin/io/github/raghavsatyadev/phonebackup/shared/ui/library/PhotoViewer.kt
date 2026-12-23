@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalTelephotoApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewViewerPair
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryClient
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_next_photo
import io.github.raghavsatyadev.phonebackup.shared.resources.action_previous
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_chevron_left
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_chevron_right
import io.github.raghavsatyadev.phonebackup.shared.ui.isDesktop
import kotlinx.coroutines.launch
import me.saket.telephoto.ExperimentalTelephotoApi
import me.saket.telephoto.flick.FlickToDismiss
import me.saket.telephoto.flick.FlickToDismissState
import me.saket.telephoto.flick.rememberFlickToDismissState
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.ZoomableContentLocation
import me.saket.telephoto.zoomable.ZoomableState
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal const val ZoomStep = 1.5f

/**
 * Full-screen photo viewer in the style of Google Photos: swipe for the next photo, pinch or
 * double-tap to zoom, swipe down to close, tap to hide the bars. Desktop gets buttons and keys
 * (arrows, + / - / 0, I, Esc) for the same controls.
 */
@Composable
fun PhotoViewer(state: LibraryUiState, viewer: ViewerState, onEvent: (LibraryEvent) -> Unit) {
  var bars by rememberSaveable { mutableStateOf(true) }
  var info by rememberSaveable { mutableStateOf(isDesktop) }
  val runner = rememberPhotoActionRunner(state.config)
  Box(Modifier.fillMaxSize()) {
    PhotoViewerContent(
      state = state,
      viewer = viewer,
      bars = bars,
      info = info,
      onToggleBars = { bars = !bars },
      onToggleInfo = { info = !info },
      onEvent = onEvent,
      actionsFor = runner.platform::available,
      busy = runner.busy,
      onAction = runner::run,
    )
    SnackbarHost(runner.snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
  }
}

/** Stateless full-screen photo viewer content with explicit [bars] and [info] flags. */
@Composable
fun PhotoViewerContent(
  state: LibraryUiState,
  viewer: ViewerState,
  bars: Boolean,
  info: Boolean,
  onToggleBars: () -> Unit,
  onToggleInfo: () -> Unit,
  onEvent: (LibraryEvent) -> Unit,
  modifier: Modifier = Modifier,
  showDesktopControls: Boolean = isDesktop,
  actionsFor: (GalleryPhoto) -> List<PhotoAction> = { emptyList() },
  busy: Boolean = false,
  onAction: (PhotoAction, GalleryPhoto) -> Unit = { _, _ -> },
) {
  val byId = state.photos.associateBy { it.id }
  val photos = viewer.ids.mapNotNull { byId[it] }
  // A new ViewerState (opening similar shots) starts a new pager at its own index.
  val pager = key(viewer) {
    rememberPagerState(initialPage = viewer.index.coerceIn(0, (photos.size - 1).coerceAtLeast(0))) { photos.size }
  }
  val scope = rememberCoroutineScope()
  val zooms = remember { mutableStateMapOf<String, ZoomableState>() }
  val current = photos.getOrNull(pager.currentPage)
  // The grid hides the thumbnail of the photo on screen, so closing shrinks into that one.
  val share = LocalViewerShare.current
  SideEffect { share?.pagedId = current?.id }
  val controls =
    ViewerControls(
      back = { onEvent(LibraryEvent.Back) },
      go = { delta ->
        if (photos.isEmpty()) return@ViewerControls
        scope.launch { pager.animateScrollToPage((pager.currentPage + delta).coerceIn(0, photos.lastIndex)) }
      },
      zoom = { factor ->
        val z = current?.let { zooms[it.id] }
        if (z != null) scope.launch { if (factor == 0f) z.resetZoom() else z.zoomBy(factor) }
      },
      toggleInfo = onToggleInfo,
      action = { a -> current?.let { p -> if (a in actionsFor(p)) onAction(a, p) } },
    )
  val inspect = LocalInspectionMode.current
  val focus = remember { FocusRequester() }
  LaunchedEffect(inspect) { if (!inspect) focus.requestFocus() }
  BoxWithConstraints(
    modifier
      .fillMaxSize()
      .background(Color.Black)
      .focusRequester(focus)
      .focusable()
      .onPreviewKeyEvent { e -> e.type == KeyEventType.KeyDown && controls.onKey(e) }
  ) {
    val stage: @Composable (Modifier) -> Unit = { m ->
      val actions = current?.let(actionsFor).orEmpty()
      Stage(state.config, photos, pager, zooms, current, bars, showDesktopControls, controls, actions, busy, onTap = onToggleBars, modifier = m)
    }
    val detailsShown = info && bars && current != null
    if (maxWidth > 840.dp) {
      Row(Modifier.fillMaxSize()) {
        stage(Modifier.weight(1f).fillMaxHeight())
        if (detailsShown) {
          DetailsPanel(Modifier.width(380.dp).fillMaxHeight()) { PhotoDetails(state, current!!, viewer, onEvent, Modifier) }
        }
      }
    } else {
      Column(Modifier.fillMaxSize()) {
        stage(Modifier.weight(1f).fillMaxWidth())
        if (detailsShown) {
          DetailsPanel(Modifier.fillMaxWidth().heightIn(max = this@BoxWithConstraints.maxHeight * 0.45f)) {
            PhotoDetails(state, current!!, viewer, onEvent, Modifier)
          }
        }
      }
    }
  }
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
      actionsFor = { listOf(PhotoAction.Share, PhotoAction.CopyImage) },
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
      actionsFor = { listOf(PhotoAction.Share, PhotoAction.CopyImage) },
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
      actionsFor = { listOf(PhotoAction.CopyImage, PhotoAction.CopyFile) },
    )
  }
}

/** Actions shared by the top bar, the side arrows and the keyboard. zoom(0f) resets. */
internal class ViewerControls(
  val back: () -> Unit,
  val go: (Int) -> Unit,
  val zoom: (Float) -> Unit,
  val toggleInfo: () -> Unit,
  val action: (PhotoAction) -> Unit,
) {
  fun onKey(e: KeyEvent): Boolean {
    if ((e.isCtrlPressed || e.isMetaPressed) && e.key == Key.C) {
      action(PhotoAction.CopyImage)
      return true
    }
    when (e.key) {
      Key.DirectionLeft, Key.PageUp -> go(-1)
      Key.DirectionRight, Key.PageDown -> go(1)
      Key.Plus, Key.Equals, Key.NumPadAdd -> zoom(ZoomStep)
      Key.Minus, Key.NumPadSubtract -> zoom(1f / ZoomStep)
      Key.Zero, Key.NumPad0 -> zoom(0f)
      Key.I -> toggleInfo()
      Key.Escape -> back()
      else -> return false
    }
    return true
  }
}

@Composable
private fun DetailsPanel(modifier: Modifier, content: @Composable () -> Unit) {
  Surface(modifier.viewerChromeExit(), color = MaterialTheme.colorScheme.surface) {
    Box(Modifier.verticalScroll(rememberScrollState())) { content() }
  }
}

/** The photo pager with the top bar and (on desktop) side arrows laid over it. */
@Composable
private fun Stage(
  config: ServerConfig,
  photos: List<GalleryPhoto>,
  pager: PagerState,
  zooms: SnapshotStateMap<String, ZoomableState>,
  current: GalleryPhoto?,
  bars: Boolean,
  showDesktopControls: Boolean,
  controls: ViewerControls,
  actions: List<PhotoAction>,
  busy: Boolean,
  onTap: () -> Unit,
  modifier: Modifier,
) {
  Box(modifier) {
    HorizontalPager(pager, Modifier.fillMaxSize(), key = { photos[it].id }, beyondViewportPageCount = 1) { page ->
      val photo = photos[page]
      ViewerPhotoPage(photo.id, isCurrent = photo.id == current?.id) {
        ZoomablePhoto(config, photo, zooms, onTap = onTap, onDismiss = controls.back)
      }
    }
    AnimatedVisibility(bars, Modifier.align(Alignment.TopCenter).viewerChromeExit(), enter = fadeIn(), exit = fadeOut()) {
      ViewerTopBar(current?.fileName.orEmpty(), pager.currentPage, photos.size, showDesktopControls, controls, actions, busy)
    }
    if (showDesktopControls && bars) {
      if (pager.currentPage > 0) {
        SideArrow(Modifier.align(Alignment.CenterStart), Res.drawable.ic_chevron_left, Res.string.action_previous) { controls.go(-1) }
      }
      if (pager.currentPage < photos.size - 1) {
        SideArrow(Modifier.align(Alignment.CenterEnd), Res.drawable.ic_chevron_right, Res.string.action_next_photo) { controls.go(1) }
      }
    }
  }
}

@Composable
private fun SideArrow(modifier: Modifier, icon: DrawableResource, label: StringResource, onClick: () -> Unit) {
  IconTooltip(stringResource(label), modifier.padding(12.dp).viewerChromeExit()) {
    FilledTonalIconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
      Icon(painterResource(icon), stringResource(label))
    }
  }
}

/** One page: the large preview, zoomable and flickable. Registers its zoom state for the buttons. */
@Composable
private fun ZoomablePhoto(
  config: ServerConfig,
  photo: GalleryPhoto,
  zooms: SnapshotStateMap<String, ZoomableState>,
  onTap: () -> Unit,
  onDismiss: () -> Unit,
) {
  val zoom = rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = 8f))
  DisposableEffect(photo.id, zoom) {
    zooms[photo.id] = zoom
    onDispose { if (zooms[photo.id] === zoom) zooms.remove(photo.id) }
  }
  val painter = rememberAsyncImagePainter(GalleryClient.thumbUrl(config, photo.id, large = true))
  val loaded by painter.state.collectAsStateWithLifecycle()
  val image: Painter? = (loaded as? AsyncImagePainter.State.Success)?.painter
  // The thumbnail stays until the large preview is placed, so the swap never shows a black frame.
  var largeReady by remember(photo.id) { mutableStateOf(false) }
  val share = LocalViewerShare.current
  LaunchedEffect(image) {
    if (image == null) {
      largeReady = false
      return@LaunchedEffect
    }
    val size = image.intrinsicSize
    if (size.isSpecified) zoom.setContentLocation(ZoomableContentLocation.scaledInsideAndCenterAligned(size))
    share?.onPhotoSize(photo.id, size)
    largeReady = true
  }
  val flick = rememberFlickToDismissState()
  // Close as soon as the flick is released: waiting for the photo to fly off left an empty black page.
  val flicked =
    flick.gestureState is FlickToDismissState.GestureState.Dismissing ||
      flick.gestureState is FlickToDismissState.GestureState.Dismissed
  if (flicked) LaunchedEffect(Unit) { onDismiss() }
  FlickToDismiss(state = flick, enabled = (zoom.zoomFraction ?: 0f) == 0f) {
    Box(Modifier.fillMaxSize()) {
      // Until the large preview is in, the grid's small thumbnail (already cached) stands in, so the
      // viewer never opens on a black page.
      if (!largeReady) {
        AsyncImage(
          model = GalleryClient.thumbUrl(config, photo.id),
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Image(
        painter = painter,
        contentDescription = photo.caption.ifBlank { photo.fileName },
        // Inside, not Fit: zoomable() scales the photo to fit itself.
        contentScale = ContentScale.Inside,
        modifier = Modifier.fillMaxSize().zoomable(zoom, onClick = { onTap() }),
      )
    }
  }
}
