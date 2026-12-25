@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.backup.data.AdbDevice
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberCountUpInt
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Focused Desktop Backup hero card: Server Online status pill, connected phone & latest backup
 * summary, and ONE prominent "Back Up Now" primary action.
 */
@Composable
fun BackupHeroCard(
  state: BackupUiState,
  onEvent: (BackupEvent) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val activeDevice = state.selectedDevice
  val latestTransfer = state.transfers.firstOrNull()

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    color = colors.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Server status + connected devices pills
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (state.connected) colors.primaryContainer else colors.errorContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painterResource(if (state.connected) Res.drawable.ic_check_circle else Res.drawable.ic_error),
              contentDescription = null,
              tint = if (state.connected) colors.onPrimaryContainer else colors.onErrorContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(if (state.connected) Res.string.backup_server_online else Res.string.backup_server_offline),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Medium,
              color = if (state.connected) colors.onPrimaryContainer else colors.onErrorContainer,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = colors.secondaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painterResource(Res.drawable.ic_smartphone),
              contentDescription = null,
              tint = colors.onSecondaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text =
                if (state.devices.isEmpty()) {
                  stringResource(Res.string.backup_phones_none)
                } else {
                  pluralStringResource(Res.plurals.backup_phones_connected, state.devices.size, state.devices.size)
                },
              style = MaterialTheme.typography.labelLarge,
              color = colors.onSecondaryContainer,
            )
          }
        }
      }

      // Main device & destination summary
      val headline =
        when {
          !state.connected -> stringResource(Res.string.backup_hero_unreachable)
          activeDevice != null -> activeDevice.label
          else -> stringResource(Res.string.backup_hero_connect_phone)
        }
      val latestHandled = rememberCountUpInt(latestTransfer?.handledFiles ?: 0)
      val subtitle =
        when {
          !state.connected -> stringResource(Res.string.backup_hero_sub_offline)
          activeDevice == null -> stringResource(Res.string.backup_hero_sub_no_phone)
          state.sources.isNotEmpty() && state.destination.isNotBlank() ->
            pluralStringResource(Res.plurals.backup_hero_folders_dest, state.sources.size, state.sources.size, state.destination)
          latestTransfer != null ->
            stringResource(
              Res.string.backup_hero_latest,
              latestHandled,
              latestTransfer.totalFiles,
              statusLabel(latestTransfer.status),
            )
          else -> stringResource(Res.string.backup_hero_sub_ready)
        }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = headline,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
          color = colors.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // ONE prominent primary CTA
      val height = ButtonDefaults.MediumContainerHeight
      if (state.connected && activeDevice == null) {
        Button(
          onClick = { onEvent(BackupEvent.OpenWifi) },
          shapes = ButtonDefaults.shapesFor(height),
          contentPadding = ButtonDefaults.contentPaddingFor(height),
          modifier = Modifier.fillMaxWidth().heightIn(min = height),
        ) {
          Icon(painterResource(Res.drawable.ic_wifi), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
          Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
          Text(stringResource(Res.string.backup_cta_connect_wifi), style = ButtonDefaults.textStyleFor(height))
        }
      } else {
        Button(
          onClick = { onEvent(BackupEvent.Start) },
          enabled = state.canStart,
          shapes = ButtonDefaults.shapesFor(height),
          contentPadding = ButtonDefaults.contentPaddingFor(height),
          modifier = Modifier.fillMaxWidth().heightIn(min = height),
        ) {
          Icon(painterResource(Res.drawable.ic_play), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
          Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
          Text(stringResource(Res.string.backup_cta_now), style = ButtonDefaults.textStyleFor(height))
        }
      }
    }
  }
}

@Preview(name = "Desktop Backup Hero - Light", showBackground = true, widthDp = 560)
@Composable
private fun BackupHeroLightPreview() {
  PreviewTheme(dark = false) {
    BackupHeroCard(
      state =
        BackupUiState(
          connected = true,
          devices = persistentListOf(AdbDevice("R5CX109ABCD", state = "device", model = "Galaxy S25 Ultra", transport = "usb")),
          devicesLoaded = true,
          selectedSerial = "R5CX109ABCD",
          sources = persistentListOf(QuickSource.Dcim.path, QuickSource.Pictures.path),
          destination = "D:\\PhoneBackup\\GalaxyS25",
        ),
      onEvent = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "Desktop Backup Hero - Dark",
  showBackground = true,
  widthDp = 560,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun BackupHeroDarkPreview() {
  PreviewTheme(dark = true) {
    BackupHeroCard(
      state = BackupUiState(connected = true, devicesLoaded = true),
      onEvent = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}
