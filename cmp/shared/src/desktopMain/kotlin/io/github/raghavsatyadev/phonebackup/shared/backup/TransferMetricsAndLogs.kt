@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.backup.data.FileItem
import io.github.raghavsatyadev.phonebackup.shared.backup.data.LogEntry
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppMonoFontFamily
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.BackupSemanticTone
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.LocalBackupSemanticColors
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberCountUpInt
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

internal val TRANSFER_SINGLE_COLUMN_MAX = 720.dp
private const val MAX_POINTS = 120

@Composable
internal fun TransferMetricsBento(
  transfer: Transfer,
  speeds: ImmutableList<Float>,
  wide: Boolean,
  modifier: Modifier = Modifier,
) {
  val tones = LocalBackupSemanticColors.current
  val scheme = MaterialTheme.colorScheme
  val peakSpeed = speeds.maxOrNull()?.toDouble() ?: 0.0
  val liveSpeed =
    if (transfer.status == Transfer.STATUS_RUNNING) formatSpeed(transfer.speedBps) else formatSpeed(peakSpeed)
  val speedSubtitle =
    if (transfer.status == Transfer.STATUS_RUNNING && transfer.etaSeconds > 0) {
      stringResource(Res.string.backup_eta, formatDuration(transfer.etaSeconds))
    } else {
      stringResource(Res.string.backup_speed_peak, formatSpeed(peakSpeed))
    }

  val animatedHandled = rememberCountUpInt(transfer.handledFiles)
  val animatedPct = rememberCountUpInt((transfer.progress * 100f).toInt().coerceIn(0, 100))
  val animatedSkipped = rememberCountUpInt(transfer.skippedFiles)
  val animatedFailed = rememberCountUpInt(transfer.failedFiles)

  val filesLabel = stringResource(Res.string.backup_metric_files)
  val filesSub = stringResource(Res.string.backup_metric_of_total, transfer.totalFiles, animatedPct)
  val bytesLabel = stringResource(Res.string.backup_metric_copied)
  val bytesVal = formatBytes(transfer.doneBytes)
  val bytesSub = stringResource(Res.string.backup_metric_of_bytes, formatBytes(transfer.totalBytes))

  val healthTone =
    if (transfer.failedFiles > 0) {
      BackupSemanticTone(scheme.errorContainer, scheme.onErrorContainer, scheme.error)
    } else {
      tones.plum
    }
  val healthVal = if (transfer.failedFiles > 0) "$animatedFailed" else "$animatedSkipped"
  val healthSub =
    when {
      transfer.failedFiles > 0 && transfer.skippedFiles > 0 ->
        stringResource(Res.string.backup_skipped_count, animatedSkipped)
      else -> statusLabel(transfer.status)
    }

  val speedLabel = stringResource(Res.string.backup_speed_title)
  val healthLabel =
    if (transfer.failedFiles > 0) stringResource(Res.string.backup_failed_title)
    else stringResource(Res.string.backup_log_skipped)

  if (wide) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      MetricTile(filesLabel, "$animatedHandled", filesSub, tones.teal, Modifier.weight(1f))
      MetricTile(bytesLabel, bytesVal, bytesSub, tones.emerald, Modifier.weight(1f))
      MetricTile(speedLabel, liveSpeed, speedSubtitle, tones.amber, Modifier.weight(1f))
      MetricTile(healthLabel, healthVal, healthSub, healthTone, Modifier.weight(1f))
    }
  } else {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricTile(filesLabel, "$animatedHandled", filesSub, tones.teal, Modifier.weight(1f))
        MetricTile(bytesLabel, bytesVal, bytesSub, tones.emerald, Modifier.weight(1f))
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricTile(speedLabel, liveSpeed, speedSubtitle, tones.amber, Modifier.weight(1f))
        MetricTile(healthLabel, healthVal, healthSub, healthTone, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  subtitle: String,
  tone: BackupSemanticTone,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    color = tone.container,
    contentColor = tone.onContainer,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
  ) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(label, style = MaterialTheme.typography.labelLarge, color = tone.secondaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = tone.onContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(subtitle, style = MaterialTheme.typography.labelMedium, color = tone.secondaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

/** The last two minutes of speed, as a smooth line with a gradient area fill scaled to peak. */
@Composable
internal fun SpeedChart(samples: ImmutableList<Float>) {
  val line = MaterialTheme.colorScheme.primary
  val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
  val peak = samples.maxOrNull() ?: 0f
  Text(
    stringResource(Res.string.backup_speed_peak, formatSpeed(peak.toDouble())),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
  Canvas(Modifier.fillMaxWidth().height(148.dp)) {
    val stroke = 1.dp.toPx()
    for (i in 0..3) {
      val y = size.height * i / 3f
      drawLine(grid, Offset(0f, y), Offset(size.width, y), stroke)
    }
    if (samples.size < 2 || peak <= 0f) return@Canvas
    val step = size.width / (MAX_POINTS - 1)
    val start = size.width - step * (samples.size - 1)
    val strokePath = Path()
    val fillPath = Path()
    var lastX = start
    samples.forEachIndexed { i, v ->
      val x = start + step * i
      val y = size.height - (v / peak) * size.height * 0.9f
      if (i == 0) {
        strokePath.moveTo(x, y)
        fillPath.moveTo(x, size.height)
        fillPath.lineTo(x, y)
      } else {
        strokePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
      lastX = x
    }
    fillPath.lineTo(lastX, size.height)
    fillPath.close()
    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(listOf(line.copy(alpha = 0.26f), Color.Transparent)),
    )
    drawPath(
      path = strokePath,
      color = line,
      style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}

@Composable
internal fun FailedRow(item: FileItem) {
  val interactionSource = remember { MutableInteractionSource() }
  val hovered by interactionSource.collectIsHoveredAsState()
  val bg by
    animateColorAsState(
      targetValue =
        if (hovered) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainerLow,
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "failedHover",
    )
  Column(
    Modifier.widthIn(max = TRANSFER_SINGLE_COLUMN_MAX)
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .background(bg, MaterialTheme.shapes.medium)
      .hoverable(interactionSource)
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      item.remotePath,
      style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AppMonoFontFamily),
      maxLines = 1,
      overflow = TextOverflow.StartEllipsis,
    )
    Text(
      listOf(formatBytes(item.size), item.error).filter { it.isNotBlank() }.joinToString(" · "),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.error,
    )
  }
}

@Composable
internal fun LogRow(entry: LogEntry) {
  val interactionSource = remember { MutableInteractionSource() }
  val hovered by interactionSource.collectIsHoveredAsState()
  val bg by
    animateColorAsState(
      targetValue = if (hovered) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f) else Color.Transparent,
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "logHover",
    )
  val color =
    when (entry.status) {
      "failed" -> MaterialTheme.colorScheme.error
      "skipped" -> MaterialTheme.colorScheme.onSurfaceVariant
      else -> MaterialTheme.colorScheme.onSurface
    }
  Row(
    Modifier.widthIn(max = TRANSFER_SINGLE_COLUMN_MAX)
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.small)
      .background(bg, MaterialTheme.shapes.small)
      .hoverable(interactionSource)
      .padding(horizontal = 10.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      entry.time.substringAfter('T').take(8),
      style = MaterialTheme.typography.bodySmall.copy(fontFamily = AppMonoFontFamily),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(statusLabelForLog(entry.status), style = MaterialTheme.typography.labelMedium, color = color)
    Text(
      fileName(entry.remotePath) + if (entry.error.isNotBlank()) " — ${entry.error}" else "",
      style = MaterialTheme.typography.bodySmall,
      color = color,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (entry.size > 0) {
      Spacer(Modifier.width(4.dp))
      Text(formatBytes(entry.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun statusLabelForLog(status: String): String =
  when (status) {
    "failed" -> stringResource(Res.string.backup_log_failed)
    "skipped" -> stringResource(Res.string.backup_log_skipped)
    else -> stringResource(Res.string.backup_log_done)
  }
