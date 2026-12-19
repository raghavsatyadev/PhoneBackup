@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowLabels
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowScaffold
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.phonebackup.shared.DeviceInfo
import io.github.raghavsatyadev.phonebackup.shared.data.FoundServer
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryClient
import io.github.raghavsatyadev.phonebackup.shared.data.NetworkServers
import io.github.raghavsatyadev.phonebackup.shared.data.PairClient
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.UploadClient
import io.github.raghavsatyadev.phonebackup.shared.data.UploadException
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_library_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_ping_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_refused
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_folder_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_skip
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.folderFreeSpaceBytes
import io.github.raghavsatyadev.phonebackup.shared.ui.localLanServerAddress
import io.github.raghavsatyadev.phonebackup.shared.ui.rememberCopyToClipboard
import io.github.raghavsatyadev.phonebackup.shared.ui.servers.savePaired
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggleButton
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun PhoneBackupOnboardingRoute(
  isDesktop: Boolean,
  permissions: OnboardingPermissions = OnboardingPermissions(),
  desktopPairing: DesktopPairingHost = DesktopPairingHost(),
  onFinished: () -> Unit,
) {
  val settings = koinInject<SettingsStore>()
  val network = koinInject<NetworkServers>()
  val deviceInfo = koinInject<DeviceInfo>()
  val uploads = koinInject<UploadClient>()
  val gallery = koinInject<GalleryClient>()
  val pairClient = koinInject<PairClient>()
  val servers by settings.servers.collectAsStateWithLifecycle()
  val found by network.found.collectAsStateWithLifecycle()

  var vaultFolder by rememberSaveable { mutableStateOf<String?>(null) }
  var vaultFreeBytes by rememberSaveable { mutableStateOf<Long?>(null) }
  var folderStatus by remember { mutableStateOf<FolderEditStatus>(FolderEditStatus.Idle) }
  var localLanAddress by remember { mutableStateOf<String?>(null) }
  var pairSession by remember { mutableStateOf<PhonePairSession>(PhonePairSession.Idle) }
  var pairJob by remember { mutableStateOf<Job?>(null) }
  var liveCheck by remember { mutableStateOf(LiveCheckState()) }
  var checkJob by remember { mutableStateOf<Job?>(null) }

  val copyToClipboard = rememberCopyToClipboard()
  val scope = rememberCoroutineScope()
  val active = servers.active?.takeIf { it.config.isComplete }

  LaunchedEffect(isDesktop) {
    if (isDesktop) {
      while (true) {
        localLanAddress = withContext(Dispatchers.IO) { localLanServerAddress(ServerConfig.DEFAULT_PORT) }
        delay(5.seconds)
      }
    }
  }

  LaunchedEffect(active?.config) {
    val cfg = active?.config
    if (isDesktop && cfg != null) {
      runCatching { uploads.folder(cfg) }
        .onSuccess { info ->
          vaultFolder = info.path
          vaultFreeBytes = withContext(Dispatchers.IO) { folderFreeSpaceBytes(info.path) }
        }
        .onFailure { if (it is CancellationException) throw it }
    }
  }

  fun startPair(address: String, name: String) {
    val cleanAddress = address.trim()
    if (cleanAddress.isEmpty()) return
    val displayName = name.trim().ifBlank { cleanAddress }
    pairJob?.cancel()
    pairSession = PhonePairSession.Asking(displayName, cleanAddress)
    pairJob =
      scope.launch {
        val ticket =
          try {
            pairClient.request(cleanAddress, deviceInfo.name)
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            pairSession = PhonePairSession.Failed(displayName, cleanAddress, refused = e is UploadException)
            return@launch
          }
        pairSession = PhonePairSession.Waiting(displayName, cleanAddress, ticket.code)
        val deadline = TimeSource.Monotonic.markNow() + ticket.expiresIn.seconds + 5.seconds
        var failures = 0
        while (deadline.hasNotPassedNow()) {
          delay(1500.milliseconds)
          val status =
            try {
              pairClient.status(cleanAddress, ticket.secret).also { failures = 0 }
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              if (++failures >= 5) {
                pairSession = PhonePairSession.Failed(displayName, cleanAddress, refused = e is UploadException)
                return@launch
              }
              continue
            }
          when (status.status) {
            "pending" -> Unit
            "allowed" -> {
              val label = status.host.ifBlank { displayName }
              settings.update { savePaired(it, cleanAddress, label, status.serverId, status.token) }
              pairSession = PhonePairSession.Idle
              return@launch
            }
            "denied" -> {
              pairSession = PhonePairSession.Denied(displayName, cleanAddress)
              return@launch
            }
            else -> {
              pairSession = PhonePairSession.Expired(displayName, cleanAddress)
              return@launch
            }
          }
        }
        pairSession = PhonePairSession.Expired(displayName, cleanAddress)
      }
  }

  fun runLiveCheck(force: Boolean) {
    val cfg = active?.config ?: return
    val hash = cfg.hashCode()
    if (!force && liveCheck.configHash == hash && (liveCheck.isRunning || liveCheck.isDone)) return
    checkJob?.cancel()
    liveCheck =
      LiveCheckState(
        configHash = hash,
        pingStatus = OnboardingSetupStatus.InProgress,
        libraryStatus = OnboardingSetupStatus.Pending,
      )
    checkJob =
      scope.launch {
        try {
          uploads.ping(cfg)
          liveCheck =
            liveCheck.copy(
              pingStatus = OnboardingSetupStatus.Completed,
              libraryStatus = OnboardingSetupStatus.InProgress,
            )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          liveCheck =
            liveCheck.copy(
              pingStatus = OnboardingSetupStatus.NeedsAttention(checkFailure(e, Res.string.onb_check_ping_failed)),
              libraryStatus = OnboardingSetupStatus.Pending,
            )
          return@launch
        }

        try {
          uploads.folder(cfg)
          val photos = gallery.photos(cfg)
          liveCheck =
            liveCheck.copy(
              libraryStatus = OnboardingSetupStatus.Completed,
              photoCount = photos.size,
            )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          liveCheck =
            liveCheck.copy(
              libraryStatus = OnboardingSetupStatus.NeedsAttention(checkFailure(e, Res.string.onb_check_library_failed)),
            )
        }
      }
  }

  fun saveFolderPath(path: String) {
    val cfg = active?.config ?: return
    val clean = path.trim()
    if (clean.isEmpty()) return
    folderStatus = FolderEditStatus.Saving
    scope.launch {
      try {
        val info = uploads.setFolder(cfg, clean)
        vaultFolder = info.path
        vaultFreeBytes = withContext(Dispatchers.IO) { folderFreeSpaceBytes(info.path) }
        folderStatus = FolderEditStatus.Saved(info.path)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        folderStatus = FolderEditStatus.Failed(getString(Res.string.onb_pc_folder_failed))
      }
    }
  }

  val uiState =
    PhoneBackupOnboardingState(
      isDesktop = isDesktop,
      pairedServerId = active?.serverId.orEmpty(),
      pairedServerName = active?.label,
      pairedServerAddress = active?.address,
      localLanAddress = localLanAddress,
      foundServers = found,
      pairSession = pairSession,
      liveCheck = if (liveCheck.configHash == active?.config?.hashCode()) liveCheck else LiveCheckState(),
      vaultFolderPath = vaultFolder,
      vaultFreeSpaceBytes = vaultFreeBytes,
      folderStatus = folderStatus,
      permissions = permissions,
      desktopPairing = desktopPairing,
    )

  PhoneBackupOnboardingContent(
    state = uiState,
    onStartPair = ::startPair,
    onCancelPair = {
      pairJob?.cancel()
      pairSession = PhonePairSession.Idle
    },
    onStartLiveCheck = { runLiveCheck(force = false) },
    onRetryLiveCheck = { runLiveCheck(force = true) },
    onBrowseFolder = {
      val picker = deviceInfo.pickFolder ?: return@PhoneBackupOnboardingContent
      scope.launch {
        val picked = picker(vaultFolder.orEmpty())
        if (!picked.isNullOrBlank()) saveFolderPath(picked)
      }
    },
    onSaveFolder = ::saveFolderPath,
    onCopyAddress = copyToClipboard,
    onDecidePair = desktopPairing.onDecidePair,
    onComplete = {
      permissions.onLocalNetworkAnswered()
      settings.completeOnboarding()
      onFinished()
    },
    onSkip = {
      permissions.onLocalNetworkAnswered()
      settings.completeOnboarding()
      onFinished()
    },
  )
}

/** Stateless onboarding screen for PhoneBackup (Android & Desktop). */
@Composable
fun PhoneBackupOnboardingContent(
  state: PhoneBackupOnboardingState,
  onStartPair: (address: String, name: String) -> Unit,
  onCancelPair: () -> Unit,
  onStartLiveCheck: () -> Unit,
  onRetryLiveCheck: () -> Unit,
  onBrowseFolder: () -> Unit,
  onSaveFolder: (String) -> Unit,
  onDecidePair: (id: String, allow: Boolean) -> Unit,
  onComplete: () -> Unit,
  onSkip: () -> Unit,
  modifier: Modifier = Modifier,
  onCopyAddress: (String) -> Boolean = { false },
) {
  var copiedLanAddress by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(copiedLanAddress) {
    if (copiedLanAddress) {
      delay(2_000L)
      copiedLanAddress = false
    }
  }

  val pcLabel = state.pairedServerName ?: state.pairedServerAddress ?: "your PC"
  val strings =
    rememberOnboardingStrings(
      pcLabel = pcLabel,
      photoCount = state.liveCheck.photoCount,
      pcAddress = state.pairedServerAddress.orEmpty(),
    )

  val icons = rememberFeatureIcons()

  val flowState =
    rememberOnboardingFlowState(onComplete = { onComplete() }) {
      buildPhoneBackupSteps(
        state = state,
        strings = strings,
        icons = icons,
        copiedLanAddress = copiedLanAddress,
        onStartPair = onStartPair,
        onCancelPair = onCancelPair,
        onStartLiveCheck = onStartLiveCheck,
        onRetryLiveCheck = onRetryLiveCheck,
        onBrowseFolder = onBrowseFolder,
        onSaveFolder = onSaveFolder,
        onCopyLanAddress = { address -> if (onCopyAddress(address)) copiedLanAddress = true },
        onDecidePair = onDecidePair,
      )
    }

  OnboardingFlowScaffold(
    state = flowState,
    modifier = modifier,
    labels = OnboardingFlowLabels(skip = stringResource(Res.string.onb_skip)),
    onSkip = onSkip,
    topBarTrailing = { ThemeToggleButton() },
  )
}

@Preview(name = "Onboarding Phone - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun PhoneBackupOnboardingPhoneLightPreview() {
  PreviewTheme(dark = false) {
    PhoneBackupOnboardingContent(
      state =
        PhoneBackupOnboardingState(
          isDesktop = false,
          foundServers = listOf(FoundServer("srv-1", "Living Room PC", listOf("192.168.1.20"), 9877)),
          permissions = OnboardingPermissions(notificationsNeeded = true, notificationsGranted = false),
        ),
      onStartPair = { _, _ -> },
      onCancelPair = {},
      onStartLiveCheck = {},
      onRetryLiveCheck = {},
      onBrowseFolder = {},
      onSaveFolder = {},
      onDecidePair = { _, _ -> },
      onComplete = {},
      onSkip = {},
    )
  }
}

@Preview(
  name = "Onboarding Phone - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhoneBackupOnboardingPhoneDarkPreview() {
  PreviewTheme(dark = true) {
    PhoneBackupOnboardingContent(
      state =
        PhoneBackupOnboardingState(
          isDesktop = false,
          pairedServerId = "srv-1",
          pairedServerName = "Living Room PC",
          pairedServerAddress = "192.168.1.20",
        ),
      onStartPair = { _, _ -> },
      onCancelPair = {},
      onStartLiveCheck = {},
      onRetryLiveCheck = {},
      onBrowseFolder = {},
      onSaveFolder = {},
      onDecidePair = { _, _ -> },
      onComplete = {},
      onSkip = {},
    )
  }
}

@Preview(name = "Onboarding Desktop - Light", showBackground = true, widthDp = 960, heightDp = 640)
@Composable
private fun PhoneBackupOnboardingDesktopLightPreview() {
  PreviewTheme(dark = false) {
    PhoneBackupOnboardingContent(
      state =
        PhoneBackupOnboardingState(
          isDesktop = true,
          pairedServerName = "This PC",
          pairedServerAddress = "127.0.0.1:9877",
          localLanAddress = "192.168.1.42:9877",
          vaultFolderPath = "D:\\PhoneBackup\\Photos",
          vaultFreeSpaceBytes = 248L * 1024 * 1024 * 1024,
        ),
      onStartPair = { _, _ -> },
      onCancelPair = {},
      onStartLiveCheck = {},
      onRetryLiveCheck = {},
      onBrowseFolder = {},
      onSaveFolder = {},
      onDecidePair = { _, _ -> },
      onComplete = {},
      onSkip = {},
    )
  }
}

@Preview(
  name = "Onboarding Desktop - Dark",
  showBackground = true,
  widthDp = 960,
  heightDp = 640,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhoneBackupOnboardingDesktopDarkPreview() {
  PreviewTheme(dark = true) {
    PhoneBackupOnboardingContent(
      state =
        PhoneBackupOnboardingState(
          isDesktop = true,
          pairedServerName = "This PC",
          pairedServerAddress = "127.0.0.1:9877",
          localLanAddress = "192.168.1.42:9877",
          vaultFolderPath = "D:\\PhoneBackup\\Photos",
          vaultFreeSpaceBytes = 248L * 1024 * 1024 * 1024,
        ),
      onStartPair = { _, _ -> },
      onCancelPair = {},
      onStartLiveCheck = {},
      onRetryLiveCheck = {},
      onBrowseFolder = {},
      onSaveFolder = {},
      onDecidePair = { _, _ -> },
      onComplete = {},
      onSkip = {},
    )
  }
}

/** A 401 means the PC dropped this pairing; anything else gets the plain [fallback] text. */
private suspend fun checkFailure(e: Exception, fallback: StringResource): String =
  getString(if (e is UploadException && "401" in e.message.orEmpty()) Res.string.onb_check_refused else fallback)
