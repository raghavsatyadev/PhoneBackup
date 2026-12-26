@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberCountUpInt
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** What the transfer cards and the detail screen can ask for. */
class TransferActions(
  val onPause: (String) -> Unit,
  val onResume: (Transfer) -> Unit,
  val onCancel: (String) -> Unit,
  val onRetry: (Transfer) -> Unit,
)

/**
 * A backup with its progress and controls; [onOpen] (the Details button) shows the detail screen.
 * The card itself is not clickable, so a click just beside Pause or Resume never opens Details.
 */
@Composable
fun TransferCard(transfer: Transfer, actions: TransferActions, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
  val scheme = MaterialTheme.colorScheme
  val containerColor = if (transfer.isActive) scheme.secondaryContainer else scheme.surfaceContainerLow
  val secondaryInk =
    if (transfer.isActive) scheme.onSecondaryContainer.copy(alpha = 0.78f) else scheme.onSurfaceVariant

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = containerColor,
    contentColor = if (transfer.isActive) scheme.onSecondaryContainer else scheme.onSurface,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
  ) {
    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      TransferSummary(transfer, secondaryInk = secondaryInk, activeSurface = transfer.isActive)
      TransferControls(transfer, actions, onOpen, activeSurface = transfer.isActive)
    }
  }
}

@Preview(name = "Transfer Card Running - Light", showBackground = true, widthDp = 520)
@Composable
private fun TransferCardRunningLightPreview() {
  PreviewTheme(dark = false) {
    TransferCard(
      transfer = previewRunningTransfer(),
      actions = TransferActions({}, {}, {}, {}),
      onOpen = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "Transfer Card Running - Dark",
  showBackground = true,
  widthDp = 520,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun TransferCardRunningDarkPreview() {
  PreviewTheme(dark = true) {
    TransferCard(
      transfer = previewRunningTransfer(),
      actions = TransferActions({}, {}, {}, {}),
      onOpen = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

/** Folder, real progress ring, status, progress bar and live count-up metrics. */
@Composable
fun TransferSummary(
  transfer: Transfer,
  secondaryInk: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  activeSurface: Boolean = false,
) {
  val animatedHandled = rememberCountUpInt(transfer.handledFiles)
  val animatedSkipped = rememberCountUpInt(transfer.skippedFiles)
  val animatedFailed = rememberCountUpInt(transfer.failedFiles)

  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
    TransferProgressRing(
      progress = transfer.progress,
      status = transfer.status,
      activeSurface = activeSurface,
    )
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        transfer.localDir,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.StartEllipsis,
      )
      Text(
        listOf(transfer.deviceModel.ifBlank { transfer.activeSerial }, transfer.sources.joinToString { fileName(it) })
          .filter { it.isNotBlank() }
          .joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = secondaryInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    StatusBadge(transfer.status)
  }
  ProgressBar(transfer.progress, activeSurface = activeSurface)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Stat(stringResource(Res.string.backup_files_count, animatedHandled, transfer.totalFiles), secondaryInk)
    Stat(stringResource(Res.string.backup_bytes_count, formatBytes(transfer.doneBytes), formatBytes(transfer.totalBytes)), secondaryInk)
    if (transfer.status == Transfer.STATUS_RUNNING) {
      Stat(formatSpeed(transfer.speedBps), secondaryInk)
      if (transfer.etaSeconds > 0) Stat(stringResource(Res.string.backup_eta, formatDuration(transfer.etaSeconds)), secondaryInk)
    }
    if (transfer.skippedFiles > 0) Stat(stringResource(Res.string.backup_skipped_count, animatedSkipped), secondaryInk)
    if (transfer.failedFiles > 0) {
      Text(
        stringResource(Res.string.backup_failed_count, animatedFailed),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
  if (transfer.status == Transfer.STATUS_RUNNING && transfer.currentFile.isNotBlank()) {
    Text(
      stringResource(Res.string.backup_current_file, fileName(transfer.currentFile)),
      style = MaterialTheme.typography.bodySmall,
      color = secondaryInk,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
  if (transfer.error.isNotBlank()) {
    Text(transfer.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
  }
}

@Composable
private fun TransferProgressRing(
  progress: Float,
  status: String,
  activeSurface: Boolean,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val motionOn = animationsEnabled()
  val target = if (status == Transfer.STATUS_COMPLETED) 1f else progress.coerceIn(0f, 1f)
  val smoothProgress by
    animateFloatAsState(
      targetValue = target,
      animationSpec = AppMotion.effectsOrSnap(motionOn),
      label = "transferRingProgress",
    )
  val trackColor =
    if (activeSurface) scheme.onSecondaryContainer.copy(alpha = 0.16f) else scheme.surfaceContainerHighest
  val arcColor =
    when (status) {
      Transfer.STATUS_FAILED -> scheme.error
      Transfer.STATUS_COMPLETED -> scheme.primary
      else -> if (activeSurface) scheme.onSecondaryContainer else scheme.primary
    }
  val contentColor =
    when (status) {
      Transfer.STATUS_FAILED -> scheme.error
      Transfer.STATUS_COMPLETED -> scheme.primary
      else -> if (activeSurface) scheme.onSecondaryContainer else scheme.onSurface
    }

  Box(modifier = modifier.size(52.dp), contentAlignment = Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
      val strokePx = 4.dp.toPx()
      val pad = strokePx / 2f + 1.dp.toPx()
      val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
      val topLeft = Offset(pad, pad)
      drawArc(
        color = trackColor,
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
          color = arcColor,
          startAngle = -90f,
          sweepAngle = sweep,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }
    when {
      status == Transfer.STATUS_COMPLETED ->
        Icon(painterResource(Res.drawable.ic_check_circle), null, tint = contentColor, modifier = Modifier.size(22.dp))
      status == Transfer.STATUS_FAILED ->
        Icon(painterResource(Res.drawable.ic_error), null, tint = contentColor, modifier = Modifier.size(22.dp))
      smoothProgress > 0.005f ->
        Text(
          text = "${(smoothProgress * 100f).roundToInt()}%",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = contentColor,
        )
      else ->
        Icon(painterResource(Res.drawable.ic_smartphone), null, tint = contentColor.copy(alpha = 0.72f), modifier = Modifier.size(20.dp))
    }
  }
}

@Composable
private fun ProgressBar(progress: Float, activeSurface: Boolean) {
  val motionOn = animationsEnabled()
  val scheme = MaterialTheme.colorScheme
  val color = if (activeSurface) scheme.onSecondaryContainer else ProgressIndicatorDefaults.linearColor
  val trackColor =
    if (activeSurface) scheme.onSecondaryContainer.copy(alpha = 0.16f) else ProgressIndicatorDefaults.linearTrackColor
  val shown by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = AppMotion.effectsOrSnap(motionOn),
      label = "transferBarProgress",
    )
  // Wavy whatever the value (a bar that turns flat near the ends reads as a flicker).
  if (motionOn) {
    LinearWavyProgressIndicator(
      progress = { shown },
      modifier = Modifier.fillMaxWidth(),
      color = color,
      trackColor = trackColor,
      amplitude = { 1f },
    )
  } else {
    LinearProgressIndicator(
      progress = { shown },
      modifier = Modifier.fillMaxWidth(),
      color = color,
      trackColor = trackColor,
      strokeCap = StrokeCap.Round,
    )
  }
}

@Composable
private fun Stat(text: String, color: Color) {
  Text(text, style = MaterialTheme.typography.labelLarge, color = color)
}

@Composable
fun StatusBadge(status: String) {
  val (container, content) =
    when (status) {
      Transfer.STATUS_COMPLETED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
      Transfer.STATUS_FAILED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
      Transfer.STATUS_RUNNING, Transfer.STATUS_SCANNING ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
      else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }
  androidx.compose.material3.Surface(shape = MaterialTheme.shapes.small, color = container, contentColor = content) {
    Text(
      statusLabel(status),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun TransferControls(
  transfer: Transfer,
  actions: TransferActions,
  onOpen: (() -> Unit)?,
  activeSurface: Boolean = false,
) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (transfer.isActive) {
      ActionButton(Res.drawable.ic_pause, Res.string.backup_pause, tonal = true, activeSurface = activeSurface) {
        actions.onPause(transfer.id)
      }
    }
    if (transfer.canResume) {
      ActionButton(Res.drawable.ic_play, Res.string.backup_resume, tonal = true) { actions.onResume(transfer) }
    }
    if (transfer.failedFiles > 0 && !transfer.isActive) {
      ActionButton(Res.drawable.ic_refresh, Res.string.backup_retry_failed) { actions.onRetry(transfer) }
    }
    if (transfer.isActive || transfer.status == Transfer.STATUS_PAUSED) {
      ActionButton(Res.drawable.ic_close, Res.string.backup_cancel, activeSurface = activeSurface) {
        actions.onCancel(transfer.id)
      }
    }
    if (onOpen != null) {
      TextButton(onClick = onOpen, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.backup_details)) }
    }
  }
}

@Composable
private fun ActionButton(
  icon: DrawableResource,
  label: org.jetbrains.compose.resources.StringResource,
  tonal: Boolean = false,
  activeSurface: Boolean = false,
  onClick: () -> Unit,
) {
  val inner: @Composable () -> Unit = {
    Icon(painterResource(icon), null, Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    Text(stringResource(label))
  }
  if (tonal) {
    val scheme = MaterialTheme.colorScheme
    val colors =
      if (activeSurface) {
        ButtonDefaults.filledTonalButtonColors(
          containerColor = scheme.surfaceContainerLowest,
          contentColor = scheme.onSurface,
        )
      } else {
        ButtonDefaults.filledTonalButtonColors()
      }
    FilledTonalButton(onClick = onClick, shapes = ButtonDefaults.shapes(), colors = colors) { inner() }
  } else if (activeSurface) {
    // The default outline disappears on secondaryContainer.
    val ink = MaterialTheme.colorScheme.onSecondaryContainer
    OutlinedButton(
      onClick = onClick,
      shapes = ButtonDefaults.shapes(),
      colors = ButtonDefaults.outlinedButtonColors(contentColor = ink),
      border = BorderStroke(1.dp, ink.copy(alpha = 0.5f)),
    ) {
      inner()
    }
  } else {
    OutlinedButton(onClick = onClick, shapes = ButtonDefaults.shapes()) { inner() }
  }
}
