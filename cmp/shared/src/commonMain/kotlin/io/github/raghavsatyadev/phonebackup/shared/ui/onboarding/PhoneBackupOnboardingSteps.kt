package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.onboarding.ChecklistSparkGraphic
import io.github.raghavsatyadev.appkit.onboarding.DeviceLinkGraphic
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingIcons
import io.github.raghavsatyadev.appkit.onboarding.OnboardingMedia
import io.github.raghavsatyadev.appkit.onboarding.OnboardingOption
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.PulsingRadarGraphic
import io.github.raghavsatyadev.appkit.onboarding.ShieldPulseGraphic
import io.github.raghavsatyadev.appkit.onboarding.SparkFocusGraphic

internal const val STEP_ROLE = "role"
internal const val STEP_SCOPE = "backup_scope"
private const val STEP_PHONE_SETUP = "phone_setup"
private const val STEP_WIFI_POLICY = "wifi_policy"
private const val STEP_PC_SETUP = "pc_setup"
private const val STEP_PC_PAIRING = "pc_pairing"
private const val STEP_RESTORE_SETUP = "restore_setup"
private const val STEP_READY = "ready"

/** Resolves the adaptive PhoneBackup onboarding steps based on the user's selected role. */
internal fun buildPhoneBackupSteps(
  answers: OnboardingAnswers,
  state: PhoneBackupOnboardingState,
  wifiOnly: Boolean,
  copiedLanAddress: Boolean,
  onToggleWifiOnly: (Boolean) -> Unit,
  onVerifyVault: () -> Unit,
  onCopyLanAddress: (String) -> Unit,
  onPairOrServers: () -> Unit,
  onConfigureVaultFolder: () -> Unit,
): List<OnboardingStep> {
  val role = answers.selectedOption(STEP_ROLE) ?: state.defaultRole
  return buildList {
    add(roleChoiceStep(state))
    when (role) {
      OnboardingRole.PHONE_BACKUP ->
        addAll(phoneBackupBranch(state, wifiOnly, onToggleWifiOnly, onPairOrServers))
      OnboardingRole.PC_SERVER ->
        addAll(pcServerBranch(state, copiedLanAddress, onCopyLanAddress, onPairOrServers, onConfigureVaultFolder))
      else ->
        add(restoreBranchStep(state, onVerifyVault, onPairOrServers))
    }
    add(readyStep(role, answers, state, wifiOnly))
  }
}

private fun roleChoiceStep(state: PhoneBackupOnboardingState): OnboardingStep.ChoiceStep =
  OnboardingStep.ChoiceStep(
    id = STEP_ROLE,
    eyebrow = "PhoneBackup Setup",
    title = "What are you setting up right now?",
    subtitle = "We'll tailor your setup checklist and home screen to this device.",
    media = OnboardingMedia.Graphic { EncryptedTunnelGraphic(it) },
    options =
      listOf(
        OnboardingOption(
          id = OnboardingRole.PHONE_BACKUP,
          title = "Back up this Phone to my PC",
          subtitle = "Send photos & folders over Wi-Fi straight to your PC vault",
          icon = OnboardingIcons.Sparkle,
          badge = if (!state.isDesktop) "Recommended" else null,
        ),
        OnboardingOption(
          id = OnboardingRole.PC_SERVER,
          title = "Set up this PC as my Backup Server",
          subtitle = "Receive phone photos on LAN and run USB or Wi-Fi backups",
          icon = OnboardingIcons.Shield,
          badge = if (state.isDesktop) "Recommended" else null,
        ),
        OnboardingOption(
          id = OnboardingRole.RESTORE,
          title = "Browse or Restore an Existing Backup",
          subtitle = "Connect to your PC library or resume an earlier transfer",
          icon = OnboardingIcons.Check,
        ),
      ),
  )

private fun phoneBackupBranch(
  state: PhoneBackupOnboardingState,
  wifiOnly: Boolean,
  onToggleWifiOnly: (Boolean) -> Unit,
  onPairOrServers: () -> Unit,
): List<OnboardingStep> {
  val permsReady = state.permissions.localNetworkGranted && state.permissions.notificationsGranted
  val pairSubtitle =
    when {
      state.isPaired -> "Connected to ${state.pairedServerName} (${state.pairedServerAddress})"
      state.discoveredCount > 0 ->
        "Found ${state.firstDiscoveredName} on your Wi-Fi — tap to pair with 6-digit code."
      else -> "Open PhoneBackup on your PC on the same Wi-Fi, or add its IP address."
    }
  return listOf(
    OnboardingStep.SetupStep(
      id = STEP_PHONE_SETUP,
      eyebrow = "In-flow setup",
      title = "Connect your phone to your PC",
      subtitle = "Grant access and pair right here so one-tap backup works immediately.",
      media = OnboardingMedia.Graphic { DeviceLinkGraphic(it) },
      items =
        listOf(
          OnboardingSetupItem(
            id = "lan_access",
            title = "Local Wi-Fi & transfer notifications",
            subtitle =
              if (permsReady) "Ready to discover PCs and show live upload progress."
              else "Allows automatic PC discovery on your Wi-Fi and background transfer alerts.",
            actionLabel = if (permsReady) "Ready" else "Grant access",
            status = if (permsReady) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
            icon = OnboardingIcons.Shield,
            onAction = {
              if (!state.permissions.localNetworkGranted) state.permissions.onRequestLocalNetwork()
              if (!state.permissions.notificationsGranted) state.permissions.onRequestNotifications()
            },
          ),
          OnboardingSetupItem(
            id = "pair_pc",
            title = "Pair with your PC vault",
            subtitle = pairSubtitle,
            actionLabel =
              when {
                state.isPaired -> "Switch PC"
                state.discoveredCount > 0 -> "Pair now"
                else -> "Find PC"
              },
            status = if (state.isPaired) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
            helperHint = if (!state.isPaired) "You can also pair anytime from Settings." else null,
            icon = OnboardingIcons.Sparkle,
            onAction = onPairOrServers,
          ),
        ),
    ),
    OnboardingStep.ChoiceStep(
      id = STEP_SCOPE,
      eyebrow = "Backup scope",
      title = "What should we back up first?",
      subtitle = "Pick one or more categories to prioritize on this device.",
      multiSelect = true,
      required = false,
      media = OnboardingMedia.Graphic { ChecklistSparkGraphic(it) },
      options =
        listOf(
          OnboardingOption(
            id = "photos",
            title = "Photos & Videos",
            subtitle = "Camera roll (DCIM), Pictures, and original EXIF dates",
            badge = "Default",
          ),
          OnboardingOption(
            id = "documents",
            title = "Documents & PDFs",
            subtitle = "Receipts, notes, and office files",
          ),
          OnboardingOption(
            id = "downloads",
            title = "Downloads & WhatsApp Media",
            subtitle = "Saved attachments and shared media folders",
          ),
        ),
    ),
    OnboardingStep.WalkthroughStep(
      id = STEP_WIFI_POLICY,
      eyebrow = "Local-first policy",
      title = "Fast Wi-Fi transfers, zero cloud",
      subtitle = "Photos stay on your home network and land directly in your chosen PC folder.",
      media = OnboardingMedia.Graphic { ShieldPulseGraphic(it) },
      highlights =
        listOf(
          "Share directly from any gallery app or tap Back Up Now on the home screen.",
          "Duplicate files are skipped automatically so repeat backups stay fast.",
        ),
      interactiveDemo = { mod ->
        Row(
          modifier = mod.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Wi-Fi only transfers",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Avoid mobile data when syncing large photo batches.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = wifiOnly, onCheckedChange = onToggleWifiOnly)
        }
      },
    ),
  )
}

private fun pcServerBranch(
  state: PhoneBackupOnboardingState,
  copiedLanAddress: Boolean,
  onCopyLanAddress: (String) -> Unit,
  onPairOrServers: () -> Unit,
  onConfigureVaultFolder: () -> Unit,
): List<OnboardingStep> {
  val lanAddress =
    state.localLanAddress
      ?: state.pairedServerAddress?.takeUnless { it.startsWith("127.") || it.startsWith("localhost") }
  val serverSubtitle =
    when {
      !lanAddress.isNullOrBlank() && state.isPaired ->
        "Listening on $lanAddress (${state.pairedServerName}) — enter this on your phone if needed."
      !lanAddress.isNullOrBlank() -> "Share $lanAddress with your phone on the same Wi-Fi to pair."
      state.isPaired -> "Listening at ${state.pairedServerAddress} (${state.pairedServerName})"
      else -> "Start or link the PhoneBackup server on this computer."
    }
  return listOf(
    OnboardingStep.SetupStep(
      id = STEP_PC_SETUP,
      eyebrow = "PC Vault setup",
      title = "Verify your PC backup server",
      subtitle = "Confirm the local LAN server is listening and choose where photos are stored.",
      media =
        OnboardingMedia.Interactive { mod ->
          PcServerLanStage(
            lanAddress = lanAddress,
            copied = copiedLanAddress,
            onCopyAddress = { lanAddress?.let(onCopyLanAddress) },
            modifier = mod,
          )
        },
      items =
        listOf(
          OnboardingSetupItem(
            id = "lan_server",
            title = "Local LAN server",
            subtitle = serverSubtitle,
            actionLabel = if (state.isPaired) "Manage" else "Configure",
            status = if (state.isPaired) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
            icon = OnboardingIcons.Shield,
            onAction = onPairOrServers,
          ),
          OnboardingSetupItem(
            id = "vault_folder",
            title = "Backup destination folder",
            subtitle = state.vaultFolderPath ?: "Choose the folder on this PC where phone photos will be saved.",
            actionLabel = if (state.vaultFolderPath != null) "Change folder" else "Choose folder",
            status =
              if (!state.vaultFolderPath.isNullOrBlank()) OnboardingSetupStatus.Completed
              else OnboardingSetupStatus.Pending,
            icon = OnboardingIcons.Sparkle,
            onAction = onConfigureVaultFolder,
          ),
        ),
    ),
    OnboardingStep.WalkthroughStep(
      id = STEP_PC_PAIRING,
      eyebrow = "Instant pairing",
      title = "Approve phones with one click",
      subtitle = "Phones on your Wi-Fi find this PC automatically — just confirm the 6-digit code.",
      media = OnboardingMedia.Graphic { ShieldPulseGraphic(it) },
      highlights =
        listOf(
          "Closing the window keeps PhoneBackup running quietly in your system tray.",
          "Use the Backup tab anytime for full USB or wireless ADB folder backups.",
        ),
    ),
  )
}

private fun restoreBranchStep(
  state: PhoneBackupOnboardingState,
  onVerifyVault: () -> Unit,
  onPairOrServers: () -> Unit,
): OnboardingStep.SetupStep {
  // Nothing can be verified before a PC is paired.
  val check = if (state.isPaired) state.vaultCheck else VaultCheck.Idle
  return OnboardingStep.SetupStep(
    id = STEP_RESTORE_SETUP,
    eyebrow = "Vault connection",
    title = "Connect to your backup vault",
    subtitle = "Link your PC server so you can browse albums, people, or resume saved transfers.",
    media = OnboardingMedia.Graphic { PulsingRadarGraphic(it, centerIcon = OnboardingIcons.Shield) },
    items =
      listOf(
        OnboardingSetupItem(
          id = "restore_pair",
          title = "Select your PC vault",
          subtitle =
            if (state.isPaired) "Connected to ${state.pairedServerName} (${state.pairedServerAddress})"
            else "Pair with the PC holding your backed-up library.",
          actionLabel = if (state.isPaired) "Change PC" else "Connect PC",
          status = if (state.isPaired) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
          icon = OnboardingIcons.Shield,
          onAction = onPairOrServers,
        ),
        OnboardingSetupItem(
          id = "restore_verify",
          title = "Verify vault access",
          subtitle =
            when {
              !state.isPaired -> "Pair with a PC first, then check that it accepts this device."
              check == VaultCheck.Checking -> "Checking with ${state.pairedServerName}…"
              check == VaultCheck.Verified -> "Token verified — library and transfer history are ready."
              check == VaultCheck.Rejected -> "The PC refused this device's token. Pair with it again."
              check == VaultCheck.Unreachable -> "Couldn't reach the PC. Check it is on and on the same Wi-Fi."
              else -> "Check that the PC still accepts this device's pairing token."
            },
          actionLabel =
            when {
              !state.isPaired -> "Pair first"
              check == VaultCheck.Checking -> "Checking…"
              check == VaultCheck.Verified -> "Verified"
              check == VaultCheck.Rejected || check == VaultCheck.Unreachable -> "Retry"
              else -> "Verify"
            },
          status =
            if (check == VaultCheck.Verified) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
          icon = OnboardingIcons.Check,
          onAction = if (state.isPaired) onVerifyVault else onPairOrServers,
        ),
      ),
  )
}

private fun readyStep(
  role: String,
  answers: OnboardingAnswers,
  state: PhoneBackupOnboardingState,
  wifiOnly: Boolean,
): OnboardingStep.ReadyStep {
  val roleLabel =
    when (role) {
      OnboardingRole.PC_SERVER -> "PC Backup Server"
      OnboardingRole.RESTORE -> "Browse & Restore Vault"
      else -> "Phone to PC Backup"
    }
  val ctaLabel =
    when {
      role == OnboardingRole.PC_SERVER -> "Open Backup Console"
      !state.isPaired -> "Finish setup"
      role == OnboardingRole.RESTORE -> "Open Vault"
      else -> "Back Up Now"
    }
  val scopes = answers.selectedOptions(STEP_SCOPE).ifEmpty { setOf("photos") }
  val summary =
    buildList {
      add(OnboardingSummaryHighlight("Setup path", roleLabel, OnboardingIcons.Sparkle))
      add(
        OnboardingSummaryHighlight(
          "PC Vault",
          state.pairedServerName ?: "Not paired yet (pair anytime in Settings)",
          OnboardingIcons.Shield,
        )
      )
      if (role == OnboardingRole.PHONE_BACKUP) {
        val scopeText = scopes.joinToString(", ") { it.replaceFirstChar(Char::uppercase) }
        add(
          OnboardingSummaryHighlight(
            "Backup scope",
            "$scopeText · ${if (wifiOnly) "Wi-Fi only" else "Any network"}",
            OnboardingIcons.Check,
          )
        )
      } else if (role == OnboardingRole.PC_SERVER && !state.vaultFolderPath.isNullOrBlank()) {
        add(OnboardingSummaryHighlight("Destination folder", state.vaultFolderPath, OnboardingIcons.Check))
      }
    }

  return OnboardingStep.ReadyStep(
    id = STEP_READY,
    eyebrow = "All set",
    title =
      when {
        state.isPaired -> "Your vault is ready"
        role == OnboardingRole.PC_SERVER -> "Finish setting up this PC"
        else -> "Pair a PC to finish"
      },
    subtitle = "You can re-run this setup guide anytime from Settings.",
    media = OnboardingMedia.Graphic { SparkFocusGraphic(it) },
    summaryItems = summary,
    primaryActionLabel = ctaLabel,
  )
}
