@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_browse
import io.github.raghavsatyadev.phonebackup.shared.resources.action_change_folder
import io.github.raghavsatyadev.phonebackup.shared.resources.folder_label
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_content_copy
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_folder
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_copied
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_copy
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_adb_hint
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_folder_free
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_folder_loading
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_folder_saved
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_folder_unsaved
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_lan_hint
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_lan_label
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_no_network
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_pair_allow
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_pair_deny
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_pair_request
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_paired_phone
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_waiting_pair
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.folderFreeSpaceBytes
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal const val KEY_FOLDER_DRAFT = "pc_folder_draft"
internal const val KEY_FOLDER_APPLIED = "pc_folder_applied"

/** In-place PC backup folder chooser showing current path, native browse, and real free space. */
@Composable
internal fun PcFolderStepBody(
  state: PhoneBackupOnboardingState,
  answers: OnboardingAnswers,
  onUpdateAnswers: ((OnboardingAnswers) -> OnboardingAnswers) -> Unit,
  onBrowseFolder: () -> Unit,
  onSaveFolder: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val serverPath = state.vaultFolderPath
  val applied = answers.text(KEY_FOLDER_APPLIED)
  LaunchedEffect(serverPath) {
    if (!serverPath.isNullOrBlank() && serverPath != applied) {
      onUpdateAnswers { it.withText(KEY_FOLDER_APPLIED, serverPath).withText(KEY_FOLDER_DRAFT, serverPath) }
    }
  }
  val draft = answers.text(KEY_FOLDER_DRAFT) ?: serverPath.orEmpty()
  val activePath = draft.trim().ifBlank { serverPath.orEmpty() }
  val freeBytes = state.vaultFreeSpaceBytes ?: folderFreeSpaceBytes(activePath)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (serverPath == null && state.folderStatus is FolderEditStatus.Idle) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Text(
          text = stringResource(Res.string.onb_pc_folder_loading),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.onSurfaceVariant,
        )
      }
    }

    OutlinedTextField(
      value = draft,
      onValueChange = { value -> onUpdateAnswers { it.withText(KEY_FOLDER_DRAFT, value) } },
      label = { Text(stringResource(Res.string.folder_label)) },
      leadingIcon = { Icon(painterResource(Res.drawable.ic_folder), null) },
      singleLine = true,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth(),
    )

    val unsaved = draft.trim().isNotEmpty() && serverPath != null && draft.trim() != serverPath
    if (unsaved) {
      Text(
        text = stringResource(Res.string.onb_pc_folder_unsaved),
        style = MaterialTheme.typography.bodySmall,
        color = colors.primary,
      )
    } else if (freeBytes != null) {
      Text(
        text = stringResource(Res.string.onb_pc_folder_free, formatByteSize(freeBytes)),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
      OutlinedButton(
        onClick = onBrowseFolder,
        enabled = state.folderStatus !is FolderEditStatus.Saving,
        shapes = ButtonDefaults.shapes(),
      ) {
        Icon(painterResource(Res.drawable.ic_folder), null, Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(Res.string.action_browse))
      }
      if (unsaved) {
        FilledTonalButton(
          onClick = { onSaveFolder(draft.trim()) },
          enabled = state.folderStatus !is FolderEditStatus.Saving,
          shapes = ButtonDefaults.shapes(),
        ) {
          Text(stringResource(Res.string.action_change_folder))
        }
      }
    }

    when (val status = state.folderStatus) {
      FolderEditStatus.Idle, FolderEditStatus.Saving -> Unit
      is FolderEditStatus.Saved -> {
        Surface(
          color = colors.primaryContainer,
          contentColor = colors.onPrimaryContainer,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_check_circle), null, modifier = Modifier.size(18.dp))
            Text(stringResource(Res.string.onb_pc_folder_saved), style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
      is FolderEditStatus.Failed -> {
        Text(
          text = status.message,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.error,
        )
      }
    }
  }
}

/** In-place PC phone connection card: copyable LAN address + live pairing approval and status. */
@Composable
internal fun PcConnectStepBody(
  state: PhoneBackupOnboardingState,
  copiedLanAddress: Boolean,
  onCopyLanAddress: (String) -> Unit,
  onDecidePair: (id: String, allow: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val lanAddress =
    state.localLanAddress
      ?: state.pairedServerAddress?.takeUnless { it.startsWith("127.") || it.startsWith("localhost") }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    if (!lanAddress.isNullOrBlank()) {
      Surface(
        color = colors.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(Res.string.onb_pc_lan_label),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_wifi), null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Text(
              text = lanAddress,
              style = MaterialTheme.typography.titleMedium,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
              onClick = { onCopyLanAddress(lanAddress) },
              shapes = ButtonDefaults.shapes(),
            ) {
              Icon(
                painter = painterResource(if (copiedLanAddress) Res.drawable.ic_check_circle else Res.drawable.ic_content_copy),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
              )
              Spacer(Modifier.width(ButtonDefaults.IconSpacing))
              Text(stringResource(if (copiedLanAddress) Res.string.onb_copied else Res.string.onb_copy))
            }
          }
          Text(
            text = stringResource(Res.string.onb_pc_lan_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
          )
        }
      }
    } else {
      Text(
        text = stringResource(Res.string.onb_pc_no_network),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.error,
      )
    }

    val pending = state.desktopPairing.pendingRequests.firstOrNull()
    val pairedName = state.desktopPairing.lastPairedPhoneName
    when {
      pending != null -> {
        Surface(
          color = colors.secondaryContainer,
          contentColor = colors.onSecondaryContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = stringResource(Res.string.onb_pc_pair_request, pending.name.ifBlank { "Android phone" }, pending.ip),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = pending.code,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              fontSize = 32.sp,
              letterSpacing = 4.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = { onDecidePair(pending.id, true) },
                shapes = ButtonDefaults.shapes(),
              ) {
                Text(stringResource(Res.string.onb_pc_pair_allow))
              }
              OutlinedButton(
                onClick = { onDecidePair(pending.id, false) },
                shapes = ButtonDefaults.shapes(),
              ) {
                Text(stringResource(Res.string.onb_pc_pair_deny))
              }
            }
          }
        }
      }
      !pairedName.isNullOrBlank() -> {
        Surface(
          color = colors.primaryContainer,
          contentColor = colors.onPrimaryContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_check_circle), null, modifier = Modifier.size(22.dp))
            Text(
              text = stringResource(Res.string.onb_pc_paired_phone, pairedName),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
      else -> {
        Surface(
          color = colors.surfaceContainerLow,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
              text = stringResource(Res.string.onb_pc_waiting_pair),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onSurfaceVariant,
            )
          }
        }
      }
    }

    Text(
      text = stringResource(Res.string.onb_pc_adb_hint),
      style = MaterialTheme.typography.bodySmall,
      color = colors.onSurfaceVariant,
    )
  }
}

internal fun formatByteSize(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val units = listOf("KB", "MB", "GB", "TB")
  var value = bytes / 1024.0
  var idx = 0
  while (value >= 1024.0 && idx < units.lastIndex) {
    value /= 1024.0
    idx++
  }
  val rounded = (value * 10.0).roundToInt() / 10.0
  val shown = if (rounded >= 10.0 || rounded % 1.0 == 0.0) rounded.roundToInt().toString() else rounded.toString()
  return "$shown ${units[idx]}"
}

@Preview(name = "PC Folder - Light", showBackground = true, widthDp = 520)
@Composable
private fun PcFolderLightPreview() {
  PreviewTheme(dark = false) {
    PcFolderStepBody(
      state =
        PhoneBackupOnboardingState(
          isDesktop = true,
          vaultFolderPath = "D:\\PhoneBackup\\Photos",
          vaultFreeSpaceBytes = 248L * 1024 * 1024 * 1024,
          folderStatus = FolderEditStatus.Saved("D:\\PhoneBackup\\Photos"),
        ),
      answers = OnboardingAnswers(),
      onUpdateAnswers = {},
      onBrowseFolder = {},
      onSaveFolder = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "PC Folder - Dark",
  showBackground = true,
  widthDp = 520,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PcFolderDarkPreview() {
  PreviewTheme(dark = true) {
    PcFolderStepBody(
      state =
        PhoneBackupOnboardingState(
          isDesktop = true,
          vaultFolderPath = "D:\\PhoneBackup\\Photos",
          vaultFreeSpaceBytes = 248L * 1024 * 1024 * 1024,
        ),
      answers = OnboardingAnswers(),
      onUpdateAnswers = {},
      onBrowseFolder = {},
      onSaveFolder = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(name = "PC Connect Waiting - Light", showBackground = true, widthDp = 520)
@Composable
private fun PcConnectLightPreview() {
  PreviewTheme(dark = false) {
    PcConnectStepBody(
      state = PhoneBackupOnboardingState(isDesktop = true, localLanAddress = "192.168.1.42:9877"),
      copiedLanAddress = false,
      onCopyLanAddress = {},
      onDecidePair = { _, _ -> },
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "PC Connect Pending - Dark",
  showBackground = true,
  widthDp = 520,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PcConnectPendingDarkPreview() {
  PreviewTheme(dark = true) {
    PcConnectStepBody(
      state =
        PhoneBackupOnboardingState(
          isDesktop = true,
          localLanAddress = "192.168.1.42:9877",
          desktopPairing =
            DesktopPairingHost(
              pendingRequests = listOf(PairRequestInfo("req-1", "Pixel 9 Pro", "428 913", "192.168.1.55")),
            ),
        ),
      copiedLanAddress = false,
      onCopyLanAddress = {},
      onDecidePair = { _, _ -> },
      modifier = Modifier.padding(16.dp),
    )
  }
}
