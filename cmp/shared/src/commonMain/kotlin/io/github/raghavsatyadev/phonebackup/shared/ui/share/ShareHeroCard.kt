@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.model.needsUpload
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewShareQueueState
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Focused Phone Home hero card: connection status pill, live backup status/progress,
 * and ONE prominent "Back Up Now" primary action.
 */
@Composable
fun ShareHeroCard(
  state: ShareUiState,
  onEvent: (ShareEvent) -> Unit,
  onPickPhotos: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val activePcLabel =
    state.pcs.firstOrNull { it.localId == state.activePc }?.label ?: stringResource(Res.string.share_default_pc)
  val waitingCount = state.photos.count { it.needsUpload }
  val finishedCount = state.photos.count { it.isFinished }
  val allDone = state.photos.isNotEmpty() && state.photos.all { it.isFinished }
  val hasFailed = state.photos.any { it.status == UploadStatus.Failed }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    color = colors.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Connection status pill (U1: Connected only after ping; U2: weight + ellipsis so Add stays visible)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val pillBg =
          when {
            state.serverConfigured && state.serverReachable -> colors.primaryContainer
            state.serverConfigured -> colors.secondaryContainer
            else -> colors.tertiaryContainer
          }
        val pillFg =
          when {
            state.serverConfigured && state.serverReachable -> colors.onPrimaryContainer
            state.serverConfigured -> colors.onSecondaryContainer
            else -> colors.onTertiaryContainer
          }
        val pillText =
          when {
            state.serverConfigured && state.serverReachable ->
              stringResource(Res.string.share_status_connected, activePcLabel)
            state.serverConfigured -> stringResource(Res.string.share_status_paired, activePcLabel)
            else -> stringResource(Res.string.share_status_not_paired)
          }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = pillBg,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                painterResource(if (state.serverConfigured) Res.drawable.ic_computer else Res.drawable.ic_wifi),
                contentDescription = null,
                tint = pillFg,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = pillText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = pillFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        if (state.photos.isNotEmpty() && !state.isUploading) {
          TextButton(onClick = onPickPhotos, shapes = ButtonDefaults.shapes()) {
            Icon(painterResource(Res.drawable.ic_add_photo_alternate), null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.share_action_add))
          }
        }
      }

      // Hero headline + status copy
      val headline =
        when {
          !state.serverConfigured -> stringResource(Res.string.share_hero_connect_title)
          state.copying != null -> stringResource(Res.string.share_hero_preparing, state.copying.done, state.copying.total)
          state.isUploading -> stringResource(Res.string.share_hero_backing_up, activePcLabel)
          allDone -> pluralStringResource(Res.plurals.share_hero_all_done, finishedCount, finishedCount)
          hasFailed -> pluralStringResource(Res.plurals.share_hero_need_retry, waitingCount, waitingCount)
          waitingCount > 0 -> pluralStringResource(Res.plurals.share_hero_ready, waitingCount, waitingCount)
          else -> stringResource(Res.string.share_hero_ready_empty)
        }
      val supporting =
        when {
          !state.serverConfigured -> stringResource(Res.string.share_supporting_not_paired)
          state.copying != null -> stringResource(Res.string.share_supporting_copying)
          state.isUploading -> stringResource(Res.string.share_supporting_uploading, finishedCount, state.photos.size)
          allDone -> stringResource(Res.string.share_supporting_done, activePcLabel)
          waitingCount > 0 -> stringResource(Res.string.share_supporting_waiting, activePcLabel)
          else -> stringResource(Res.string.share_supporting_empty, activePcLabel)
        }
      // Orbital sync transfer ring + hero headline
      val transferActive = state.copying != null || state.isUploading
      val transferFraction =
        when {
          state.copying != null -> state.copying.fraction
          state.isUploading -> state.uploadFraction
          allDone -> 1f
          else -> 0f
        }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        OrbitalSyncRing(
          active = transferActive,
          allDone = allDone,
          connected = state.serverConfigured && state.serverReachable,
          progress = transferFraction,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = headline,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
          )
          Text(
            text = supporting,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
          )
        }
      }

      // Live progress bar while copying or uploading (U6: use uploadFraction so retry starts at 0)
      if (state.copying != null) {
        if (state.copying.total == 0) {
          LinearWavyProgressIndicator(Modifier.fillMaxWidth())
        } else {
          LinearWavyProgressIndicator(progress = { state.copying.fraction }, modifier = Modifier.fillMaxWidth())
        }
      } else if (state.isUploading) {
        val progress by
          animateFloatAsState(state.uploadFraction, MaterialTheme.motionScheme.slowEffectsSpec(), label = "heroUpload")
        if (animationsEnabled()) {
          LinearWavyProgressIndicator(progress = { progress }, amplitude = { 1f }, modifier = Modifier.fillMaxWidth())
        } else {
          LinearProgressIndicator(progress = { progress }, strokeCap = StrokeCap.Round, modifier = Modifier.fillMaxWidth())
        }
      }

      // ONE prominent primary action
      val ctaHeight = ButtonDefaults.MediumContainerHeight
      when {
        !state.serverConfigured -> {
          Button(
            onClick = onOpenSettings,
            shapes = ButtonDefaults.shapesFor(ctaHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ctaHeight),
            modifier = Modifier.fillMaxWidth().heightIn(min = ctaHeight),
          ) {
            Icon(painterResource(Res.drawable.ic_wifi), null, Modifier.size(ButtonDefaults.iconSizeFor(ctaHeight)))
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(ctaHeight)))
            Text(stringResource(Res.string.share_cta_connect_pc), style = ButtonDefaults.textStyleFor(ctaHeight))
          }
        }
        state.isUploading -> {
          FilledTonalButton(
            onClick = { onEvent(ShareEvent.CancelUpload) },
            shapes = ButtonDefaults.shapesFor(ctaHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ctaHeight),
            modifier = Modifier.fillMaxWidth().heightIn(min = ctaHeight),
          ) {
            Icon(painterResource(Res.drawable.ic_close), null, Modifier.size(ButtonDefaults.iconSizeFor(ctaHeight)))
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(ctaHeight)))
            Text(stringResource(Res.string.action_cancel_upload), style = ButtonDefaults.textStyleFor(ctaHeight))
          }
        }
        allDone -> {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onPickPhotos,
              shapes = ButtonDefaults.shapesFor(ctaHeight),
              contentPadding = ButtonDefaults.contentPaddingFor(ctaHeight),
              modifier = Modifier.fillMaxWidth().heightIn(min = ctaHeight),
            ) {
              Icon(painterResource(Res.drawable.ic_cloud_upload), null, Modifier.size(ButtonDefaults.iconSizeFor(ctaHeight)))
              Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(ctaHeight)))
              Text(stringResource(Res.string.share_cta_more_photos), style = ButtonDefaults.textStyleFor(ctaHeight))
            }
            TextButton(
              onClick = { onEvent(ShareEvent.ClearFinished) },
              shapes = ButtonDefaults.shapes(),
              modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
              Icon(painterResource(Res.drawable.ic_check_circle), null, Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(Res.string.action_clear_finished))
            }
          }
        }
        state.canUpload -> {
          Button(
            onClick = { onEvent(ShareEvent.Upload) },
            shapes = ButtonDefaults.shapesFor(ctaHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ctaHeight),
            modifier = Modifier.fillMaxWidth().heightIn(min = ctaHeight),
          ) {
            Icon(painterResource(Res.drawable.ic_cloud_upload), null, Modifier.size(ButtonDefaults.iconSizeFor(ctaHeight)))
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(ctaHeight)))
            Text(
              text =
                if (hasFailed) stringResource(Res.string.share_cta_retry_count, waitingCount)
                else stringResource(Res.string.share_cta_backup_count, waitingCount),
              style = ButtonDefaults.textStyleFor(ctaHeight),
            )
          }
        }
        else -> {
          Button(
            onClick = onPickPhotos,
            shapes = ButtonDefaults.shapesFor(ctaHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ctaHeight),
            modifier = Modifier.fillMaxWidth().heightIn(min = ctaHeight),
          ) {
            Icon(painterResource(Res.drawable.ic_cloud_upload), null, Modifier.size(ButtonDefaults.iconSizeFor(ctaHeight)))
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(ctaHeight)))
            Text(stringResource(Res.string.share_cta_backup_now), style = ButtonDefaults.textStyleFor(ctaHeight))
          }
        }
      }
    }
  }
}

@Preview(name = "Hero Ready - Light", showBackground = true, widthDp = 412)
@Composable
private fun ShareHeroReadyLightPreview() {
  PreviewTheme(dark = false) {
    ShareHeroCard(
      state = ShareUiState(serverConfigured = true, activePc = "pc-1"),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "Hero Uploading - Dark",
  showBackground = true,
  widthDp = 412,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ShareHeroUploadingDarkPreview() {
  PreviewTheme(dark = true) {
    ShareHeroCard(
      state = previewShareQueueState(isUploading = true),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}
