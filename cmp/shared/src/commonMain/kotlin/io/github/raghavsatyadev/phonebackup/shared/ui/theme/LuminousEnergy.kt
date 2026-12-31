package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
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
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.energy.rememberContinuousEnergyTime
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme

/**
 * Hue-shifted luminous pulse strip anchored to an active LAN sync or face-indexing surface. Uses
 * Borealis Aqua-to-Emerald energy fill; holds still when animations are off.
 */
@Composable
fun LuminousPulseStrip(
  active: Boolean,
  modifier: Modifier = Modifier,
  height: Dp = 4.dp,
  hue: EnergyHue = EnergyHue.Aqua,
) {
  val phase: State<Float>? =
    if (active && animationsEnabled()) {
      rememberInfiniteTransition(label = "luminousStrip")
        .animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec =
            infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
          label = "phase",
        )
    } else {
      null
    }
  val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
  val stops = hue.fill()
  Canvas(modifier.fillMaxWidth().height(height).clip(CircleShape)) {
    drawRect(track)
    if (!active) return@Canvas
    val span = size.width * 0.52f
    val center = size.width * (0.16f + 0.68f * (phase?.value ?: 0.5f))
    drawRoundRect(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.Transparent) + stops + listOf(Color.Transparent),
          startX = center - span,
          endX = center + span,
        ),
      cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
    )
  }
}

/**
 * Target-anchored hue-shifted luminous border for active processing cards (device discovery, face
 * indexing). Static tinted border when [animationsEnabled] is false.
 */
fun Modifier.luminousEnergyBorder(
  active: Boolean,
  shape: Shape,
  strokeWidth: Dp = 1.5.dp,
  hue: EnergyHue = EnergyHue.Aqua,
): Modifier = composed {
  if (!active) return@composed this
  val phase: State<Float>? =
    if (animationsEnabled()) {
      rememberInfiniteTransition(label = "luminousBorder")
        .animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec =
            infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
          label = "borderPhase",
        )
    } else {
      null
    }
  val stops = hue.fill()
  drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val shift = size.width * ((phase?.value ?: 0.35f) - 0.5f) * 0.8f
    drawOutline(
      outline = outline,
      brush =
        Brush.linearGradient(
          colors = stops + stops.first(),
          start = Offset(shift, 0f),
          end = Offset(size.width + shift, size.height),
        ),
      style = Stroke(width = strokeWidth.toPx()),
    )
  }
}

/**
 * Borealis smoked/frost glass hero panel with an anchored aurora glow for editorial contact-sheet
 * banners and LAN discovery cards.
 */
@Composable
fun LuminousContactSheetHero(
  modifier: Modifier = Modifier,
  shape: CornerBasedShape = MaterialTheme.shapes.extraLarge,
  active: Boolean = false,
  hue: EnergyHue = EnergyHue.Aqua,
  content: @Composable BoxScope.() -> Unit,
) {
  val auroraTime =
    if (active && animationsEnabled()) rememberContinuousEnergyTime()
    else remember { mutableFloatStateOf(0f) }
  GlassPanel(
    modifier = modifier.luminousEnergyBorder(active = active, shape = shape, hue = hue),
    shape = shape,
    hue = if (active) hue else null,
    glow = { if (active) 0.85f else 0.35f },
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .aurora(
            hue = { hue },
            shape = AuroraShape.ARC,
            time = auroraTime,
            gain = { if (active) 0.42f else 0.24f },
          ),
      content = content,
    )
  }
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
    Box(Modifier.background(MaterialTheme.colorScheme.background)) {
      LuminousContactSheetHero(active = true, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(16.dp)) {
          Text("Finding faces locally", style = MaterialTheme.typography.titleMedium)
          LuminousPulseStrip(active = true, modifier = Modifier.padding(top = 10.dp))
        }
      }
    }
  }
}
