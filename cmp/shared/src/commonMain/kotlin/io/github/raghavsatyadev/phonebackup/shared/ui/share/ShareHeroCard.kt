@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.model.needsUpload
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_cancel_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.action_clear_finished
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_add_photo_alternate
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_close
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_cloud_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_computer
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewShareQueueState
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import org.jetbrains.compose.resources.painterResource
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
  val activePcLabel = state.pcs.firstOrNull { it.localId == state.activePc }?.label ?: "Your PC"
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
      // Connection status pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (state.serverConfigured) colors.primaryContainer else colors.tertiaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painterResource(if (state.serverConfigured) Res.drawable.ic_computer else Res.drawable.ic_wifi),
              contentDescription = null,
              tint = if (state.serverConfigured) colors.onPrimaryContainer else colors.onTertiaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (state.serverConfigured) "Connected · $activePcLabel" else "PC not paired",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Medium,
              color = if (state.serverConfigured) colors.onPrimaryContainer else colors.onTertiaryContainer,
            )
          }
        }
        if (state.photos.isNotEmpty() && !state.isUploading) {
          TextButton(onClick = onPickPhotos, shapes = ButtonDefaults.shapes()) {
            Icon(painterResource(Res.drawable.ic_add_photo_alternate), null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add")
          }
        }
      }

      // Hero headline + status copy
      val headline =
        when {
          !state.serverConfigured -> "Connect your PC vault"
          state.copying != null -> "Preparing ${state.copying.done} of ${state.copying.total} photos"
          state.isUploading -> "Backing up to $activePcLabel"
          allDone -> "All $finishedCount photos backed up"
          hasFailed -> "$waitingCount photos need retry"
          waitingCount > 0 -> "$waitingCount photos ready to back up"
          else -> "Ready to back up"
        }
      val supporting =
        when {
          !state.serverConfigured -> "Pair over home Wi-Fi once to back up photos straight to your PC folder."
          state.copying != null -> "Copying selected photos into the upload queue."
          state.isUploading -> "${finishedCount} of ${state.photos.size} finished over local Wi-Fi."
          allDone -> "Safely stored on $activePcLabel. Duplicates are skipped automatically."
          waitingCount > 0 -> "Destination: $activePcLabel · Local Wi-Fi transfer."
          else -> "Pick photos or share from your gallery to send straight to $activePcLabel."
        }
      // Orbital sync transfer ring + hero headline
      val transferActive = state.copying != null || state.isUploading
      val transferFraction =
        when {
          state.copying != null -> state.copying.fraction
          state.isUploading -> {
            val done = state.photos.count { it.isFinished || it.status == UploadStatus.Failed }
            (done + state.currentProgress) / state.photos.size.coerceAtLeast(1)
          }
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
          connected = state.serverConfigured,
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

      // Live progress bar while copying or uploading
      if (state.copying != null) {
        if (state.copying.total == 0) {
          LinearWavyProgressIndicator(Modifier.fillMaxWidth())
        } else {
          LinearWavyProgressIndicator(progress = { state.copying.fraction }, modifier = Modifier.fillMaxWidth())
        }
      } else if (state.isUploading) {
        val done = state.photos.count { it.isFinished || it.status == UploadStatus.Failed }
        val target = (done + state.currentProgress) / state.photos.size.coerceAtLeast(1)
        val progress by animateFloatAsState(target, MaterialTheme.motionScheme.slowEffectsSpec(), label = "heroUpload")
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
            Text("Connect to PC", style = ButtonDefaults.textStyleFor(ctaHeight))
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
              Text("Back Up More Photos", style = ButtonDefaults.textStyleFor(ctaHeight))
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
              text = if (hasFailed) "Retry Backup ($waitingCount)" else "Back Up Now ($waitingCount)",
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
            Text("Back Up Now", style = ButtonDefaults.textStyleFor(ctaHeight))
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
