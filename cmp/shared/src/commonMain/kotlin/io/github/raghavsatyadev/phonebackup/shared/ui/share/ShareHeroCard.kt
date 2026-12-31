package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyCometPill
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.rememberContinuousEnergyTime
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
 * Focused Borealis Phone Home hero card: luminous glass panel + anchored aurora, connection status
 * badge, destination album pill with live count-up, orbital sync progress ring, and primary CTA.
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
    state.pcs.firstOrNull { it.localId == state.activePc }?.label
      ?: stringResource(Res.string.share_default_pc)
  val waitingCount = state.photos.count { it.needsUpload }
  val allDone = state.photos.isNotEmpty() && state.photos.all { it.isFinished }
  val hasFailed = state.photos.any { it.status == UploadStatus.Failed }
  val animatedFinished = rememberCountUpInt(landedFinishedCount)
  val transferActive = state.copying != null || state.isUploading
  val heroHue =
    when {
      allDone -> EnergyHue.Emerald
      hasFailed -> EnergyHue.Coral
      !state.serverConfigured -> EnergyHue.Gold
      else -> EnergyHue.Aqua
    }
  val auroraTime =
    if (transferActive && motionOn) rememberContinuousEnergyTime()
    else remember { mutableFloatStateOf(0f) }

  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    hue = heroHue,
    glow = { if (transferActive || allDone) 0.72f else 0.42f },
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .aurora(
            hue = { heroHue },
            shape = AuroraShape.ARC,
            time = auroraTime,
            gain = { if (transferActive) 0.44f else 0.28f },
          )
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val statusHue =
          when {
            state.serverConfigured && state.serverReachable -> EnergyHue.Emerald
            state.serverConfigured -> EnergyHue.Aqua
            else -> EnergyHue.Gold
          }
        val pillText =
          when {
            state.serverConfigured && state.serverReachable ->
              stringResource(Res.string.share_status_connected, activePcLabel)
            state.serverConfigured -> stringResource(Res.string.share_status_paired, activePcLabel)
            else -> stringResource(Res.string.share_status_not_paired)
          }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          EnergyBadge(hue = statusHue) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                painterResource(
                  if (state.serverConfigured) Res.drawable.ic_computer else Res.drawable.ic_wifi
                ),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = pillText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        if (state.photos.isNotEmpty() && !state.isUploading) {
          EnergyGhostButton(onClick = onPickPhotos, hue = EnergyHue.Aqua) {
            Icon(painterResource(Res.drawable.ic_add_photo_alternate), null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.share_action_add))
          }
        }
      }

      val headline =
        when {
          !state.serverConfigured -> stringResource(Res.string.share_hero_connect_title)
          state.copying != null ->
            stringResource(Res.string.share_hero_preparing, state.copying.done, state.copying.total)
          state.isUploading -> stringResource(Res.string.share_hero_backing_up, activePcLabel)
          allDone ->
            pluralStringResource(
              Res.plurals.share_hero_all_done,
              state.photos.size,
              state.photos.size,
            )
          hasFailed ->
            pluralStringResource(Res.plurals.share_hero_need_retry, waitingCount, waitingCount)
          waitingCount > 0 ->
            pluralStringResource(Res.plurals.share_hero_ready, waitingCount, waitingCount)
          else -> stringResource(Res.string.share_hero_ready_empty)
        }
      val supporting =
        when {
          !state.serverConfigured -> stringResource(Res.string.share_supporting_not_paired)
          state.copying != null -> stringResource(Res.string.share_supporting_copying)
          state.isUploading ->
            stringResource(
              Res.string.share_supporting_uploading,
              animatedFinished,
              state.photos.size,
            )
          allDone -> stringResource(Res.string.share_supporting_done, activePcLabel)
          waitingCount > 0 -> stringResource(Res.string.share_supporting_waiting, activePcLabel)
          else -> stringResource(Res.string.share_supporting_empty, activePcLabel)
        }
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

      if (state.copying != null) {
        if (state.copying.total == 0) {
          EnergyCometPill(
            text =
              stringResource(
                Res.string.share_hero_preparing,
                state.copying.done,
                state.copying.total,
              ),
            active = motionOn,
            hue = EnergyHue.Aqua,
          )
        } else {
          val copyProgress by
            animateFloatAsState(
              targetValue = state.copying.fraction.coerceIn(0f, 1f),
              animationSpec = AppMotion.effectsOrSnap(motionOn),
              label = "heroCopy",
            )
          EnergyBar(
            progress = { copyProgress },
            hue = EnergyHue.Aqua,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      } else if (state.isUploading) {
        val progress by
          animateFloatAsState(
            targetValue = state.uploadFraction.coerceIn(0f, 1f),
            animationSpec = AppMotion.effectsOrSnap(motionOn),
            label = "heroUpload",
          )
        EnergyBar(progress = { progress }, hue = EnergyHue.Aqua, modifier = Modifier.fillMaxWidth())
      }

      when {
        !state.serverConfigured -> {
          EnergyButton(
            onClick = onOpenSettings,
            hue = EnergyHue.Aqua,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_wifi), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.share_cta_connect_pc), fontWeight = FontWeight.SemiBold)
          }
        }
        state.isUploading -> {
          EnergySecondaryButton(
            onClick = { onEvent(ShareEvent.CancelUpload) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_close), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.action_cancel_upload), fontWeight = FontWeight.SemiBold)
          }
        }
        allDone -> {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EnergyButton(
              onClick = onPickPhotos,
              hue = EnergyHue.Emerald,
              modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
              Icon(painterResource(Res.drawable.ic_cloud_upload), null, Modifier.size(20.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                stringResource(Res.string.share_cta_more_photos),
                fontWeight = FontWeight.SemiBold,
              )
            }
            EnergyGhostButton(
              onClick = { onEvent(ShareEvent.ClearFinished) },
              hue = EnergyHue.Emerald,
              modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
              Icon(painterResource(Res.drawable.ic_check_circle), null, Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(Res.string.action_clear_finished))
            }
          }
        }
        state.canUpload -> {
          EnergyButton(
            onClick = { onEvent(ShareEvent.Upload) },
            hue = if (hasFailed) EnergyHue.Coral else EnergyHue.Aqua,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_cloud_upload), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text =
                if (hasFailed) stringResource(Res.string.share_cta_retry_count, waitingCount)
                else stringResource(Res.string.share_cta_backup_count, waitingCount),
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        else -> {
          EnergyButton(
            onClick = onPickPhotos,
            hue = EnergyHue.Aqua,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_cloud_upload), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.share_cta_backup_now), fontWeight = FontWeight.SemiBold)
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
  val pillHue = if (allDone) EnergyHue.Emerald else EnergyHue.Aqua
  val cd = stringResource(Res.string.share_album_target_cd, album, uploadedCount, totalCount)

  GlassPanel(
    shape = RoundedCornerShape(999.dp),
    hue = pillHue,
    glow = { if (allDone) 0.55f else 0.25f },
    modifier = Modifier.flyTarget(key = ALBUM_FLY_TARGET_KEY).semantics { contentDescription = cd },
  ) {
    Row(
      modifier =
        Modifier.clickable(enabled = enabled, onClick = onClick)
          .heightIn(min = 42.dp)
          .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
          .clearAndSetSemantics {},
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        painterResource(Res.drawable.ic_folder),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = album,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      EnergyBadge(hue = pillHue) {
        Text(
          text = "$uploadedCount / $totalCount",
          style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
          fontWeight = FontWeight.SemiBold,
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
