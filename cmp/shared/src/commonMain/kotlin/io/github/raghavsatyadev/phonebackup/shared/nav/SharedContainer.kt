@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.phonebackup.shared.nav

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope

private const val GROWS = "phonebackup.containerTransform"

/** Entry metadata: a screen that grows out of the card that opened it. */
val growsFromCard: Map<String, Any> = mapOf(GROWS to true)

/** True when the top screen of this scene grows out of a card. */
fun Scene<*>.grows(): Boolean = entries.lastOrNull()?.metadata?.get(GROWS) == true

/** The container of saved PC [localId]: its card in the PC list and its edit screen. */
fun serverContainerKey(localId: String): String = "server-card-$localId"

/** The container of the add-by-address button and the empty PC form it opens. */
const val NEW_SERVER_CONTAINER_KEY = "server-new"

/**
 * Corner of the add-by-address extended FAB, pinned on the FAB and passed as the morph's start
 * corner. It equals M3's default extended FAB shape (CornerLarge, i.e. this theme's shapes.large).
 */
val NewServerCorner: Dp = 24.dp

/** The container of person [id]: their card in the People grid and their photos screen. */
fun personContainerKey(id: Long): String = "person-$id"

/** The container of the album, category or event [name]: its card and its photo grid. */
fun bucketContainerKey(name: String): String = "bucket-$name"

/** The container of backup [id] (desktop): its card in the Backup tab and its detail screen. */
fun transferContainerKey(id: String): String = "transfer-$id"

/**
 * Length of the container morph in [sharedContainer]; [NavTransitions] holds the screens for
 * exactly this long so the hold matches the morph.
 */
internal const val CONTAINER_DURATION = 400
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val CardCorner: Dp = 24.dp

/**
 * A container transform: the card and the screen it opens (e.g. a PC card and its edit form) mark their containers with the same [key],
 * and the screen grows out of the card. Back plays the same motion in reverse for the back arrow,
 * the Back key and the edge swipe alike (NavDisplay seeks it under the finger), because the
 * screens hold still meanwhile (see [NavTransitions.hold]) and only the shared bounds move.
 *
 * Each side keeps its own final layout, clipped by the moving bounds, so text never reflows
 * mid-flight. The [fullScreen] side rounds its corners from the card's to square as it opens.
 * [cardCorner] is the small side's real corner radius (cards 24.dp), passed on both sides so the
 * morph starts and ends on the true shape. Does nothing outside the nav host (previews).
 */
@Composable
fun Modifier.sharedContainer(key: String, fullScreen: Boolean = false, cardCorner: Dp = CardCorner): Modifier =
  if (LocalSharedTransitionScope.current == null) this
  else sharedContainer(key, LocalNavAnimatedContentScope.current, fullScreen, cardCorner)

/** [sharedContainer] for content that swaps inside one screen, driven by [visibility]. */
@Composable
fun Modifier.sharedContainer(
  key: String,
  visibility: AnimatedVisibilityScope,
  fullScreen: Boolean = false,
  cardCorner: Dp = CardCorner,
): Modifier {
  val transition = LocalSharedTransitionScope.current ?: return this
  // The screen stays opaque while it shrinks and fades only at the end, where the card fades
  // back in; on open the card fades out fast and the screen fades in.
  val enter = if (fullScreen) fadeIn(tween(150)) else fadeIn(tween(90, delayMillis = 240))
  val exit = if (fullScreen) fadeOut(tween(90, delayMillis = 240)) else fadeOut(tween(90))
  val corner by
    visibility.transition.animateDp(
      transitionSpec = { tween(CONTAINER_DURATION, easing = Emphasized) },
      label = "container corner",
    ) {
      if (fullScreen && it == EnterExitState.Visible) 0.dp else cardCorner
    }
  val containerShape = RoundedCornerShape(corner)
  // The screens that grow from cards sit on the Scaffold default (colorScheme.background).
  val backdrop = MaterialTheme.colorScheme.background
  return with(transition) {
    val sharedState = rememberSeekableSharedContentState(key = key)
    this@sharedContainer.sharedBounds(
        sharedContentState = sharedState,
        animatedVisibilityScope = visibility,
        enter = enter,
        exit = exit,
        boundsTransform = BoundsTransform { _, _ -> tween(CONTAINER_DURATION, easing = Emphasized) },
        resizeMode =
          SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
        clipInOverlayDuringTransition = OverlayClip(containerShape),
      )
      .skipToLookaheadSize()
      // A screen shrinking into its card is an opaque, crisply rounded surface the whole way, so
      // the list behind never shows through it and nothing inside draws past its corners. It
      // clips only while a matching card exists: a full screen that opens or covers another
      // screen with no shared partner (e.g. a pairing screen over a PC form) stays square.
      .then(
        if (fullScreen) {
          Modifier.graphicsLayer {
              shape = containerShape
              clip = sharedState.isMatchFound && corner > 0.dp
            }
            .background(backdrop)
        } else {
          Modifier
        }
      )
  }
}
