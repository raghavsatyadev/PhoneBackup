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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.phonebackup.shared.backup.data.AdbDevice
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberCountUpInt
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Focused Borealis Desktop Backup hero card: anchored aurora glass, server status badge, connected
 * phone & latest backup summary, and ONE prominent primary CTA.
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
  val heroHue = if (state.connected) EnergyHue.Aqua else EnergyHue.Coral
  val auroraTime = remember { mutableFloatStateOf(0f) }

  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    hue = heroHue,
    glow = { 0.55f },
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .aurora(hue = { heroHue }, shape = AuroraShape.ARC, time = auroraTime, gain = { 0.34f })
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EnergyBadge(hue = if (state.connected) EnergyHue.Emerald else EnergyHue.Coral) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painterResource(
                if (state.connected) Res.drawable.ic_check_circle else Res.drawable.ic_error
              ),
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text =
                stringResource(
                  if (state.connected) Res.string.backup_server_online
                  else Res.string.backup_server_offline
                ),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Medium,
            )
          }
        }
        EnergyBadge(hue = EnergyHue.Aqua) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painterResource(Res.drawable.ic_smartphone),
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text =
                if (state.devices.isEmpty()) stringResource(Res.string.backup_phones_none)
                else
                  pluralStringResource(
                    Res.plurals.backup_phones_connected,
                    state.devices.size,
                    state.devices.size,
                  ),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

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
            pluralStringResource(
              Res.plurals.backup_hero_folders_dest,
              state.sources.size,
              state.sources.size,
              state.destination,
            )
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

      if (state.connected && activeDevice == null) {
        EnergyButton(
          onClick = { onEvent(BackupEvent.OpenWifi) },
          hue = EnergyHue.Aqua,
          modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
          Icon(painterResource(Res.drawable.ic_wifi), null, Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(Res.string.backup_cta_connect_wifi), fontWeight = FontWeight.SemiBold)
        }
      } else {
        EnergyButton(
          onClick = { onEvent(BackupEvent.Start) },
          enabled = state.canStart,
          hue = EnergyHue.Aqua,
          modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
          Icon(painterResource(Res.drawable.ic_play), null, Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(Res.string.backup_cta_now), fontWeight = FontWeight.SemiBold)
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
          devices =
            persistentListOf(
              AdbDevice(
                "R5CX109ABCD",
                state = "device",
                model = "Galaxy S25 Ultra",
                transport = "usb",
              )
            ),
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
