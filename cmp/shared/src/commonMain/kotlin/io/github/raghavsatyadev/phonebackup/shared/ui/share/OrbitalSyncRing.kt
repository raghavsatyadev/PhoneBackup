package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_cloud_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import org.jetbrains.compose.resources.painterResource

/**
 * Centerpiece Borealis volumetric orbital sync ring for [ShareHeroCard]. Renders a hue-shifting
 * Aqua-to-Emerald sweep arc with an orbiting energy satellite during active transfers, a luminous
 * Emerald checkmark orb on completion, and a quiet glass halo when standing by.
 */
@Composable
internal fun OrbitalSyncRing(
  active: Boolean,
  allDone: Boolean,
  connected: Boolean,
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val motionOn = animationsEnabled()
  val clamped = progress.coerceIn(0f, 1f)
  val smoothProgress by
    animateFloatAsState(
      targetValue = if (allDone) 1f else clamped,
      animationSpec = AppMotion.effectsOrSnap(motionOn),
      label = "orbitalProgress",
    )

  val orbitAngle =
    if (active && motionOn) {
      rememberInfiniteTransition(label = "orbitalSync")
        .animateFloat(
          initialValue = 0f,
          targetValue = 360f,
          animationSpec =
            infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
          label = "orbitAngle",
        )
        .value
    } else {
      -90f
    }

  val activeHue =
    when {
      allDone -> EnergyHue.Emerald
      active -> EnergyHue.Aqua
      connected -> EnergyHue.Aqua
      else -> EnergyHue.Gold
    }
  val stops = activeHue.fill()
  val track = scheme.onSurface.copy(alpha = 0.12f)
  val coreBrush =
    if (allDone || active) {
      Brush.linearGradient(stops)
    } else {
      Brush.linearGradient(
        listOf(scheme.onSurface.copy(alpha = 0.08f), scheme.onSurface.copy(alpha = 0.05f))
      )
    }
  val coreFg =
    when {
      allDone || active -> Color(0xFF07130D)
      connected -> scheme.primary
      else -> scheme.tertiary
    }

  Box(modifier = modifier.size(104.dp), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = 6.dp.toPx()
      val pad = strokePx + 6.dp.toPx()
      val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
      val topLeft = Offset(pad, pad)
      val center = Offset(size.width / 2f, size.height / 2f)
      val ringRadius = arcSize.minDimension / 2f

      if (active || allDone) {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                listOf(stops.first().copy(alpha = if (active) 0.30f else 0.18f), Color.Transparent),
              center = center,
              radius = size.minDimension / 2f,
            ),
          radius = size.minDimension / 2f,
          center = center,
        )
      }

      drawArc(
        color = track,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      val sweep = smoothProgress * 360f
      if (sweep > 0.5f) {
        drawArc(
          brush = Brush.sweepGradient(stops + stops.first(), center = center),
          startAngle = -90f,
          sweepAngle = sweep,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }

      if (active) {
        val rad = orbitAngle * PI.toFloat() / 180f
        val dot = Offset(center.x + cos(rad) * ringRadius, center.y + sin(rad) * ringRadius)
        drawCircle(color = stops.last().copy(alpha = 0.40f), radius = 8.dp.toPx(), center = dot)
        drawCircle(color = stops.last(), radius = 4.dp.toPx(), center = dot)
      }
    }

    Box(
      modifier = Modifier.size(62.dp).background(coreBrush, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      if (active && smoothProgress > 0.005f) {
        Text(
          text = "${(smoothProgress * 100f).roundToInt()}%",
          style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
          fontWeight = FontWeight.Bold,
          color = coreFg,
        )
      } else {
        val icon =
          when {
            allDone -> Res.drawable.ic_check_circle
            connected -> Res.drawable.ic_cloud_upload
            else -> Res.drawable.ic_wifi
          }
        Icon(
          painter = painterResource(icon),
          contentDescription = null,
          tint = coreFg,
          modifier = Modifier.size(28.dp),
        )
      }
    }
  }
}

@Preview(uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Composable
private fun OrbitalSyncRingActiveDarkPreview() {
  PreviewTheme(dark = true) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
      OrbitalSyncRing(active = true, allDone = false, connected = true, progress = 0.64f)
    }
  }
}

@Preview
@Composable
private fun OrbitalSyncRingDoneLightPreview() {
  PreviewTheme(dark = false) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
      OrbitalSyncRing(active = false, allDone = true, connected = true, progress = 1f)
    }
  }
}
