@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowLabels
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowScaffold
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.phonebackup.shared.DeviceInfo
import io.github.raghavsatyadev.phonebackup.shared.data.NetworkServers
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.UploadClient
import io.github.raghavsatyadev.phonebackup.shared.data.UploadException
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.localLanServerAddress
import io.github.raghavsatyadev.phonebackup.shared.ui.rememberCopyToClipboard
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggleButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

object OnboardingRole {
  const val PHONE_BACKUP = "phone_backup"
  const val PC_SERVER = "pc_server"
  const val RESTORE = "restore"
}

/** Outcome of the restore branch's token check against the paired PC. */
enum class VaultCheck {
  Idle,
  Checking,
  Verified,
  Rejected,
  Unreachable,
}

/** Platform permission hooks supplied by Android (`MainActivity`); desktop uses the ready default. */
@Immutable
data class OnboardingPermissions(
  val notificationsGranted: Boolean = true,
  val localNetworkGranted: Boolean = true,
  val onRequestNotifications: () -> Unit = {},
  val onRequestLocalNetwork: () -> Unit = {},
)

/** Live snapshot rendered by the stateless [PhoneBackupOnboardingContent]. */
@Immutable
data class PhoneBackupOnboardingState(
  val isDesktop: Boolean = false,
  val defaultRole: String = if (isDesktop) OnboardingRole.PC_SERVER else OnboardingRole.PHONE_BACKUP,
  val initialCategories: Set<String> = setOf("photos"),
  val wifiOnlyBackup: Boolean = true,
  val pairedServerName: String? = null,
  val pairedServerAddress: String? = null,
  val localLanAddress: String? = null,
  val discoveredCount: Int = 0,
  val firstDiscoveredName: String? = null,
  val firstDiscoveredAddress: String? = null,
  val vaultFolderPath: String? = null,
  val vaultCheck: VaultCheck = VaultCheck.Idle,
  val permissions: OnboardingPermissions = OnboardingPermissions(),
) {
  val isPaired: Boolean
    get() = !pairedServerAddress.isNullOrBlank()
}

@Composable
fun PhoneBackupOnboardingRoute(
  isDesktop: Boolean,
  permissions: OnboardingPermissions = OnboardingPermissions(),
  onOpenServers: () -> Unit,
  onPairDiscovered: (address: String, name: String) -> Unit,
  onEditActiveServer: (localId: String?) -> Unit,
  onFinished: (role: String) -> Unit,
) {
  val settings = koinInject<SettingsStore>()
  val network = koinInject<NetworkServers>()
  val deviceInfo = koinInject<DeviceInfo>()
  val uploads = koinInject<UploadClient>()
  val servers by settings.servers.collectAsStateWithLifecycle()
  val found by network.found.collectAsStateWithLifecycle()
  val savedRole by settings.onboardingRole.collectAsStateWithLifecycle()
  val savedCategories by settings.backupCategories.collectAsStateWithLifecycle()
  val savedWifiOnly by settings.wifiOnlyBackup.collectAsStateWithLifecycle()

  var vaultFolder by rememberSaveable { mutableStateOf<String?>(null) }
  var localLanAddress by remember { mutableStateOf<String?>(null) }
  val copyToClipboard = rememberCopyToClipboard()
  val scope = rememberCoroutineScope()
  val active = servers.active
  // A check belongs to one PC and token, so re-pairing or switching PCs asks again.
  val checkKey = active?.config?.takeIf { it.isComplete }?.hashCode()
  var checkedKey by rememberSaveable { mutableStateOf<Int?>(null) }
  var checkResult by rememberSaveable { mutableStateOf(VaultCheck.Idle) }
  var checking by remember { mutableStateOf(false) }

  LaunchedEffect(isDesktop) {
    if (isDesktop) {
      localLanAddress = withContext(Dispatchers.IO) { localLanServerAddress(ServerConfig.DEFAULT_PORT) }
    }
  }

  LaunchedEffect(active?.config) {
    val cfg = active?.config
    if (isDesktop && cfg != null && cfg.isComplete) {
      runCatching { uploads.folder(cfg) }
        .onSuccess { info -> vaultFolder = info.path }
        .onFailure { if (it is CancellationException) throw it }
    }
  }

  val firstFound = found.firstOrNull()
  val uiState =
    PhoneBackupOnboardingState(
      isDesktop = isDesktop,
      defaultRole = savedRole ?: if (isDesktop) OnboardingRole.PC_SERVER else OnboardingRole.PHONE_BACKUP,
      initialCategories = savedCategories.ifEmpty { setOf("photos") },
      wifiOnlyBackup = savedWifiOnly,
      pairedServerName = active?.takeIf { it.config.isComplete }?.label,
      pairedServerAddress = active?.takeIf { it.config.isComplete }?.address,
      localLanAddress = localLanAddress,
      discoveredCount = found.size,
      firstDiscoveredName = firstFound?.name?.ifBlank { firstFound.address },
      firstDiscoveredAddress = firstFound?.address,
      vaultFolderPath = vaultFolder,
      vaultCheck =
        when {
          checking -> VaultCheck.Checking
          checkKey != null && checkKey == checkedKey -> checkResult
          else -> VaultCheck.Idle
        },
      permissions = permissions,
    )

  PhoneBackupOnboardingContent(
    state = uiState,
    onPairOrServers = {
      if (firstFound != null && !uiState.isPaired) {
        onPairDiscovered(firstFound.address, firstFound.name.ifBlank { firstFound.address })
      } else {
        onOpenServers()
      }
    },
    onConfigureVaultFolder = {
      val picker = deviceInfo.pickFolder
      val cfg = active?.config
      if (picker != null && cfg != null && cfg.isComplete) {
        scope.launch {
          val picked = picker(vaultFolder.orEmpty())
          if (!picked.isNullOrBlank()) {
            runCatching { uploads.setFolder(cfg, picked) }
              .onSuccess { info -> vaultFolder = info.path }
              .onFailure { if (it is CancellationException) throw it }
          }
        }
      } else {
        onEditActiveServer(active?.localId)
      }
    },
    onCopyAddress = copyToClipboard,
    onVerifyVault = {
      val cfg = active?.config
      if (cfg != null && cfg.isComplete && !checking) {
        checking = true
        scope.launch {
          try {
            uploads.folder(cfg)
            checkResult = VaultCheck.Verified
            checkedKey = cfg.hashCode()
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            val refused = e is UploadException && (e.message?.startsWith("HTTP 401") == true)
            checkResult = if (refused) VaultCheck.Rejected else VaultCheck.Unreachable
            checkedKey = cfg.hashCode()
          } finally {
            checking = false
          }
        }
      }
    },
    onComplete = { role, categories, wifiOnly ->
      settings.completeOnboarding(role = role, categories = categories, wifiOnly = wifiOnly)
      onFinished(role)
    },
    onSkip = {
      val fallbackRole = savedRole ?: uiState.defaultRole
      settings.completeOnboarding(role = fallbackRole, categories = savedCategories, wifiOnly = savedWifiOnly)
      onFinished(fallbackRole)
    },
  )
}

/** Stateless adaptive branching onboarding screen for PhoneBackup (Android & Desktop). */
@Composable
fun PhoneBackupOnboardingContent(
  state: PhoneBackupOnboardingState,
  onPairOrServers: () -> Unit,
  onConfigureVaultFolder: () -> Unit,
  onComplete: (role: String, categories: Set<String>, wifiOnly: Boolean) -> Unit,
  onSkip: () -> Unit,
  modifier: Modifier = Modifier,
  onCopyAddress: (String) -> Boolean = { false },
  onVerifyVault: () -> Unit = {},
) {
  // Saveable: the "Find PC" detour leaves the guide and comes back.
  var wifiOnly by rememberSaveable(state.wifiOnlyBackup) { mutableStateOf(state.wifiOnlyBackup) }
  var copiedLanAddress by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(copiedLanAddress) {
    if (copiedLanAddress) {
      delay(2_000L)
      copiedLanAddress = false
    }
  }

  val initialAnswers =
    remember(state.defaultRole, state.initialCategories) {
      OnboardingAnswers()
        .withOption(STEP_ROLE, state.defaultRole)
        .withOptions(STEP_SCOPE, state.initialCategories)
    }

  val flowState =
    rememberOnboardingFlowState(
      initialAnswers = initialAnswers,
      onComplete = { answers ->
        val role = answers.selectedOption(STEP_ROLE) ?: state.defaultRole
        val scopes = answers.selectedOptions(STEP_SCOPE).ifEmpty { setOf("photos") }
        onComplete(role, scopes, wifiOnly)
      },
    ) { answers ->
      buildPhoneBackupSteps(
        answers = answers,
        state = state,
        wifiOnly = wifiOnly,
        copiedLanAddress = copiedLanAddress,
        onToggleWifiOnly = { wifiOnly = it },
        onVerifyVault = onVerifyVault,
        onCopyLanAddress = { address -> if (onCopyAddress(address)) copiedLanAddress = true },
        onPairOrServers = onPairOrServers,
        onConfigureVaultFolder = onConfigureVaultFolder,
      )
    }

  OnboardingFlowScaffold(
    state = flowState,
    modifier = modifier,
    labels = OnboardingFlowLabels(skip = "Skip for now"),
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
          discoveredCount = 1,
          firstDiscoveredName = "Living Room PC",
          firstDiscoveredAddress = "192.168.1.20",
        ),
      onPairOrServers = {},
      onConfigureVaultFolder = {},
      onComplete = { _, _, _ -> },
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
          pairedServerName = "Living Room PC",
          pairedServerAddress = "192.168.1.20",
        ),
      onPairOrServers = {},
      onConfigureVaultFolder = {},
      onComplete = { _, _, _ -> },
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
          pairedServerName = "Workstation",
          pairedServerAddress = "127.0.0.1",
          localLanAddress = "192.168.1.42:9877",
          vaultFolderPath = "D:\\PhoneBackup\\Vault",
        ),
      onPairOrServers = {},
      onConfigureVaultFolder = {},
      onComplete = { _, _, _ -> },
      onSkip = {},
    )
  }
}
