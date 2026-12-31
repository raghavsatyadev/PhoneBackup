package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Connects to a phone with wireless debugging on (address from its Developer options). */
@Composable
internal fun WifiDialog(state: BackupUiState, onEvent: (BackupEvent) -> Unit) {
  EnergyDialog(
    onDismissRequest = { onEvent(BackupEvent.CloseWifi) },
    icon = { Icon(painterResource(Res.drawable.ic_wifi), null) },
    title = { Text(stringResource(Res.string.backup_wifi_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(Res.string.backup_wifi_body))
        EnergyTextField(
          value = state.wifiAddress,
          onValueChange = { onEvent(BackupEvent.WifiAddress(it)) },
          label = stringResource(Res.string.backup_wifi_label),
          placeholder = "192.168.1.20:5555",
          singleLine = true,
          isError = state.wifiError != null,
          supportingText = state.wifiError,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { onEvent(BackupEvent.ConnectWifi) }),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      EnergyButton(
        onClick = { onEvent(BackupEvent.ConnectWifi) },
        enabled = state.wifiAddress.isNotBlank() && !state.wifiBusy,
        hue = EnergyHue.Aqua,
      ) {
        Text(
          stringResource(
            if (state.wifiBusy) Res.string.backup_wifi_connecting
            else Res.string.backup_wifi_connect
          )
        )
      }
    },
    dismissButton = {
      EnergyGhostButton(onClick = { onEvent(BackupEvent.CloseWifi) }) {
        Text(stringResource(Res.string.action_cancel))
      }
    },
  )
}

/** Resuming a backup with a different phone than the one that started it. */
@Composable
internal fun MismatchDialog(mismatch: DeviceMismatch, onEvent: (BackupEvent) -> Unit) {
  EnergyDialog(
    onDismissRequest = { onEvent(BackupEvent.DismissMismatch) },
    icon = { Icon(painterResource(Res.drawable.ic_smartphone), null) },
    title = { Text(stringResource(Res.string.backup_mismatch_title)) },
    text = {
      Text(stringResource(Res.string.backup_mismatch_body, mismatch.oldLabel, mismatch.newLabel))
    },
    confirmButton = {
      EnergyButton(onClick = { onEvent(BackupEvent.ConfirmMismatch) }, hue = EnergyHue.Gold) {
        Text(stringResource(Res.string.backup_mismatch_confirm, mismatch.newLabel))
      }
    },
    dismissButton = {
      EnergyGhostButton(onClick = { onEvent(BackupEvent.DismissMismatch) }) {
        Text(stringResource(Res.string.action_cancel))
      }
    },
  )
}

/** Wraps [actions] so Cancel asks first via a Borealis glass dialog. */
@Composable
internal fun rememberConfirmingActions(actions: TransferActions): TransferActions {
  var pending by remember { mutableStateOf<String?>(null) }
  pending?.let { id ->
    EnergyDialog(
      onDismissRequest = { pending = null },
      icon = { Icon(painterResource(Res.drawable.ic_close), null) },
      title = { Text(stringResource(Res.string.backup_cancel_title)) },
      text = { Text(stringResource(Res.string.backup_cancel_body)) },
      confirmButton = {
        EnergyButton(
          onClick = {
            pending = null
            actions.onCancel(id)
          },
          hue = EnergyHue.Coral,
        ) {
          Text(stringResource(Res.string.backup_cancel))
        }
      },
      dismissButton = {
        EnergyGhostButton(onClick = { pending = null }) {
          Text(stringResource(Res.string.backup_keep_going))
        }
      },
    )
  }
  return remember(actions) {
    TransferActions(actions.onPause, actions.onResume, { pending = it }, actions.onRetry)
  }
}
