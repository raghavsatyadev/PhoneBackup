@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.motion.animateCountUp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled as appKitAnimationsEnabled
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * False when the device has animations off or AppKit's reduce-motion preference is active. Compose
 * animations end at once by themselves on 0x duration scale; this flag also gates endless loops,
 * wavy bars, and non-essential motion.
 */
@Composable fun animationsEnabled(): Boolean = appKitAnimationsEnabled()

/**
 * Animates a whole number using AppKit's [animateCountUp], snapping directly to [target] in Compose
 * previews so frame-0 renders never show a blank `0`.
 */
@Composable
internal fun rememberCountUpInt(target: Int): Int {
  val animated by animateCountUp(target)
  return if (LocalInspectionMode.current) target else animated.roundToInt()
}

/**
 * The screen's one decorative motion: a Material shape turning slowly (one turn a minute) behind
 * [content]. Stands still when animations are off.
 */
@Composable
fun DriftingShape(
  modifier: Modifier = Modifier,
  size: Dp = 160.dp,
  content: @Composable () -> Unit,
) {
  val turn: State<Float>? =
    if (animationsEnabled()) {
      rememberInfiniteTransition(label = "drift")
        .animateFloat(
          initialValue = 0f,
          targetValue = 360f,
          animationSpec = infiniteRepeatable(tween(DRIFT_PERIOD_MILLIS, easing = LinearEasing)),
          label = "turn",
        )
    } else {
      null
    }
  val shape = MaterialShapes.Cookie9Sided.toShape()
  Box(modifier.size(size), contentAlignment = Alignment.Center) {
    Box(
      Modifier.size(size)
        .graphicsLayer { rotationZ = turn?.value ?: 0f }
        .background(MaterialTheme.colorScheme.primaryContainer, shape)
    )
    content()
  }
}

/**
 * A Borealis open-ring loader that shows only after [delayMillis], so a quick wait does not flash.
 */
@Composable
fun DelayedLoadingIndicator(
  modifier: Modifier = Modifier,
  delayMillis: Long = 400,
  hue: EnergyHue = EnergyHue.Aqua,
  size: Dp = 36.dp,
) {
  val inspect = LocalInspectionMode.current
  var visible by remember { mutableStateOf(inspect) }
  LaunchedEffect(inspect) {
    if (!inspect) {
      delay(delayMillis)
      visible = true
    }
  }
  if (visible) {
    Box(modifier, contentAlignment = Alignment.Center) { EnergyOpenRing(hue = hue, size = size) }
  } else {
    Box(modifier.size(size))
  }
}

private const val DRIFT_PERIOD_MILLIS = 60_000
