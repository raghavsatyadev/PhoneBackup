package io.github.raghavsatyadev.phonebackup.shared.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay

/**
 * Screen transitions: a new screen slides in from the end and the old one moves a little the other
 * way (Material shared axis X); Back and predictive back play the exact reverse using the same
 * curve. Tabs fade through instead of sliding (see [TabMetadata]).
 */
object NavTransitions {
  /** Forward navigation. */
  fun <T : Any> push(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    if (targetState.grows()) hold() else forward()
  }

  /** Back (button, Escape, or a back gesture that was not tracked). */
  fun <T : Any> pop(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    if (initialState.grows()) hold() else backward()
  }

  /** Going deeper: the new content slides in from the end. */
  fun forward(): ContentTransform =
    (slideInHorizontally(slide) { it / SHIFT } + fadeIn(fadeInSpec)) togetherWith
      (slideOutHorizontally(slide) { -it / SHIFT } + fadeOut(fadeOutSpec))

  /** Going back: [forward] in reverse. */
  fun backward(): ContentTransform =
    (slideInHorizontally(slide) { -it / SHIFT } + fadeIn(fadeInSpec)) togetherWith
      (slideOutHorizontally(slide) { it / SHIFT } + fadeOut(fadeOutSpec))

  /**
   * Predictive back: returns the exact same [backward] transition as [pop] for every edge, since
   * AnimatedContent keeps the predictive spec for the committed pop.
   */
  fun <T : Any> predictivePop(): AnimatedContentTransitionScope<Scene<T>>.(Int) -> ContentTransform = {
    if (initialState.grows()) hold() else backward()
  }

  /**
   * Both screens hold still while a detail screen grows out of its card (or shrinks back into it):
   * the shared bounds carry the whole motion, and the old screen stays drawn until its last frames.
   *
   * Both tracks must be real, timed animations that span the container's full duration. Under
   * predictive back NavDisplay drives a SeekableTransitionState and seeks by the longest track:
   * `EnterTransition.None`, or a fade to alpha 1, gives it nothing to seek, so the gesture stops
   * scrubbing and the sharedBounds snap to the end. A near-invisible `fadeIn(initialAlpha = 0.99f)`
   * and a `fadeOut` delayed to the last [HOLD_FADE_DURATION] ms keep both screens on screen while
   * the bounds move, and give the transition a seekable length of [CONTAINER_DURATION].
   */
  fun hold(): ContentTransform =
    fadeIn(tween(CONTAINER_DURATION), initialAlpha = 0.99f) togetherWith
      fadeOut(tween(HOLD_FADE_DURATION, delayMillis = CONTAINER_DURATION - HOLD_FADE_DURATION))

  /** Switching between bottom tabs: fade through, no sideways motion. */
  fun fadeThrough(): ContentTransform =
    (fadeIn(tween(210, delayMillis = 90)) + scaleIn(tween(210, delayMillis = 90), initialScale = 0.94f)) togetherWith
      fadeOut(tween(90))

  /** Metadata for a tab's entry, so moving to or from it fades through instead of sliding. */
  val TabMetadata: Map<String, Any> by lazy {
    NavDisplay.transitionSpec { fadeThrough() } +
      NavDisplay.popTransitionSpec { fadeThrough() } +
      NavDisplay.predictivePopTransitionSpec { fadeThrough() }
  }

  // A fixed-duration tween: predictive back seeks it by duration, and nothing overshoots.
  private val slide: FiniteAnimationSpec<IntOffset> = tween(350, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
  private val fadeInSpec = tween<Float>(220, delayMillis = 50)
  private val fadeOutSpec = tween<Float>(150)

  /** The old screen moves a fifth of the width. */
  private const val SHIFT = 5

  /** The old screen fades only in the last frames of the hold. */
  private const val HOLD_FADE_DURATION = 80
}
