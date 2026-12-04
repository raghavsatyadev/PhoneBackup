@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.desktop.system

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import kotlin.math.roundToInt

private val FlyoutWidth = 220.dp
private val FlyoutShadowMargin = 8.dp
private val FlyoutOuterShape = RoundedCornerShape(8.dp)
private val FlyoutItemShape = RoundedCornerShape(4.dp)

/**
 * Windows 11 Fluent-styled Compose [DialogWindow] context menu for the PhoneBackup notification-area
 * icon. Replaces the stark square Win32 `TrackPopupMenu` popup.
 */
@Composable
fun TrayFlyoutWindow(
  anchor: TrayFlyoutAnchor,
  onDismiss: () -> Unit,
  onOpenWindow: () -> Unit,
  onQuit: () -> Unit,
) {
  val winWidthDp = 236
  val winHeightDp = 102
  val logicalOrigin = remember(anchor) { resolveFlyoutLogicalOrigin(anchor.xPx, anchor.yPx, winWidthDp, winHeightDp) }
  val dialogState =
    rememberDialogState(
      position = WindowPosition(logicalOrigin.x.dp, logicalOrigin.y.dp),
      size = DpSize(winWidthDp.dp, winHeightDp.dp),
    )

  DialogWindow(
    onCloseRequest = onDismiss,
    state = dialogState,
    visible = true,
    title = "PhoneBackup Menu",
    undecorated = true,
    transparent = true,
    resizable = false,
    focusable = true,
    alwaysOnTop = true,
    onPreviewKeyEvent = { event ->
      if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
        onDismiss()
        true
      } else {
        false
      }
    },
  ) {
    DisposableEffect(window) {
      val listener =
        object : WindowFocusListener {
          override fun windowGainedFocus(e: WindowEvent?) = Unit
          override fun windowLostFocus(e: WindowEvent?) = onDismiss()
        }
      window.addWindowFocusListener(listener)
      onDispose { window.removeWindowFocusListener(listener) }
    }
    LaunchedEffect(anchor) {
      window.setLocation(logicalOrigin.x, logicalOrigin.y)
      window.toFront()
      window.requestFocus()
    }

    AppTheme {
      Box(Modifier.padding(FlyoutShadowMargin)) {
        TrayFlyoutContent(
          onOpenWindow = {
            onDismiss()
            onOpenWindow()
          },
          onQuit = {
            onDismiss()
            onQuit()
          },
        )
      }
    }
  }
}

/** Stateless Windows 11 Fluent / M3E tray menu surface. */
@Composable
fun TrayFlyoutContent(
  onOpenWindow: () -> Unit,
  onQuit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.width(FlyoutWidth),
    shape = FlyoutOuterShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    shadowElevation = 6.dp,
    tonalElevation = 0.dp,
  ) {
    Column(Modifier.padding(4.dp)) {
      FlyoutItem(label = "Open PhoneBackup", icon = OpenWindowVector, onClick = onOpenWindow)
      Box(
        Modifier.fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 2.dp)
          .height(1.dp)
          .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
      )
      FlyoutItem(label = "Quit PhoneBackup", icon = PowerQuitVector, onClick = onQuit)
    }
  }
}

@Preview(name = "PhoneBackup Tray Light", widthDp = 248, heightDp = 118)
@Composable
private fun TrayFlyoutLightPreview() {
  AppTheme(dark = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
        TrayFlyoutContent(onOpenWindow = {}, onQuit = {})
      }
    }
  }
}

@Preview(name = "PhoneBackup Tray Dark", widthDp = 248, heightDp = 118)
@Composable
private fun TrayFlyoutDarkPreview() {
  AppTheme(dark = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
        TrayFlyoutContent(onOpenWindow = {}, onQuit = {})
      }
    }
  }
}

@Composable
private fun FlyoutItem(label: String, icon: ImageVector, onClick: () -> Unit) {
  val interactionSource = remember { MutableInteractionSource() }
  val hovered by interactionSource.collectIsHoveredAsState()
  val bg by
    animateColorAsState(
      targetValue = if (hovered) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent,
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "trayItemHover",
    )
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .height(36.dp)
        .clip(FlyoutItemShape)
        .background(bg, FlyoutItemShape)
        .hoverable(interactionSource)
        .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

internal fun resolveFlyoutLogicalOrigin(
  xPx: Int,
  yPx: Int,
  winWidthDp: Int,
  winHeightDp: Int,
): Point {
  val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
  val gc =
    ge.screenDevices
      .map { it.defaultConfiguration }
      .firstOrNull { cfg ->
        val sx = cfg.defaultTransform.scaleX.takeIf { it > 0.0 } ?: 1.0
        val sy = cfg.defaultTransform.scaleY.takeIf { it > 0.0 } ?: 1.0
        val b = cfg.bounds
        xPx >= (b.x * sx).toInt() &&
          xPx < ((b.x + b.width) * sx).toInt() &&
          yPx >= (b.y * sy).toInt() &&
          yPx < ((b.y + b.height) * sy).toInt()
      } ?: ge.defaultScreenDevice.defaultConfiguration

  val scaleX = gc.defaultTransform.scaleX.takeIf { it > 0.0 } ?: 1.0
  val scaleY = gc.defaultTransform.scaleY.takeIf { it > 0.0 } ?: 1.0
  val logicalX = (xPx / scaleX).roundToInt()
  val logicalY = (yPx / scaleY).roundToInt()

  val maxBounds =
    if (gc == ge.defaultScreenDevice.defaultConfiguration) {
      ge.maximumWindowBounds
    } else {
      val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
      val b = gc.bounds
      Rectangle(
        b.x + insets.left,
        b.y + insets.top,
        b.width - insets.left - insets.right,
        b.height - insets.top - insets.bottom,
      )
    }

  val minX = maxBounds.x + 4
  val maxX = (maxBounds.x + maxBounds.width - winWidthDp - 4).coerceAtLeast(minX)
  val minY = maxBounds.y + 4
  val maxY = (maxBounds.y + maxBounds.height - winHeightDp - 4).coerceAtLeast(minY)

  val targetX = (logicalX - winWidthDp / 2).coerceIn(minX, maxX)
  val targetY = (logicalY - winHeightDp - 4).coerceIn(minY, maxY)
  return Point(targetX, targetY)
}

private val OpenWindowVector: ImageVector by lazy {
  ImageVector.Builder(
    name = "OpenWindow",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  )
    .apply {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(14f, 4f)
        lineTo(20f, 4f)
        lineTo(20f, 10f)
        moveTo(20f, 4f)
        lineTo(11f, 13f)
        moveTo(10f, 6f)
        lineTo(6f, 6f)
        quadTo(4f, 6f, 4f, 8f)
        lineTo(4f, 18f)
        quadTo(4f, 20f, 6f, 20f)
        lineTo(16f, 20f)
        quadTo(18f, 20f, 18f, 18f)
        lineTo(18f, 14f)
      }
    }
    .build()
}

private val PowerQuitVector: ImageVector by lazy {
  ImageVector.Builder(
    name = "PowerQuit",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  )
    .apply {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(12f, 3f)
        lineTo(12f, 11f)
        moveTo(17.66f, 6.34f)
        arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 6.34f, y1 = 6.34f)
      }
    }
    .build()
}
