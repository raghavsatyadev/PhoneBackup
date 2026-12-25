@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.phonebackup.shared.backup.data.AdbDevice
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.phonebackup.shared.nav.transferContainerKey
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggleButton
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the Backup tab opens: the phone folder browser, a backup's detail screen, and settings. */
class BackupNav(
  val onBrowsePhone: (String) -> Unit,
  val onOpenTransfer: (String) -> Unit,
  val onOpenSettings: () -> Unit = {},
)

@Composable
fun BackupRoute(viewModel: BackupViewModel, nav: BackupNav) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(viewModel, lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.watchDevices() } }
  LaunchedEffect(viewModel) {
    viewModel.messages.collect { msg ->
      val text = getString(msg.text, msg.detail)
      snackbar.showSnackbar(text)
    }
  }
  BackupContent(
    state = state,
    canBrowse = viewModel.canBrowse,
    canImport = viewModel.canImport,
    onEvent = viewModel::onEvent,
    onBrowsePhone = nav.onBrowsePhone,
    onOpenTransfer = nav.onOpenTransfer,
    onOpenSettings = nav.onOpenSettings,
    snackbar = snackbar,
  )
}

/** The card buttons, sent to [BackupViewModel] (the detail screen uses the same ones). */
@Composable
fun rememberTransferActions(onEvent: (BackupEvent) -> Unit): TransferActions =
  remember(onEvent) {
    TransferActions(
      onPause = { onEvent(BackupEvent.Pause(it)) },
      onResume = { onEvent(BackupEvent.Resume(it)) },
      onCancel = { onEvent(BackupEvent.Cancel(it)) },
      onRetry = { onEvent(BackupEvent.RetryFailed(it)) },
    )
  }

/** Stateless Backup screen: focused hero card, collapsible rules, transfers list, and dialogs. */
@Composable
fun BackupContent(
  state: BackupUiState,
  canBrowse: Boolean,
  canImport: Boolean,
  onEvent: (BackupEvent) -> Unit,
  onBrowsePhone: (String) -> Unit,
  onOpenTransfer: (String) -> Unit,
  modifier: Modifier = Modifier,
  onOpenSettings: () -> Unit = {},
  snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
  val actions = rememberConfirmingActions(rememberTransferActions(onEvent))
  var showRules by rememberSaveable { mutableStateOf(!state.canStart) }
  Scaffold(
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = { Text(stringResource(Res.string.backup_title)) },
        actions = {
          if (canImport) {
            TextButton(onClick = { onEvent(BackupEvent.ImportStatusFile) }, shapes = ButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_history), null, Modifier.size(ButtonDefaults.IconSize))
              Spacer(Modifier.width(ButtonDefaults.IconSpacing))
              Text(stringResource(Res.string.backup_import))
            }
          }
          ThemeToggleButton()
          IconTooltip(stringResource(Res.string.action_settings)) {
            IconButton(
              onClick = onOpenSettings,
              shapes = IconButtonDefaults.shapes(),
              modifier = Modifier.padding(end = 4.dp),
            ) {
              Icon(painterResource(Res.drawable.ic_settings), stringResource(Res.string.action_settings))
            }
          }
        },
      )
    },
    snackbarHost = { SnackbarHost(snackbar) },
  ) { padding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
      if (maxWidth >= 840.dp) {
        // Wide window: hero + collapsible rules on the left, live/recent transfers on the right.
        Row(
          Modifier.widthIn(max = 1360.dp).fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          LazyColumn(Modifier.weight(1f), contentPadding = LIST_PADDING, verticalArrangement = SPACING) {
            setup(state, showRules, onToggleRules = { showRules = !showRules }, canBrowse, onBrowsePhone, onEvent)
          }
          LazyColumn(Modifier.weight(1f), contentPadding = LIST_PADDING, verticalArrangement = SPACING) {
            transfers(state.transfers, actions, onOpenTransfer)
          }
        }
      } else {
        LazyColumn(
          Modifier.widthIn(max = 720.dp).fillMaxSize(),
          contentPadding = LIST_PADDING,
          verticalArrangement = SPACING,
        ) {
          setup(state, showRules, onToggleRules = { showRules = !showRules }, canBrowse, onBrowsePhone, onEvent)
          transfers(state.transfers, actions, onOpenTransfer)
        }
      }
    }
  }
  if (state.wifiOpen) WifiDialog(state, onEvent)
  state.mismatch?.let { MismatchDialog(it, onEvent) }
}

private fun previewBackupState(
  connected: Boolean = true,
  wifiOpen: Boolean = false,
  mismatch: DeviceMismatch? = null,
): BackupUiState =
  if (!connected) {
    BackupUiState(connected = false, devicesLoaded = true)
  } else {
    BackupUiState(
      connected = true,
      devices =
        persistentListOf(
          AdbDevice("R5CX109ABCD", state = "device", model = "Galaxy S25 Ultra", transport = "usb"),
          AdbDevice("192.168.1.42:5555", state = "device", model = "Pixel 9 Pro", transport = "wifi"),
        ),
      devicesLoaded = true,
      selectedSerial = "R5CX109ABCD",
      sources = persistentListOf(QuickSource.Dcim.path, QuickSource.Pictures.path),
      filter = FilterPreset.Photos.patterns,
      destination = "D:\\PhoneBackup\\GalaxyS25",
      destinationNote = Res.string.backup_folder_ready,
      detected = previewCompletedTransfer().copy(status = Transfer.STATUS_PAUSED, doneFiles = 190, totalFiles = 312),
      transfers = persistentListOf(previewRunningTransfer(), previewCompletedTransfer()),
      wifiOpen = wifiOpen,
      wifiAddress = if (wifiOpen) "192.168.1.42:5555" else "",
      wifiError = if (wifiOpen) "Connection refused (10061)" else null,
      mismatch = mismatch,
    )
  }

@Preview(name = "Backup Wide - Light", showBackground = true, widthDp = 1200, heightDp = 820)
@Composable
private fun BackupWideLightPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(
  name = "Backup Wide - Dark",
  showBackground = true,
  widthDp = 1200,
  heightDp = 820,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun BackupWideDarkPreview() {
  PreviewTheme(dark = true) {
    BackupContent(
      state = previewBackupState(),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Backup Compact", showBackground = true, widthDp = 760, heightDp = 900)
@Composable
private fun BackupCompactPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Backup Offline Empty", showBackground = true, widthDp = 1100, heightDp = 760)
@Composable
private fun BackupOfflineEmptyPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(connected = false),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Wi-Fi Connect Dialog", showBackground = true, widthDp = 640, heightDp = 560)
@Composable
private fun BackupWifiDialogPreview() {
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(wifiOpen = true),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

@Preview(name = "Device Mismatch Dialog", showBackground = true, widthDp = 640, heightDp = 560)
@Composable
private fun BackupMismatchDialogPreview() {
  val mismatch = DeviceMismatch(previewCompletedTransfer(), "Pixel 9 Pro", "R5CX109ABCD", "Galaxy S25 Ultra")
  PreviewTheme(dark = false) {
    BackupContent(
      state = previewBackupState(mismatch = mismatch),
      canBrowse = true,
      canImport = true,
      onEvent = {},
      onBrowsePhone = {},
      onOpenTransfer = {},
    )
  }
}

private val LIST_PADDING = PaddingValues(16.dp)
private val SPACING = Arrangement.spacedBy(12.dp)

private fun LazyListScope.setup(
  state: BackupUiState,
  showRules: Boolean,
  onToggleRules: () -> Unit,
  canBrowse: Boolean,
  onBrowsePhone: (String) -> Unit,
  onEvent: (BackupEvent) -> Unit,
) {
  item(key = "hero", contentType = "hero") { BackupHeroCard(state, onEvent) }
  if (!state.connected) item(key = "offline", contentType = "banner") { OfflineBanner() }
  item(key = "rules-toggle", contentType = "toggle") {
    RulesToggleRow(state = state, showRules = showRules, onToggleRules = onToggleRules)
  }
  if (showRules) {
    item(key = "device", contentType = "card") { DeviceCard(state, onEvent) }
    item(key = "sources", contentType = "card") { SourcesCard(state, onEvent, onBrowsePhone) }
    item(key = "filter", contentType = "card") { FilterCard(state, onEvent) }
    item(key = "destination", contentType = "card") { DestinationCard(state, canBrowse, onEvent) }
  }
}

@Composable
private fun RulesToggleRow(state: BackupUiState, showRules: Boolean, onToggleRules: () -> Unit) {
  val stateDesc = stringResource(if (showRules) Res.string.state_expanded else Res.string.state_collapsed)
  val chevronRotation by
    animateFloatAsState(
      targetValue = if (showRules) 90f else 0f,
      animationSpec = AppMotion.effectsOrSnap(animationsEnabled(), fast = true),
      label = "rulesChevron",
    )
  Surface(
    onClick = onToggleRules,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = Modifier.fillMaxWidth().semantics { stateDescription = stateDesc },
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        painterResource(Res.drawable.ic_folder),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text =
            stringResource(if (showRules) Res.string.backup_rules_hide else Res.string.backup_rules_configure),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Medium,
        )
        Text(
          text =
            pluralStringResource(
              Res.plurals.backup_rules_summary,
              state.sources.size,
              state.sources.size,
              state.destination.ifBlank { stringResource(Res.string.backup_no_destination) },
            ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        painterResource(Res.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp).rotate(chevronRotation),
      )
    }
  }
}

private fun LazyListScope.transfers(list: List<Transfer>, actions: TransferActions, onOpenTransfer: (String) -> Unit) {
  item(key = "transfers-title", contentType = "title") {
    Text(stringResource(Res.string.backup_transfers_title), style = MaterialTheme.typography.titleMedium)
  }
  if (list.isEmpty()) {
    item(key = "transfers-empty", contentType = "hint") { EmptyTransfersCard() }
  }
  items(list, key = { it.id }, contentType = { "transfer" }) { transfer ->
    // The card (shapes.large, 24.dp like the default card corner) grows into its detail screen.
    TransferCard(
      transfer,
      actions,
      onOpen = { onOpenTransfer(transfer.id) },
      modifier = Modifier.animateItem().sharedContainer(transferContainerKey(transfer.id)),
    )
  }
}

@Composable
private fun EmptyTransfersCard() {
  val scheme = MaterialTheme.colorScheme
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = scheme.surfaceContainerLow,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
      ) {
        Icon(
          painterResource(Res.drawable.ic_history),
          contentDescription = null,
          modifier = Modifier.padding(10.dp).size(22.dp),
        )
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          stringResource(Res.string.backup_transfers_empty),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = scheme.onSurface,
        )
        Text(
          stringResource(Res.string.backup_transfers_empty_hint),
          style = MaterialTheme.typography.bodySmall,
          color = scheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun OfflineBanner() {
  ListItem(
    leadingContent = { Icon(painterResource(Res.drawable.ic_error), null) },
    headlineContent = { Text(stringResource(Res.string.backup_offline_title)) },
    supportingContent = { Text(stringResource(Res.string.backup_offline_body)) },
    colors =
      ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        headlineColor = MaterialTheme.colorScheme.onErrorContainer,
        supportingColor = MaterialTheme.colorScheme.onErrorContainer,
        leadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
      ),
    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large),
  )
}
