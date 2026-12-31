@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyRadio
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.DelayedLoadingIndicator
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SetupCard(
  title: StringResource,
  action: (@Composable () -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  GlassPanel(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          stringResource(title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        action?.invoke()
      }
      content()
    }
  }
}

@Composable
internal fun DeviceCard(state: BackupUiState, onEvent: (BackupEvent) -> Unit) {
  SetupCard(
    Res.string.backup_phone_title,
    action = {
      IconTooltip(stringResource(Res.string.backup_reload)) {
        EnergyIconButton(onClick = { onEvent(BackupEvent.RefreshDevices) }, hue = EnergyHue.Aqua) {
          Icon(painterResource(Res.drawable.ic_refresh), stringResource(Res.string.backup_reload))
        }
      }
    },
  ) {
    when {
      !state.devicesLoaded -> DelayedLoadingIndicator(size = 36.dp)
      state.devices.isEmpty() -> Hint(stringResource(Res.string.backup_no_phone))
    }
    state.devices.forEach { device ->
      val interactionSource = remember { MutableInteractionSource() }
      val hovered by interactionSource.collectIsHoveredAsState()
      val selected = device.serial == state.selectedSerial
      GlassPanel(
        shape = MaterialTheme.shapes.medium,
        hue = if (selected) EnergyHue.Emerald else if (hovered) EnergyHue.Aqua else null,
        glow = { if (selected) 0.45f else if (hovered) 0.20f else 0f },
        modifier =
          Modifier.fillMaxWidth()
            .hoverable(interactionSource)
            .selectable(
              selected = selected,
              interactionSource = interactionSource,
              indication = null,
              role = Role.RadioButton,
              onClick = { onEvent(BackupEvent.SelectDevice(device.serial)) },
            ),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          EnergyRadio(
            selected = selected,
            onClick = { onEvent(BackupEvent.SelectDevice(device.serial)) },
            hue = EnergyHue.Emerald,
          )
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              device.label,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Medium,
            )
            Text(
              stringResource(
                if (device.isWifi) Res.string.backup_phone_wifi else Res.string.backup_phone_usb,
                device.serial,
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (device.isWifi) {
            EnergyGhostButton(
              onClick = { onEvent(BackupEvent.DisconnectWifi(device.serial)) },
              hue = EnergyHue.Coral,
            ) {
              Text(stringResource(Res.string.backup_disconnect))
            }
          }
        }
      }
    }
    EnergySecondaryButton(onClick = { onEvent(BackupEvent.OpenWifi) }) {
      Icon(painterResource(Res.drawable.ic_wifi), null, Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(stringResource(Res.string.backup_connect_wifi))
    }
  }
}

@Composable
internal fun SourcesCard(
  state: BackupUiState,
  onEvent: (BackupEvent) -> Unit,
  onBrowse: (String) -> Unit,
) {
  SetupCard(
    Res.string.backup_sources_title,
    action = {
      if (state.sources.isNotEmpty()) {
        EnergyGhostButton(onClick = { onEvent(BackupEvent.ClearSources) }, hue = EnergyHue.Coral) {
          Text(stringResource(Res.string.backup_clear))
        }
      }
    },
  ) {
    if (state.sources.isEmpty()) Hint(stringResource(Res.string.backup_sources_empty))
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      state.sources.forEach { path ->
        EnergyChip(
          selected = true,
          onClick = { onEvent(BackupEvent.RemoveSource(path)) },
          hue = EnergyHue.Aqua,
          label = { Text(path.removePrefix("/storage/emulated/0")) },
          trailingIcon = {
            Icon(
              painterResource(Res.drawable.ic_close),
              stringResource(Res.string.backup_remove),
              Modifier.size(16.dp),
            )
          },
        )
      }
    }
    Text(
      stringResource(Res.string.backup_quick_title),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickSource.entries.forEach { quick ->
        EnergyChip(
          selected = false,
          onClick = { onEvent(BackupEvent.AddSources(listOf(quick.path))) },
          enabled = quick.path !in state.sources,
          hue = EnergyHue.Aqua,
          label = { Text(stringResource(quick.label)) },
        )
      }
    }
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      EnergyTextField(
        value = state.pathDraft,
        onValueChange = { onEvent(BackupEvent.PathDraft(it)) },
        label = stringResource(Res.string.backup_path_label),
        placeholder = "/storage/emulated/0/Recordings",
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onEvent(BackupEvent.AddDraft) }),
        modifier = Modifier.weight(1f),
      )
      EnergySecondaryButton(
        onClick = { onEvent(BackupEvent.AddDraft) },
        enabled = state.pathDraft.isNotBlank(),
      ) {
        Text(stringResource(Res.string.backup_add))
      }
    }
    val serial = state.selectedSerial
    EnergySecondaryButton(onClick = { serial?.let(onBrowse) }, enabled = serial != null) {
      Icon(painterResource(Res.drawable.ic_folder), null, Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(stringResource(Res.string.backup_browse_phone))
    }
  }
}

@Composable
internal fun FilterCard(state: BackupUiState, onEvent: (BackupEvent) -> Unit) {
  SetupCard(Res.string.backup_filter_title) {
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterPreset.entries.forEach { preset ->
        EnergyChip(
          selected = state.filter.trim() == preset.patterns,
          onClick = { onEvent(BackupEvent.Filter(preset.patterns)) },
          hue = EnergyHue.Aqua,
          label = { Text(stringResource(preset.label)) },
        )
      }
    }
    EnergyTextField(
      value = state.filter,
      onValueChange = { onEvent(BackupEvent.Filter(it)) },
      label = stringResource(Res.string.backup_filter_label),
      supportingText = stringResource(Res.string.backup_filter_hint),
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
internal fun DestinationCard(
  state: BackupUiState,
  canBrowse: Boolean,
  onEvent: (BackupEvent) -> Unit,
) {
  SetupCard(Res.string.backup_destination_title) {
    val noteText = state.destinationError ?: state.destinationNote?.let { stringResource(it) }
    EnergyTextField(
      value = state.destination,
      onValueChange = { onEvent(BackupEvent.Destination(it)) },
      label = stringResource(Res.string.backup_destination_label),
      placeholder = "D:\\PhoneBackup\\Phone",
      singleLine = true,
      isError = state.destinationError != null,
      supportingText = noteText,
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
      keyboardActions = KeyboardActions(onDone = { onEvent(BackupEvent.CheckDestination) }),
      modifier = Modifier.fillMaxWidth(),
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (canBrowse) {
        EnergySecondaryButton(onClick = { onEvent(BackupEvent.BrowseDestination) }) {
          Icon(painterResource(Res.drawable.ic_folder), null, Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(Res.string.backup_browse_pc))
        }
      }
      EnergyGhostButton(
        onClick = { onEvent(BackupEvent.CheckDestination) },
        enabled = state.destination.isNotBlank() && !state.checkingDestination,
        hue = EnergyHue.Aqua,
      ) {
        Text(stringResource(Res.string.backup_check_folder))
      }
      if (state.checkingDestination) DelayedLoadingIndicator(size = 28.dp)
    }
    state.detected?.let { DetectedBackup(it, onEvent) }
  }
}

/** A backup already saved in the chosen folder: offer to carry on with it. */
@Composable
private fun DetectedBackup(transfer: Transfer, onEvent: (BackupEvent) -> Unit) {
  val bringIntoView = remember { BringIntoViewRequester() }
  LaunchedEffect(transfer.id) { bringIntoView.bringIntoView() }
  val phone = transfer.deviceModel.ifBlank { transfer.activeSerial }
  GlassPanel(
    shape = MaterialTheme.shapes.medium,
    hue = EnergyHue.Gold,
    glow = { 0.45f },
    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(bringIntoView),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        painterResource(Res.drawable.ic_history),
        null,
        tint = MaterialTheme.colorScheme.tertiary,
      )
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          stringResource(Res.string.backup_detected_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          if (transfer.status == Transfer.STATUS_COMPLETED) {
            stringResource(Res.string.backup_detected_done, transfer.totalFiles, phone)
          } else {
            stringResource(
              Res.string.backup_detected_body,
              transfer.handledFiles,
              transfer.totalFiles,
              phone,
            )
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (transfer.canResume) {
        EnergySecondaryButton(onClick = { onEvent(BackupEvent.Resume(transfer)) }) {
          Text(stringResource(Res.string.backup_resume))
        }
      }
    }
  }
}

@Composable
internal fun Hint(text: String) {
  Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}
