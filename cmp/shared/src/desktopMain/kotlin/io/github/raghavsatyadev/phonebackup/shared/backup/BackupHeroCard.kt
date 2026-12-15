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
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.backup.data.AdbDevice
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_error
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_play
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_smartphone
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.painterResource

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
              text = if (state.connected) "Server Online" else "Server Offline",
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
                when (state.devices.size) {
                  0 -> "No phone connected"
                  1 -> "1 phone connected"
                  else -> "${state.devices.size} phones connected"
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
          !state.connected -> "Backup server unreachable"
          activeDevice != null -> activeDevice.label
          else -> "Connect a phone to back up"
        }
      val subtitle =
        when {
          !state.connected -> "Check that the PhoneBackup server is running on this PC."
          activeDevice == null -> "Plug in via USB or connect over wireless debugging on your home Wi-Fi."
          state.sources.isNotEmpty() && state.destination.isNotBlank() ->
            "${state.sources.size} folder(s) → ${state.destination}"
          latestTransfer != null ->
            "Latest backup: ${latestTransfer.handledFiles}/${latestTransfer.totalFiles} files (${latestTransfer.status})"
          else -> "Select phone folders and a destination folder below to start."
        }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = headline,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
          color = colors.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.onSurfaceVariant,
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
          Text("Connect Phone over Wi-Fi", style = ButtonDefaults.textStyleFor(height))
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
          Text("Back Up Now", style = ButtonDefaults.textStyleFor(height))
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
