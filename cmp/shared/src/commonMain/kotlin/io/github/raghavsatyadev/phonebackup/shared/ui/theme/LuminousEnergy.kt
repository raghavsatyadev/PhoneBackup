package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme

/**
 * Calm hue-shifted luminous pulse line anchored to an active sync or face-indexing surface.
 * Derived from PhoneBackup's cobalt primary and warm amber tertiary seeds (±15° hue-shifted
 * luminance); falls back to a static gradient bar when animations are off.
 */
@Composable
fun LuminousPulseStrip(
  active: Boolean,
  modifier: Modifier = Modifier,
  height: Dp = 3.dp,
) {
  // Only a moving strip owns an infinite transition; a still one draws at the middle phase.
  val phase: State<Float>? =
    if (active && animationsEnabled()) {
      rememberInfiniteTransition(label = "luminousStrip")
        .animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
          label = "phase",
        )
    } else {
      null
    }
  val scheme = MaterialTheme.colorScheme
  val track = scheme.surfaceContainerHighest.copy(alpha = 0.65f)
  val primary = scheme.primary
  val warm = scheme.tertiary
  val glow = scheme.primaryContainer
  Canvas(modifier.fillMaxWidth().height(height).clip(CircleShape)) {
    drawRect(track)
    if (!active) return@Canvas
    val span = size.width * 0.55f
    val center = size.width * (0.15f + 0.70f * (phase?.value ?: 0.5f))
    drawRoundRect(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.Transparent, primary.copy(alpha = 0.85f), warm.copy(alpha = 0.72f), glow.copy(alpha = 0.9f), Color.Transparent),
          startX = center - span,
          endX = center + span,
        ),
      cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
    )
  }
}

/**
 * Target-anchored hue-shifted luminous border for active processing cards (device discovery,
 * face indexing). Static tinted border when [animationsEnabled] is false.
 */
fun Modifier.luminousEnergyBorder(active: Boolean, shape: Shape, strokeWidth: Dp = 1.5.dp): Modifier = composed {
  if (!active) return@composed this
  // Static border, with no infinite transition, when animations are off.
  val phase: State<Float>? =
    if (animationsEnabled()) {
      rememberInfiniteTransition(label = "luminousBorder")
        .animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
          label = "borderPhase",
        )
    } else {
      null
    }
  val scheme = MaterialTheme.colorScheme
  val c1 = scheme.primary.copy(alpha = 0.55f)
  val c2 = scheme.tertiary.copy(alpha = 0.45f)
  val c3 = scheme.primaryContainer.copy(alpha = 0.70f)
  drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val shift = size.width * ((phase?.value ?: 0.35f) - 0.5f) * 0.8f
    drawOutline(
      outline = outline,
      brush =
        Brush.linearGradient(
          colors = listOf(c1, c3, c2, c1),
          start = Offset(shift, 0f),
          end = Offset(size.width + shift, size.height),
        ),
      style = Stroke(width = strokeWidth.toPx()),
    )
  }
}

/**
 * Translucent "1 + 1 = 3" hue-shifted surface backdrop for editorial contact-sheet heroes:
 * two overlapping low-alpha domain washes (cobalt primary + warm amber tertiary) ignite a third
 * intermediate tone without losing text contrast.
 */
@Composable
fun LuminousContactSheetHero(
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.extraLarge,
  active: Boolean = false,
  content: @Composable BoxScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val base = scheme.surfaceContainerLow
  val washA = scheme.primary.copy(alpha = 0.14f)
  val washB = scheme.tertiary.copy(alpha = 0.12f)
  Box(
    modifier =
      modifier
        .clip(shape)
        .luminousEnergyBorder(active = active, shape = shape)
        .drawBehind {
          drawRect(base)
          drawCircle(
            brush = Brush.radialGradient(listOf(washA, Color.Transparent), Offset(size.width * 0.18f, size.height * 0.15f), size.maxDimension * 0.85f),
            radius = size.maxDimension * 0.85f,
            center = Offset(size.width * 0.18f, size.height * 0.15f),
          )
          drawCircle(
            brush = Brush.radialGradient(listOf(washB, Color.Transparent), Offset(size.width * 0.86f, size.height * 0.85f), size.maxDimension * 0.75f),
            radius = size.maxDimension * 0.75f,
            center = Offset(size.width * 0.86f, size.height * 0.85f),
          )
        },
    content = content,
  )
}

@Preview(name = "Luminous Hero - Light", showBackground = true, widthDp = 380)
@Composable
private fun LuminousHeroLightPreview() {
  PreviewTheme(dark = false) {
    LuminousContactSheetHero(active = true, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Column(Modifier.padding(16.dp)) {
        Text("Finding faces locally", style = MaterialTheme.typography.titleMedium)
        LuminousPulseStrip(active = true, modifier = Modifier.padding(top = 10.dp))
      }
    }
  }
}

@Preview(
  name = "Luminous Hero - Dark",
  showBackground = true,
  widthDp = 380,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun LuminousHeroDarkPreview() {
  PreviewTheme(dark = true) {
    Surface {
      LuminousContactSheetHero(active = true, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(16.dp)) {
          Text("Finding faces locally", style = MaterialTheme.typography.titleMedium)
          LuminousPulseStrip(active = true, modifier = Modifier.padding(top = 10.dp))
        }
      }
    }
  }
}
