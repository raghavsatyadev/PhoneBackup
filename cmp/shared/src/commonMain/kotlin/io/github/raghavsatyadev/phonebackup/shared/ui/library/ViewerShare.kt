@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalAnimationApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.nav.LocalSharedTransitionScope
import io.github.raghavsatyadev.phonebackup.shared.nav.rememberSeekableSharedContentState

/** What a photo grid and the viewer over it share, so a thumbnail grows into the viewer and back. */
class ViewerShare(val transition: Transition<ViewerState?>) {
  /** The photo on the viewer's current page; null until the pager reports one. */
  var pagedId by mutableStateOf<String?>(null)
}

val LocalViewerShare = staticCompositionLocalOf<ViewerShare?> { null }

/**
 * The open viewer's AnimatedContent scope, provided only inside the viewer, so nothing outlives the
 * content it came from.
 */
private val LocalViewerScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

private const val DURATION = 320
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun photoKey(id: String) = "viewer-photo-$id"

/**
 * [grid] with the photo viewer over it. The open photo is a shared element between its thumbnail and
 * the viewer, and [transition] drives it, so a back swipe drags the photo back into the grid.
 */
@Composable
internal fun ViewerHost(
  transition: Transition<ViewerState?>,
  state: LibraryUiState,
  onEvent: (LibraryEvent) -> Unit,
  grid: @Composable () -> Unit,
) {
  val share = remember(transition) { ViewerShare(transition) }
  CompositionLocalProvider(LocalViewerShare provides share) {
    grid()
    transition.AnimatedContent(
      // Fades only: the shared photo carries the motion. No size animation, so nothing clips it.
      transitionSpec = {
        when {
          targetState != null -> fadeIn(tween(DURATION)) togetherWith ExitTransition.None
          // Both tracks span DURATION so predictive back can seek the close under the finger.
          else -> fadeIn(tween(DURATION), initialAlpha = 0.99f) togetherWith fadeOut(tween(DURATION))
        } using null
      },
      contentKey = { it != null },
    ) { open ->
      if (open != null) {
        CompositionLocalProvider(LocalViewerScope provides this) {
          // The next photo opened starts from its own thumbnail, not the last page of this one.
          DisposableEffect(share) { onDispose { share.pagedId = null } }
          PhotoViewer(state, open, onEvent)
        }
      }
    }
  }
}

/**
 * The viewer's bars leave in the first quarter of a close, so mid back swipe the photo's name never
 * shows over the grid's own top bar. No-op outside the viewer host (previews).
 */
@Composable
internal fun Modifier.viewerChromeExit(): Modifier {
  val scope = LocalViewerScope.current ?: return this
  val exit = with(scope) { Modifier.animateEnterExit(enter = EnterTransition.None, exit = fadeOut(tween(DURATION / 4))) }
  return then(exit)
}

/** A grid thumbnail that leaves the grid while its photo is open in the viewer. */
@Composable
internal fun SharedThumb(config: ServerConfig, photo: GalleryPhoto) {
  val share = LocalViewerShare.current
  val shared = LocalSharedTransitionScope.current
  if (share == null || shared == null) {
    Thumb(config, photo, Modifier.fillMaxSize())
    return
  }
  share.transition.AnimatedVisibility(
    visible = { open -> open == null || (share.pagedId ?: open.ids.getOrNull(open.index)) != photo.id },
    modifier = Modifier.fillMaxSize(),
    enter = EnterTransition.None,
    exit = fadeOut(tween(DURATION)),
  ) {
    Thumb(config, photo, shared.photoBounds(photo.id, this).fillMaxSize())
  }
}

/** The viewer's side of the shared photo; only the page on screen takes part. */
@Composable
internal fun Modifier.viewerPhotoShare(id: String, isCurrent: Boolean): Modifier {
  val scope = LocalViewerScope.current ?: return this
  val shared = LocalSharedTransitionScope.current ?: return this
  return if (isCurrent) then(shared.photoBounds(id, scope)) else this
}

@Composable
private fun SharedTransitionScope.photoBounds(id: String, visibility: AnimatedVisibilityScope): Modifier =
  Modifier.sharedBounds(
    sharedContentState = rememberSeekableSharedContentState(key = photoKey(id)),
    animatedVisibilityScope = visibility,
    boundsTransform = BoundsTransform { _, _ -> tween(DURATION, easing = Emphasized) },
    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.Center),
  )
