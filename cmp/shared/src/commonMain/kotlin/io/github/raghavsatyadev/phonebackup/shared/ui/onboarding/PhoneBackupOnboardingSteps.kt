package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import io.github.raghavsatyadev.appkit.onboarding.OnboardingFeature
import io.github.raghavsatyadev.appkit.onboarding.OnboardingIcons
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.OnboardingTask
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
  icons: OnboardingFeatureIcons,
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
  add(featuresStep(state.isDesktop, strings, icons))
  if (state.isDesktop) {
    addAll(pcSteps(state, strings, copiedLanAddress, onBrowseFolder, onSaveFolder, onCopyLanAddress, onDecidePair))
  } else {
    addAll(phoneSteps(state, strings, onStartPair, onCancelPair, onStartLiveCheck, onRetryLiveCheck))
  }
  add(readyStep(state, strings))
}

private fun featuresStep(
  isDesktop: Boolean,
  strings: OnboardingStrings,
  icons: OnboardingFeatureIcons,
): OnboardingStep.WalkthroughStep =
  OnboardingStep.WalkthroughStep(
    id = STEP_FEATURES,
    eyebrow = strings.eyebrowSetup,
    title = if (isDesktop) strings.pcFeaturesTitle else strings.phoneFeaturesTitle,
    subtitle = if (isDesktop) strings.pcFeaturesSubtitle else strings.phoneFeaturesSubtitle,
    features =
      if (isDesktop) {
        listOf(
          OnboardingFeature(strings.pcFeatReceiveTitle, strings.pcFeatReceiveDesc, icons.phone),
          OnboardingFeature(strings.pcFeatBackupTitle, strings.pcFeatBackupDesc, icons.folder),
          OnboardingFeature(strings.pcFeatLibraryTitle, strings.pcFeatLibraryDesc, icons.library),
        )
      } else {
        listOf(
          OnboardingFeature(strings.phoneFeatBackupTitle, strings.phoneFeatBackupDesc, icons.pc),
          OnboardingFeature(strings.phoneFeatLibraryTitle, strings.phoneFeatLibraryDesc, icons.library),
          OnboardingFeature(strings.phoneFeatRestoreTitle, strings.phoneFeatRestoreDesc, icons.restore),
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

/** Summary rows get a check mark only when that part is really set up. */
private fun summaryRow(label: String, value: String, done: Boolean) =
  OnboardingSummaryHighlight(label, value, OnboardingIcons.Check.takeIf { done })

private fun readyStep(state: PhoneBackupOnboardingState, strings: OnboardingStrings): OnboardingStep.ReadyStep =
  if (state.isDesktop) pcReadyStep(state, strings) else phoneReadyStep(state, strings)

private fun pcReadyStep(state: PhoneBackupOnboardingState, strings: OnboardingStrings): OnboardingStep.ReadyStep {
  val folder = state.vaultFolderPath
  val free = folder?.let { state.vaultFreeSpaceBytes ?: folderFreeSpaceBytes(it) }
  val folderText =
    when {
      folder == null -> strings.sumFolderNone
      free != null -> strings.sumFolderFree(folder, formatByteSize(free))
      else -> folder
    }
  val phone = state.desktopPairing.lastPairedPhoneName
  return OnboardingStep.ReadyStep(
    id = STEP_READY,
    eyebrow = strings.eyebrowReady,
    title = strings.pcReadyTitle,
    subtitle = strings.pcReadySubtitle,
    primaryActionLabel = strings.ctaOpen,
    summaryItems =
      listOf(
        summaryRow(strings.sumFolder, folderText, done = folder != null),
        summaryRow(
          strings.sumAddress,
          state.localLanAddress ?: strings.sumAddressNone,
          done = state.localLanAddress != null,
        ),
        summaryRow(strings.sumPhone, phone ?: strings.sumPhoneNone, done = phone != null),
      ),
  )
}

private fun phoneReadyStep(state: PhoneBackupOnboardingState, strings: OnboardingStrings): OnboardingStep.ReadyStep {
  val check = state.liveCheck
  val permissions = state.permissions
  val summary = buildList {
    val pcText =
      if (state.isPaired) state.pairedServerName ?: state.pairedServerAddress.orEmpty() else strings.sumNotPaired
    add(summaryRow(strings.sumPc, pcText, done = state.isPaired))
    if (state.isPaired) {
      val checkText =
        when {
          check.isDone -> strings.sumCheckOk
          check.isRunning -> strings.sumCheckRunning
          check.hasError -> strings.sumCheckFailed
          else -> strings.sumCheckNone
        }
      add(summaryRow(strings.sumCheck, checkText, done = check.isDone))
    }
    if (permissions.localNetworkNeeded) {
      val granted = permissions.localNetworkGranted
      add(summaryRow(strings.sumLan, if (granted) strings.permAllowed else strings.sumOff, done = granted))
    }
    if (permissions.notificationsNeeded) {
      val granted = permissions.notificationsGranted
      add(summaryRow(strings.sumNotif, if (granted) strings.permAllowed else strings.sumOff, done = granted))
    }
    if (state.isPaired) add(summaryRow(strings.sumHow, strings.sumHowValue, done = false))
  }

  return OnboardingStep.ReadyStep(
    id = STEP_READY,
    eyebrow = strings.eyebrowReady,
    title = if (state.isPaired) strings.phoneReadyPaired else strings.phoneReadyUnpaired,
    subtitle = if (state.isPaired) strings.readySubtitle else strings.phoneReadyUnpairedSubtitle,
    primaryActionLabel = if (state.isPaired) strings.ctaStart else strings.ctaOpen,
    summaryItems = summary,
  )
}
