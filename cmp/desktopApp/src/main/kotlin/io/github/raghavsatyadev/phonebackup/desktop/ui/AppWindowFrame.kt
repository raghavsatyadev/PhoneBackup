package io.github.raghavsatyadev.phonebackup.desktop.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import com.sun.jna.Platform
import io.github.raghavsatyadev.phonebackup.desktop.system.WindowMotion
import io.github.raghavsatyadev.phonebackup.desktop.system.WindowsCaption
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

private val TitleBarHeight = 40.dp
private val ButtonWidth = 46.dp
private const val BUTTON_COUNT = 3
private val CloseRed = Color(0xFFC42B1C)

/**
 * Themed in-app window chrome around [content]: draws PhoneBackup's own title bar on Windows
 * (preserving native resize, Aero Snap, shadow and corners) and on macOS; falls back to the system
 * title bar elsewhere.
 */
@Composable
fun FrameWindowScope.AppWindowFrame(
  title: String,
  icon: Painter?,
  dark: Boolean,
  motion: WindowMotion = remember(window) { WindowMotion(window) },
  content: @Composable () -> Unit,
) {
  var caption by remember { mutableStateOf<WindowsCaption?>(null) }
  DisposableEffect(window) {
    caption = WindowsCaption.install(window)
    val listener =
      object : WindowAdapter() {
        override fun windowOpened(e: WindowEvent) {
          if (caption == null) caption = WindowsCaption.install(window)
        }
      }
    window.addWindowListener(listener)
    onDispose { window.removeWindowListener(listener) }
  }
  if (Platform.isMac()) {
    MacFrame(title, icon, dark, content)
    return
  }
  val hook = caption
  if (hook == null) {
    content()
    return
  }
  val density = LocalDensity.current
  SideEffect {
    with(density) {
      hook.captionHeightPx = TitleBarHeight.roundToPx()
      hook.buttonsWidthPx = (ButtonWidth * BUTTON_COUNT).roundToPx()
    }
  }
  Column(Modifier.fillMaxSize()) {
    AppTheme(dark = dark) { TitleBar(title, icon, motion) }
    Box(Modifier.fillMaxWidth().weight(1f)) { content() }
  }
}

@Composable
private fun FrameWindowScope.TitleBar(title: String, icon: Painter?, motion: WindowMotion) {
  var maximized by remember { mutableStateOf(window.placement == WindowPlacement.Maximized) }
  DisposableEffect(window) {
    val listener =
      object : WindowAdapter() {
        override fun windowStateChanged(e: WindowEvent) {
          maximized = window.placement == WindowPlacement.Maximized
        }
      }
    window.addWindowStateListener(listener)
    onDispose { window.removeWindowStateListener(listener) }
  }
  TitleBarContent(
    title = title,
    icon = icon,
    maximized = maximized,
    onMinimize = motion::minimize,
    onToggleMaximize = motion::toggleMaximize,
    onClose = { window.dispatchEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSING)) },
  )
}

@Composable
internal fun TitleBarContent(
  title: String,
  icon: Painter?,
  maximized: Boolean,
  onMinimize: () -> Unit,
  onToggleMaximize: () -> Unit,
  onClose: () -> Unit,
) {
  Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(
      Modifier.fillMaxWidth().height(TitleBarHeight),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (icon != null) {
        Image(icon, contentDescription = null, modifier = Modifier.padding(start = 12.dp).size(20.dp))
      }
      Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = if (icon != null) 10.dp else 14.dp).weight(1f),
      )
      CaptionButton("Minimize", onClick = onMinimize) { color ->
        drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
      }
      CaptionButton(if (maximized) "Restore" else "Maximize", onClick = onToggleMaximize) { color ->
        val stroke = Stroke(1.dp.toPx())
        if (maximized) {
          val offset = size.width * 0.2f
          val box = Size(size.width - offset, size.height - offset)
          drawRect(color, Offset(0f, offset), box, style = stroke)
          drawLine(color, Offset(offset, offset), Offset(offset, 0f), stroke.width)
          drawLine(color, Offset(offset, 0f), Offset(size.width, 0f), stroke.width)
          drawLine(color, Offset(size.width, 0f), Offset(size.width, box.height), stroke.width)
          drawLine(color, Offset(size.width, box.height), Offset(box.width, box.height), stroke.width)
        } else {
          drawRect(color, style = stroke)
        }
      }
      CaptionButton("Close", hoverColor = CloseRed, hoverContent = Color.White, onClick = onClose) { color ->
        val width = 1.dp.toPx()
        drawLine(color, Offset.Zero, Offset(size.width, size.height), width)
        drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), width)
      }
    }
  }
}

@Composable
private fun CaptionButton(
  label: String,
  onClick: () -> Unit,
  hoverColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
  hoverContent: Color = MaterialTheme.colorScheme.onSurface,
  glyph: DrawScope.(Color) -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  val hovered by interaction.collectIsHoveredAsState()
  val pressed by interaction.collectIsPressedAsState()
  val background =
    when {
      pressed -> hoverColor.copy(alpha = (hoverColor.alpha * 0.8f).coerceAtLeast(0.12f))
      hovered -> hoverColor
      else -> Color.Transparent
    }
  val tint = if (hovered || pressed) hoverContent else MaterialTheme.colorScheme.onSurface
  Box(
    Modifier.width(ButtonWidth)
      .fillMaxHeight()
      .background(background)
      .hoverable(interaction)
      .clickable(
        interactionSource = interaction,
        indication = null,
        onClickLabel = label,
        role = Role.Button,
        onClick = onClick,
      )
      .semantics { contentDescription = label },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(Modifier.size(10.dp)) { glyph(tint) }
  }
}

private val MacTitleBarHeight = 28.dp
private val MacButtonsWidth = 78.dp

@Composable
private fun FrameWindowScope.MacFrame(
  title: String,
  icon: Painter?,
  dark: Boolean,
  content: @Composable () -> Unit,
) {
  DisposableEffect(window) {
    window.rootPane.apply {
      putClientProperty("apple.awt.fullWindowContent", true)
      putClientProperty("apple.awt.transparentTitleBar", true)
      putClientProperty("apple.awt.windowTitleVisible", false)
    }
    onDispose {}
  }
  Column(Modifier.fillMaxSize()) {
    AppTheme(dark = dark) {
      WindowDraggableArea {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
          Row(
            Modifier.fillMaxWidth()
              .height(MacTitleBarHeight)
              .padding(start = MacButtonsWidth, end = MacButtonsWidth),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
              title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = if (icon != null) 8.dp else 0.dp),
            )
          }
        }
      }
    }
    Box(Modifier.fillMaxWidth().weight(1f)) { content() }
  }
}
