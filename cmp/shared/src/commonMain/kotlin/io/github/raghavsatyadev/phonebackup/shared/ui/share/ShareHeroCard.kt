@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.flyTarget
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.model.needsUpload
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewShareQueueState
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberCountUpInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Focused Phone Home hero card: connection status pill, destination album target pill with live
 * count-up, orbital sync progress ring, and ONE prominent "Back Up Now" primary action.
 */
@Composable
fun ShareHeroCard(
  state: ShareUiState,
  onEvent: (ShareEvent) -> Unit,
  onPickPhotos: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  landedFinishedCount: Int = state.photos.count { it.isFinished },
  onOpenAlbum: (() -> Unit)? = null,
) {
  val colors = MaterialTheme.colorScheme
  val motionOn = animationsEnabled()
  val activePcLabel =
    state.pcs.firstOrNull { it.localId == state.activePc }?.label ?: stringResource(Res.string.share_default_pc)
  val waitingCount = state.photos.count { it.needsUpload }
  val allDone = state.photos.isNotEmpty() && state.photos.all { it.isFinished }
  val hasFailed = state.photos.any { it.status == UploadStatus.Failed }
  val animatedFinished = rememberCountUpInt(landedFinishedCount)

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
          allDone -> pluralStringResource(Res.plurals.share_hero_all_done, state.photos.size, state.photos.size)
          hasFailed -> pluralStringResource(Res.plurals.share_hero_need_retry, waitingCount, waitingCount)
          waitingCount > 0 -> pluralStringResource(Res.plurals.share_hero_ready, waitingCount, waitingCount)
          else -> stringResource(Res.string.share_hero_ready_empty)
        }
      val supporting =
        when {
          !state.serverConfigured -> stringResource(Res.string.share_supporting_not_paired)
          state.copying != null -> stringResource(Res.string.share_supporting_copying)
          state.isUploading -> stringResource(Res.string.share_supporting_uploading, animatedFinished, state.photos.size)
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

      // Destination album target pill: catches flying thumbnails as photos finish uploading.
      if (state.photos.isNotEmpty()) {
        DestinationAlbumPill(
          album = state.album.trim().ifBlank { stringResource(Res.string.album_placeholder) },
          uploadedCount = animatedFinished,
          totalCount = state.photos.size,
          allDone = allDone,
          enabled = !state.isUploading && onOpenAlbum != null,
          onClick = { onOpenAlbum?.invoke() },
        )
      }

      // Live progress bar while copying or uploading (U6: use uploadFraction so retry starts at 0)
      if (state.copying != null) {
        if (state.copying.total == 0) {
          if (motionOn) {
            LinearWavyProgressIndicator(Modifier.fillMaxWidth())
          } else {
            LinearProgressIndicator(strokeCap = StrokeCap.Round, modifier = Modifier.fillMaxWidth())
          }
        } else {
          val copyProgress by
            animateFloatAsState(
              targetValue = state.copying.fraction.coerceIn(0f, 1f),
              animationSpec = AppMotion.effectsOrSnap(motionOn),
              label = "heroCopy",
            )
          if (motionOn) {
            LinearWavyProgressIndicator(progress = { copyProgress }, modifier = Modifier.fillMaxWidth())
          } else {
            LinearProgressIndicator(
              progress = { copyProgress },
              strokeCap = StrokeCap.Round,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      } else if (state.isUploading) {
        val progress by
          animateFloatAsState(
            targetValue = state.uploadFraction.coerceIn(0f, 1f),
            animationSpec = AppMotion.effectsOrSnap(motionOn),
            label = "heroUpload",
          )
        if (motionOn) {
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

@Composable
private fun DestinationAlbumPill(
  album: String,
  uploadedCount: Int,
  totalCount: Int,
  allDone: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val motionOn = animationsEnabled()
  val containerColor by
    animateColorAsState(
      targetValue = if (allDone) colors.primaryContainer else colors.secondaryContainer,
      animationSpec = AppMotion.effectsOrSnap(motionOn),
      label = "albumPillBg",
    )
  val contentColor by
    animateColorAsState(
      targetValue = if (allDone) colors.onPrimaryContainer else colors.onSecondaryContainer,
      animationSpec = AppMotion.effectsOrSnap(motionOn),
      label = "albumPillFg",
    )
  val badgeBg = if (allDone) colors.primary else colors.surfaceContainerLowest
  val badgeFg = if (allDone) colors.onPrimary else colors.onSurface
  val cd = stringResource(Res.string.share_album_target_cd, album, uploadedCount, totalCount)

  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
    contentColor = contentColor,
    modifier =
      Modifier.flyTarget(key = ALBUM_FLY_TARGET_KEY)
        .semantics { contentDescription = cd },
  ) {
    Row(
      // The pill's own description already says all of this.
      modifier =
        Modifier.heightIn(min = 40.dp)
          .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
          .clearAndSetSemantics {},
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        painterResource(Res.drawable.ic_folder),
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = album,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = badgeBg,
        contentColor = badgeFg,
      ) {
        Text(
          text = "$uploadedCount / $totalCount",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = badgeFg,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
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
