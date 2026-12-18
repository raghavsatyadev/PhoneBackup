package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import io.github.raghavsatyadev.appkit.onboarding.OnboardingFeature
import io.github.raghavsatyadev.appkit.onboarding.OnboardingIcons
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.OnboardingTask
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.ui.folderFreeSpaceBytes

private const val STEP_FEATURES = "features"
private const val STEP_PHONE_PAIR = "phone_pair"
private const val STEP_PERM_LAN = "perm_local_network"
private const val STEP_PERM_NOTIF = "perm_notifications"
private const val STEP_PHONE_CHECK = "phone_check"
private const val STEP_PC_FOLDER = "pc_folder"
private const val STEP_PC_CONNECT = "pc_connect"
private const val STEP_READY = "ready"

/** Builds the platform-specific onboarding steps; the platform decides the flow, never the user. */
internal fun buildPhoneBackupSteps(
  state: PhoneBackupOnboardingState,
  strings: OnboardingStrings,
  copiedLanAddress: Boolean,
  onStartPair: (address: String, name: String) -> Unit,
  onCancelPair: () -> Unit,
  onStartLiveCheck: () -> Unit,
  onRetryLiveCheck: () -> Unit,
  onBrowseFolder: () -> Unit,
  onSaveFolder: (String) -> Unit,
  onCopyLanAddress: (String) -> Unit,
  onDecidePair: (id: String, allow: Boolean) -> Unit,
): List<OnboardingStep> = buildList {
  add(featuresStep(state.isDesktop, strings))
  if (state.isDesktop) {
    addAll(pcSteps(state, strings, copiedLanAddress, onBrowseFolder, onSaveFolder, onCopyLanAddress, onDecidePair))
  } else {
    addAll(phoneSteps(state, strings, onStartPair, onCancelPair, onStartLiveCheck, onRetryLiveCheck))
  }
  add(readyStep(state, strings))
}

private fun featuresStep(isDesktop: Boolean, strings: OnboardingStrings): OnboardingStep.WalkthroughStep =
  OnboardingStep.WalkthroughStep(
    id = STEP_FEATURES,
    eyebrow = strings.eyebrowSetup,
    title = if (isDesktop) strings.pcFeaturesTitle else strings.phoneFeaturesTitle,
    subtitle = if (isDesktop) strings.pcFeaturesSubtitle else strings.phoneFeaturesSubtitle,
    features =
      if (isDesktop) {
        listOf(
          OnboardingFeature(strings.pcFeatReceiveTitle, strings.pcFeatReceiveDesc, OnboardingIcons.Sparkle),
          OnboardingFeature(strings.pcFeatBackupTitle, strings.pcFeatBackupDesc, OnboardingIcons.Shield),
          OnboardingFeature(strings.pcFeatLibraryTitle, strings.pcFeatLibraryDesc, OnboardingIcons.Check),
        )
      } else {
        listOf(
          OnboardingFeature(strings.phoneFeatBackupTitle, strings.phoneFeatBackupDesc, OnboardingIcons.Sparkle),
          OnboardingFeature(strings.phoneFeatLibraryTitle, strings.phoneFeatLibraryDesc, OnboardingIcons.Check),
          OnboardingFeature(strings.phoneFeatRestoreTitle, strings.phoneFeatRestoreDesc, OnboardingIcons.Shield),
        )
      },
  )

private fun phoneSteps(
  state: PhoneBackupOnboardingState,
  strings: OnboardingStrings,
  onStartPair: (address: String, name: String) -> Unit,
  onCancelPair: () -> Unit,
  onStartLiveCheck: () -> Unit,
  onRetryLiveCheck: () -> Unit,
): List<OnboardingStep> = buildList {
  if (state.permissions.localNetworkNeeded) {
    add(
      OnboardingStep.PermissionStep(
        id = STEP_PERM_LAN,
        eyebrow = strings.eyebrowPermissions,
        title = strings.permLanTitle,
        subtitle = strings.permLanSubtitle,
        granted = state.permissions.localNetworkGranted,
        actionLabel = strings.permLanBtn,
        onRequest = state.permissions.onRequestLocalNetwork,
        reasons =
          listOf(
            OnboardingFeature(strings.permLanReason1Title, strings.permLanReason1Desc, OnboardingIcons.Sparkle),
            OnboardingFeature(strings.permLanReason2Title, strings.permLanReason2Desc, OnboardingIcons.Shield),
          ),
        required = false,
        grantedLabel = strings.permAllowed,
        notNowLabel = strings.permNotNow,
        deniedMessage = if (state.permissions.localNetworkDenied) strings.permLanDenied else null,
        settingsLabel = strings.permSettingsBtn,
        onOpenSettings = state.permissions.onOpenAppSettings,
      )
    )
  }
  add(
    OnboardingStep.CustomStep(
      id = STEP_PHONE_PAIR,
      eyebrow = strings.eyebrowConnect,
      title = strings.phonePairTitle,
      subtitle = strings.phonePairSubtitle,
    ) {
      PhonePairStepBody(
        state = state,
        answers = answers,
        onUpdateAnswers = ::updateAnswers,
        onStartPair = onStartPair,
        onCancelPair = onCancelPair,
      )
    }
  )
  if (state.permissions.notificationsNeeded) {
    add(
      OnboardingStep.PermissionStep(
        id = STEP_PERM_NOTIF,
        eyebrow = strings.eyebrowPermissions,
        title = strings.permNotifTitle,
        subtitle = strings.permNotifSubtitle,
        granted = state.permissions.notificationsGranted,
        actionLabel = strings.permNotifBtn,
        onRequest = state.permissions.onRequestNotifications,
        reasons =
          listOf(
            OnboardingFeature(strings.permNotifReason1Title, strings.permNotifReason1Desc, OnboardingIcons.Play),
            OnboardingFeature(strings.permNotifReason2Title, strings.permNotifReason2Desc, OnboardingIcons.Check),
          ),
        required = false,
        grantedLabel = strings.permAllowed,
        notNowLabel = strings.permNotNow,
        deniedMessage = if (state.permissions.notificationsDenied) strings.permNotifDenied else null,
        settingsLabel = strings.permSettingsBtn,
        onOpenSettings = state.permissions.onOpenAppSettings,
      )
    )
  }
  if (state.isPaired) {
    val check = state.liveCheck
    add(
      OnboardingStep.TaskStep(
        id = STEP_PHONE_CHECK,
        eyebrow = strings.eyebrowCheck,
        title = strings.checkTitle,
        subtitle = strings.checkSubtitle,
        required = false,
        onEnter = onStartLiveCheck,
        tasks =
          listOf(
            OnboardingTask(
              id = "ping",
              title = strings.checkTaskPing,
              detail = if (check.pingStatus == OnboardingSetupStatus.Completed) strings.checkTaskPingOk else null,
              status = check.pingStatus,
              actionLabel = if (check.pingStatus is OnboardingSetupStatus.NeedsAttention) strings.retry else null,
              onAction = if (check.pingStatus is OnboardingSetupStatus.NeedsAttention) onRetryLiveCheck else null,
            ),
            OnboardingTask(
              id = "library",
              title = strings.checkTaskLibrary,
              detail =
                if (check.libraryStatus == OnboardingSetupStatus.Completed) {
                  val count = check.photoCount ?: 0
                  if (count > 0) strings.checkTaskLibraryOk else strings.checkTaskLibraryEmpty
                } else null,
              status = check.libraryStatus,
              actionLabel = if (check.libraryStatus is OnboardingSetupStatus.NeedsAttention) strings.retry else null,
              onAction = if (check.libraryStatus is OnboardingSetupStatus.NeedsAttention) onRetryLiveCheck else null,
            ),
          ),
        completedTitle = strings.checkDoneTitle,
        completedMessage = strings.checkDoneMsg,
      )
    )
  }
}

private fun pcSteps(
  state: PhoneBackupOnboardingState,
  strings: OnboardingStrings,
  copiedLanAddress: Boolean,
  onBrowseFolder: () -> Unit,
  onSaveFolder: (String) -> Unit,
  onCopyLanAddress: (String) -> Unit,
  onDecidePair: (id: String, allow: Boolean) -> Unit,
): List<OnboardingStep> =
  listOf(
    OnboardingStep.CustomStep(
      id = STEP_PC_FOLDER,
      eyebrow = strings.eyebrowStorage,
      title = strings.pcFolderTitle,
      subtitle = strings.pcFolderSubtitle,
    ) {
      PcFolderStepBody(
        state = state,
        answers = answers,
        onUpdateAnswers = ::updateAnswers,
        onBrowseFolder = onBrowseFolder,
        onSaveFolder = onSaveFolder,
      )
    },
    OnboardingStep.CustomStep(
      id = STEP_PC_CONNECT,
      eyebrow = strings.eyebrowConnect,
      title = strings.pcConnectTitle,
      subtitle = strings.pcConnectSubtitle,
    ) {
      PcConnectStepBody(
        state = state,
        copiedLanAddress = copiedLanAddress,
        onCopyLanAddress = onCopyLanAddress,
        onDecidePair = onDecidePair,
      )
    },
  )

private fun readyStep(state: PhoneBackupOnboardingState, strings: OnboardingStrings): OnboardingStep.ReadyStep {
  if (state.isDesktop) {
    val folderDisplay =
      state.vaultFolderPath?.let { path ->
        val free = state.vaultFreeSpaceBytes ?: folderFreeSpaceBytes(path)
        if (free != null) "$path (${formatByteSize(free)} free)" else path
      } ?: "Default server folder"
    val lanDisplay = state.localLanAddress ?: "Listening on port ${ServerConfig.DEFAULT_PORT}"
    val phoneDisplay =
      state.desktopPairing.lastPairedPhoneName?.let { "Paired with $it" } ?: "Ready to pair from your phone anytime"
    return OnboardingStep.ReadyStep(
      id = STEP_READY,
      eyebrow = strings.eyebrowReady,
      title = strings.pcReadyTitle,
      subtitle = strings.pcReadySubtitle,
      primaryActionLabel = strings.ctaOpen,
      summaryItems =
        listOf(
          OnboardingSummaryHighlight("Photo folder", folderDisplay, OnboardingIcons.Check),
          OnboardingSummaryHighlight("Wi-Fi address", lanDisplay, OnboardingIcons.Sparkle),
          OnboardingSummaryHighlight("Phone pairing", phoneDisplay, OnboardingIcons.Shield),
          OnboardingSummaryHighlight(
            "Included",
            "Library viewer, Wi-Fi photo uploads, and USB/ADB folder backups",
            OnboardingIcons.Sparkle,
          ),
        ),
    )
  }

  val summary = buildList {
    add(
      OnboardingSummaryHighlight(
        "Paired PC",
        if (state.isPaired) "${state.pairedServerName} (${state.pairedServerAddress})"
        else "Not paired yet (pair anytime in Settings)",
        OnboardingIcons.Shield,
      )
    )
    if (state.isPaired) {
      val checkText =
        when {
          state.liveCheck.isDone -> "Connected and ready"
          state.liveCheck.isRunning -> "Checking in background"
          state.liveCheck.hasError -> "Could not reach PC yet"
          else -> "Not checked yet"
        }
      add(OnboardingSummaryHighlight("Connection check", checkText, OnboardingIcons.Check))
    }
    if (state.permissions.notificationsNeeded) {
      add(
        OnboardingSummaryHighlight(
          "Notifications",
          if (state.permissions.notificationsGranted) "Allowed" else "Off (turn on in Settings)",
          OnboardingIcons.Play,
        )
      )
    }
    if (state.permissions.localNetworkNeeded) {
      add(
        OnboardingSummaryHighlight(
          "Local network",
          if (state.permissions.localNetworkGranted) "Allowed" else "Off (add PC by address)",
          OnboardingIcons.Sparkle,
        )
      )
    }
    add(
      OnboardingSummaryHighlight(
        "How to back up",
        "Share photos from your gallery or tap Pick photos on the Share tab.",
        OnboardingIcons.Sparkle,
      )
    )
  }

  return OnboardingStep.ReadyStep(
    id = STEP_READY,
    eyebrow = strings.eyebrowReady,
    title = if (state.isPaired) strings.phoneReadyPaired else strings.phoneReadyUnpaired,
    subtitle = strings.readySubtitle,
    primaryActionLabel = if (state.isPaired) strings.ctaStart else strings.ctaOpen,
    summaryItems = summary,
  )
}
