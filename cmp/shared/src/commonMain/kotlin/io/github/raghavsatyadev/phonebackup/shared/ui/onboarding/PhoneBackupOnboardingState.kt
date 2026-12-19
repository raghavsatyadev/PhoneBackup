package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.runtime.Immutable
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.phonebackup.shared.data.FoundServer

/** Platform permission hooks supplied by Android (`MainActivity`); desktop uses the ready default. */
@Immutable
data class OnboardingPermissions(
  val notificationsNeeded: Boolean = false,
  val notificationsGranted: Boolean = true,
  val notificationsDenied: Boolean = false,
  val localNetworkNeeded: Boolean = false,
  val localNetworkGranted: Boolean = true,
  val localNetworkDenied: Boolean = false,
  val onRequestNotifications: () -> Unit = {},
  val onRequestLocalNetwork: () -> Unit = {},
  val onLocalNetworkAnswered: () -> Unit = {},
  val onOpenAppSettings: () -> Unit = {},
)

/** Pending pairing request shown inline during PC onboarding. */
@Immutable
data class PairRequestInfo(
  val id: String,
  val name: String,
  val code: String,
  val ip: String,
)

/** Desktop pairing requests and decisions bridged from `desktopApp` into shared onboarding. */
@Immutable
data class DesktopPairingHost(
  val pendingRequests: List<PairRequestInfo> = emptyList(),
  val lastPairedPhoneName: String? = null,
  val onDecidePair: (id: String, allow: Boolean) -> Unit = { _, _ -> },
)

/** State of the in-flow phone pairing attempt. */
@Immutable
sealed interface PhonePairSession {
  data object Idle : PhonePairSession

  data class Asking(val name: String, val address: String) : PhonePairSession

  data class Waiting(val name: String, val address: String, val code: String) : PhonePairSession

  data class Denied(val name: String, val address: String) : PhonePairSession

  data class Expired(val name: String, val address: String) : PhonePairSession

  /** [refused] means the PC answered but turned the request down; otherwise it could not be reached. */
  data class Failed(val name: String, val address: String, val refused: Boolean) : PhonePairSession
}

/** Live connection and library verification state for the phone TaskStep. */
@Immutable
data class LiveCheckState(
  val configHash: Int? = null,
  val pingStatus: OnboardingSetupStatus = OnboardingSetupStatus.Pending,
  val libraryStatus: OnboardingSetupStatus = OnboardingSetupStatus.Pending,
  val photoCount: Int? = null,
) {
  val isRunning: Boolean
    get() = pingStatus is OnboardingSetupStatus.InProgress || libraryStatus is OnboardingSetupStatus.InProgress

  val isDone: Boolean
    get() = pingStatus is OnboardingSetupStatus.Completed && libraryStatus is OnboardingSetupStatus.Completed

  val hasError: Boolean
    get() = pingStatus is OnboardingSetupStatus.NeedsAttention || libraryStatus is OnboardingSetupStatus.NeedsAttention
}

/** Live status of saving the PC backup folder inside onboarding. */
@Immutable
sealed interface FolderEditStatus {
  data object Idle : FolderEditStatus

  data object Saving : FolderEditStatus

  data class Saved(val path: String) : FolderEditStatus

  data class Failed(val message: String) : FolderEditStatus
}

/** Live snapshot rendered by the stateless [PhoneBackupOnboardingContent]. */
@Immutable
data class PhoneBackupOnboardingState(
  val isDesktop: Boolean = false,
  val pairedServerId: String = "",
  val pairedServerName: String? = null,
  val pairedServerAddress: String? = null,
  val localLanAddress: String? = null,
  val foundServers: List<FoundServer> = emptyList(),
  val pairSession: PhonePairSession = PhonePairSession.Idle,
  val liveCheck: LiveCheckState = LiveCheckState(),
  val vaultFolderPath: String? = null,
  val vaultFreeSpaceBytes: Long? = null,
  val folderStatus: FolderEditStatus = FolderEditStatus.Idle,
  val permissions: OnboardingPermissions = OnboardingPermissions(),
  val desktopPairing: DesktopPairingHost = DesktopPairingHost(),
) {
  val isPaired: Boolean
    get() = !pairedServerAddress.isNullOrBlank()
}
