package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergyVolumetricOrb
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_cancel_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.action_clear_finished
import io.github.raghavsatyadev.phonebackup.shared.resources.action_retry_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.action_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_close
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_cloud_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_refresh
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ShareUiState.allDone
  get() = photos.isNotEmpty() && photos.all { it.isFinished }

/** Copy and upload progress, pinned below the list only while something is running. */
@Composable
fun UploadProgressBar(state: ShareUiState) {
  if (state.copying == null && !state.isUploading) return
  GlassPanel(
    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    hue = EnergyHue.Aqua,
    glow = { 0.45f },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      state.copying?.let { CopyingProgress(it) }
      if (state.isUploading) {
        val motionOn = animationsEnabled()
        val progress by
          animateFloatAsState(
            targetValue = state.uploadFraction.coerceIn(0f, 1f),
            animationSpec = AppMotion.effectsOrSnap(motionOn),
            label = "bottomUpload",
          )
        EnergyBar(progress = { progress }, hue = EnergyHue.Aqua, modifier = Modifier.fillMaxWidth())
      }
    }
  }
}

/**
 * The screen's main action as a floating Borealis control; shrinks to a volumetric orb while
 * scrolling.
 */
@Composable
fun UploadFab(state: ShareUiState, onEvent: (ShareEvent) -> Unit, expanded: Boolean) {
  val retry = state.photos.any { it.status == UploadStatus.Failed }
  val (icon, label, event) =
    when {
      state.allDone ->
        Triple(
          Res.drawable.ic_check_circle,
          Res.string.action_clear_finished,
          ShareEvent.ClearFinished,
        )
      state.isUploading ->
        Triple(Res.drawable.ic_close, Res.string.action_cancel_upload, ShareEvent.CancelUpload)
      !state.canUpload -> return
      retry -> Triple(Res.drawable.ic_refresh, Res.string.action_retry_failed, ShareEvent.Upload)
      else -> Triple(Res.drawable.ic_cloud_upload, Res.string.action_upload, ShareEvent.Upload)
    }
  val hue =
    when {
      state.allDone -> EnergyHue.Emerald
      retry -> EnergyHue.Coral
      else -> EnergyHue.Aqua
    }
  val quiet = state.allDone || state.isUploading
  val labelText = stringResource(label)
  if (!expanded) {
    EnergyVolumetricOrb(
      onClick = { onEvent(event) },
      active = !quiet,
      hue = hue,
      size = 56.dp,
      modifier = Modifier.semantics { contentDescription = labelText },
    ) {
      Icon(painterResource(icon), null)
    }
  } else if (quiet) {
    EnergySecondaryButton(onClick = { onEvent(event) }) {
      Icon(painterResource(icon), null)
      Spacer(Modifier.width(8.dp))
      Text(labelText)
    }
  } else {
    EnergyButton(onClick = { onEvent(event) }, hue = hue) {
      Icon(painterResource(icon), null)
      Spacer(Modifier.width(8.dp))
      Text(labelText)
    }
  }
}

/** Whether the PC picker belongs in the top bar (hidden once every photo is sent). */
internal val ShareUiState.showPcPicker
  get() = photos.isNotEmpty() && !allDone
