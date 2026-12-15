package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.onboarding.DeviceLinkGraphic
import io.github.raghavsatyadev.appkit.onboarding.OnboardingVideoSource
import io.github.raghavsatyadev.appkit.onboarding.ShieldPulseGraphic
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_content_copy
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlin.math.PI
import kotlin.math.sin
import org.jetbrains.compose.resources.painterResource

/** Storyboard/video metadata shown on the welcome step of PhoneBackup onboarding. */
fun phoneBackupWelcomeVideoSource(): OnboardingVideoSource =
  OnboardingVideoSource(
    uri = "asset://onboarding/phone_to_pc_tunnel.mp4",
    title = "Phone to PC over local Wi-Fi",
    subtitle = "Direct LAN transfer straight to your folder — no cloud storage or subscriptions.",
    durationLabel = "0:15",
  )

/**
 * Custom animated Canvas graphic illustrating a Phone connected through an encrypted local Wi-Fi
 * tunnel to a PC Vault, with travelling data packets and a pulsing center shield halo.
 */
@Composable
fun EncryptedTunnelGraphic(modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val motionOn = animationsEnabled()
  val transition = rememberInfiniteTransition(label = "encryptedTunnel")
  val phase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
      label = "tunnelPhase",
    )
  val pulse by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
      label = "shieldPulse",
    )
  val t = if (motionOn) phase else 0.42f
  val breath = if (motionOn) pulse else 0.5f

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val cy = h * 0.52f

    // Soft ambient backdrop halo behind the encrypted tunnel.
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(colors.primary.copy(alpha = 0.20f + 0.08f * breath), colors.primary.copy(alpha = 0f)),
          center = Offset(w * 0.5f, cy),
          radius = minOf(w, h) * 0.55f,
        ),
      radius = minOf(w, h) * 0.55f,
      center = Offset(w * 0.5f, cy),
    )

    val phoneX = w * 0.17f
    val pcX = w * 0.83f
    val tunnelStart = phoneX + w * 0.09f
    val tunnelEnd = pcX - w * 0.11f
    val tunnelSpan = (tunnelEnd - tunnelStart).coerceAtLeast(1f)

    // Upper and lower Wi-Fi tunnel guide rails.
    val railOffset = h * 0.10f
    drawLine(
      color = colors.primary.copy(alpha = 0.28f),
      start = Offset(tunnelStart, cy - railOffset),
      end = Offset(tunnelEnd, cy - railOffset),
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = colors.primary.copy(alpha = 0.28f),
      start = Offset(tunnelStart, cy + railOffset),
      end = Offset(tunnelEnd, cy + railOffset),
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )

    // Travelling encrypted packets moving Phone -> PC.
    for (i in 0 until 4) {
      val progress = (t + i * 0.25f) % 1f
      val px = tunnelStart + tunnelSpan * progress
      val py = cy + sin(progress * 2f * PI.toFloat()) * (railOffset * 0.45f)
      val alpha = sin(progress * PI.toFloat()).coerceIn(0.15f, 1f)
      drawCircle(
        color = colors.tertiary.copy(alpha = alpha * 0.30f),
        radius = 12f,
        center = Offset(px, py),
      )
      drawCircle(
        color = colors.primary.copy(alpha = alpha),
        radius = 5.5f,
        center = Offset(px, py),
      )
    }

    // Center shield emblem representing local LAN encryption / token pairing.
    val shieldR = minOf(w, h) * (0.11f + 0.015f * breath)
    drawCircle(
      color = colors.primaryContainer,
      radius = shieldR * 1.18f,
      center = Offset(w * 0.5f, cy),
    )
    drawCircle(
      color = colors.primary.copy(alpha = 0.45f),
      radius = shieldR * 1.48f,
      center = Offset(w * 0.5f, cy),
      style = Stroke(width = 2.5f),
    )
    val shieldPath =
      Path().apply {
        moveTo(w * 0.5f, cy - shieldR * 0.72f)
        lineTo(w * 0.5f + shieldR * 0.62f, cy - shieldR * 0.36f)
        lineTo(w * 0.5f + shieldR * 0.50f, cy + shieldR * 0.34f)
        lineTo(w * 0.5f, cy + shieldR * 0.76f)
        lineTo(w * 0.5f - shieldR * 0.50f, cy + shieldR * 0.34f)
        lineTo(w * 0.5f - shieldR * 0.62f, cy - shieldR * 0.36f)
        close()
      }
    drawPath(shieldPath, color = colors.primary)

    // Left device: Phone silhouette.
    val phoneW = w * 0.13f
    val phoneH = h * 0.44f
    drawRoundRect(
      color = colors.secondaryContainer,
      topLeft = Offset(phoneX - phoneW / 2f, cy - phoneH / 2f),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(16f, 16f),
    )
    drawRoundRect(
      color = colors.primary,
      topLeft = Offset(phoneX - phoneW / 2f, cy - phoneH / 2f),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(16f, 16f),
      style = Stroke(width = 3.5f),
    )
    drawRoundRect(
      color = colors.onSecondaryContainer.copy(alpha = 0.35f),
      topLeft = Offset(phoneX - phoneW * 0.24f, cy - phoneH * 0.36f),
      size = Size(phoneW * 0.48f, 4f),
      cornerRadius = CornerRadius(2f, 2f),
    )

    // Right device: PC Vault monitor + stand.
    val pcW = w * 0.20f
    val pcH = h * 0.36f
    drawRoundRect(
      color = colors.tertiaryContainer,
      topLeft = Offset(pcX - pcW / 2f, cy - pcH / 2f - h * 0.03f),
      size = Size(pcW, pcH),
      cornerRadius = CornerRadius(16f, 16f),
    )
    drawRoundRect(
      color = colors.tertiary,
      topLeft = Offset(pcX - pcW / 2f, cy - pcH / 2f - h * 0.03f),
      size = Size(pcW, pcH),
      cornerRadius = CornerRadius(16f, 16f),
      style = Stroke(width = 3.5f),
    )
    // Vault bars inside PC screen.
    val barW = pcW * 0.58f
    drawRoundRect(
      color = colors.tertiary.copy(alpha = 0.55f),
      topLeft = Offset(pcX - barW / 2f, cy - pcH * 0.18f),
      size = Size(barW, 7f),
      cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
      color = colors.tertiary.copy(alpha = 0.35f),
      topLeft = Offset(pcX - barW / 2f, cy + pcH * 0.02f),
      size = Size(barW * 0.72f, 7f),
      cornerRadius = CornerRadius(4f, 4f),
    )
    // Monitor stand.
    drawLine(
      color = colors.tertiary,
      start = Offset(pcX - pcW * 0.22f, cy + pcH / 2f + h * 0.04f),
      end = Offset(pcX + pcW * 0.22f, cy + pcH / 2f + h * 0.04f),
      strokeWidth = 4.5f,
      cap = StrokeCap.Round,
    )
  }
}

/** Combined DeviceLink + ShieldPulse composition for PC Vault server setup steps. */
@Composable
fun VaultLinkShieldGraphic(modifier: Modifier = Modifier) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    DeviceLinkGraphic(modifier = Modifier.fillMaxSize())
    ShieldPulseGraphic(
      modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).size(64.dp),
    )
  }
}

/**
 * Interactive Desktop PC Server stage combining [VaultLinkShieldGraphic] with a copyable LAN
 * server address pill so users can immediately see and copy their PC's address while pairing.
 */
@Composable
fun PcServerLanStage(
  lanAddress: String?,
  copied: Boolean,
  onCopyAddress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize()) {
    VaultLinkShieldGraphic(
      modifier = Modifier.fillMaxSize().padding(bottom = if (lanAddress != null) 44.dp else 0.dp),
    )
    if (!lanAddress.isNullOrBlank()) {
      LanServerAddressPill(
        address = lanAddress,
        copied = copied,
        onCopy = onCopyAddress,
        modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}

@Composable
private fun LanServerAddressPill(
  address: String,
  copied: Boolean,
  onCopy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    onClick = onCopy,
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = if (copied) colors.primaryContainer else colors.surfaceContainerHigh,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (copied) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant,
      ),
    tonalElevation = 2.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        painter = painterResource(Res.drawable.ic_wifi),
        contentDescription = null,
        tint = if (copied) colors.onPrimaryContainer else colors.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = "LAN",
        style = MaterialTheme.typography.labelSmall,
        color = if (copied) colors.onPrimaryContainer else colors.onSurfaceVariant,
      )
      Text(
        text = address,
        style = MaterialTheme.typography.labelLarge,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        color = if (copied) colors.onPrimaryContainer else colors.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        painter = painterResource(if (copied) Res.drawable.ic_check else Res.drawable.ic_content_copy),
        contentDescription = if (copied) "Copied LAN address" else "Copy LAN address",
        tint = if (copied) colors.primary else colors.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = if (copied) "Copied" else "Copy",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = if (copied) colors.primary else colors.onSurfaceVariant,
      )
    }
  }
}

@Preview(name = "Encrypted Tunnel - Light", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun EncryptedTunnelLightPreview() {
  PreviewTheme(dark = false) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      EncryptedTunnelGraphic(Modifier.fillMaxWidth().height(180.dp))
    }
  }
}

@Preview(
  name = "Encrypted Tunnel & Vault Link - Dark",
  showBackground = true,
  widthDp = 360,
  heightDp = 380,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun EncryptedTunnelDarkPreview() {
  PreviewTheme(dark = true) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      EncryptedTunnelGraphic(Modifier.fillMaxWidth().height(170.dp))
      PcServerLanStage(
        lanAddress = "192.168.1.42:9877",
        copied = false,
        onCopyAddress = {},
        modifier = Modifier.fillMaxWidth().height(180.dp),
      )
    }
  }
}
