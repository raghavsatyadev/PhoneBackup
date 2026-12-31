@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.servers

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsSettingsSection
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyRadio
import io.github.raghavsatyadev.appkit.energy.EnergyRow
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.EnergyThemeSwitchRow
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.phonebackup.shared.data.FoundServer
import io.github.raghavsatyadev.phonebackup.shared.nav.NEW_SERVER_CONTAINER_KEY
import io.github.raghavsatyadev.phonebackup.shared.nav.NewServerCorner
import io.github.raghavsatyadev.phonebackup.shared.nav.serverContainerKey
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_add_by_address
import io.github.raghavsatyadev.phonebackup.shared.resources.action_back
import io.github.raghavsatyadev.phonebackup.shared.resources.action_cancel
import io.github.raghavsatyadev.phonebackup.shared.resources.action_edit
import io.github.raghavsatyadev.phonebackup.shared.resources.action_pair
import io.github.raghavsatyadev.phonebackup.shared.resources.action_remove
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_add
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_arrow_back
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_computer
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_delete
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_edit
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_play
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_active
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_appearance
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_found
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_needs_pairing
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_none_found
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_none_saved
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_paired
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_remove_body
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_remove_title
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_rerun_guide
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_rerun_guide_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_saved
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_searching
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_title
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_dark
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_light
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleMode
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleModeEntryContent
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.LuminousContactSheetHero
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.LuminousPulseStrip
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun ServersRoute(
  viewModel: ServersViewModel,
  onBack: () -> Unit,
  onAdd: () -> Unit,
  onEdit: (localId: String) -> Unit,
  onPair: (address: String, name: String) -> Unit,
  onReplayOnboarding: (() -> Unit)? = null,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val sample = koinInject<SampleMode>()
  val updater = koinInject<AppUpdates>()
  val theme by viewModel.themeMode.collectAsStateWithLifecycle()
  ServersContent(
    state = state,
    onEvent = viewModel::onEvent,
    onBack = onBack,
    onAdd = onAdd,
    onEdit = onEdit,
    onPair = onPair,
    showSampleEntry = sample.available && !sample.active,
    onStartSample = sample::start,
    themeMode = theme,
    onThemeMode = viewModel::pickTheme,
    onCheckForUpdates = if (updater.isEnabled) ({ updater.check(manual = true) }) else null,
    onReplayOnboarding = onReplayOnboarding,
    diagnostics =
      if (DiagnosticsManager.currentConfig() != null) ({ DiagnosticsSettingsSection() }) else null,
  )
}

/**
 * Stateless Borealis PC list & settings screen showing discovered/saved servers and preferences.
 */
@Composable
fun ServersContent(
  state: ServersUiState,
  onEvent: (ServersEvent) -> Unit,
  onBack: () -> Unit,
  onAdd: () -> Unit,
  onEdit: (localId: String) -> Unit,
  onPair: (address: String, name: String) -> Unit,
  modifier: Modifier = Modifier,
  showSampleEntry: Boolean = false,
  onStartSample: () -> Unit = {},
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeMode: (AppThemeMode) -> Unit = {},
  onCheckForUpdates: (() -> Unit)? = null,
  onReplayOnboarding: (() -> Unit)? = null,
  diagnostics: (@Composable () -> Unit)? = null,
) {
  var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
  val pendingDelete = pendingDeleteId?.let { id -> state.saved.firstOrNull { it.localId == id } }
  pendingDelete?.let { row ->
    EnergyDialog(
      onDismissRequest = { pendingDeleteId = null },
      title = { Text(stringResource(Res.string.servers_remove_title, row.label)) },
      text = { Text(stringResource(Res.string.servers_remove_body)) },
      confirmButton = {
        EnergyButton(
          onClick = {
            pendingDeleteId = null
            onEvent(ServersEvent.Remove(row.localId))
          },
          hue = EnergyHue.Coral,
        ) {
          Text(stringResource(Res.string.action_remove))
        }
      },
      dismissButton = {
        EnergyGhostButton(onClick = { pendingDeleteId = null }) {
          Text(stringResource(Res.string.action_cancel))
        }
      },
    )
  }
  EnergyScaffold(
    modifier = modifier,
    topBar = {
      Row(
        modifier =
          Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val backLabel = stringResource(Res.string.action_back)
        IconTooltip(backLabel) {
          EnergyIconButton(onClick = onBack, hue = EnergyHue.Aqua) {
            Icon(painterResource(Res.drawable.ic_arrow_back), backLabel)
          }
        }
        Text(
          stringResource(Res.string.servers_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
    },
  ) { padding ->
    Box(Modifier.fillMaxSize()) {
      StageLight(hue = { EnergyHue.Aqua }, gain = { 0.28f })
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (state.canSearch) {
          item { Header(stringResource(Res.string.servers_found)) }
          if (state.found.isEmpty()) item { Searching() }
          items(state.found, key = { "found-" + it.server.serverId }) { row ->
            FoundCard(row, onPair = { onPair(row.server.address, row.server.name) })
          }
        }
        item { Header(stringResource(Res.string.servers_saved)) }
        if (state.saved.isEmpty()) {
          item { Hint(stringResource(Res.string.servers_none_saved)) }
        }
        items(state.saved, key = { "saved-" + it.localId }) { row ->
          SavedCard(
            row = row,
            onSelect = { onEvent(ServersEvent.Activate(row.localId)) },
            onEdit = { onEdit(row.localId) },
            onRemove = { pendingDeleteId = row.localId },
            onPair = { onPair(row.address, row.label) },
          )
        }
        item(key = "add-by-address") {
          val addLabel = stringResource(Res.string.action_add_by_address)
          EnergySecondaryButton(
            modifier =
              Modifier.fillMaxWidth()
                .padding(top = 4.dp)
                .sharedContainer(NEW_SERVER_CONTAINER_KEY, cardCorner = NewServerCorner),
            onClick = onAdd,
          ) {
            Icon(painterResource(Res.drawable.ic_add), null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(addLabel)
          }
        }
        if (showSampleEntry) item { SampleModeEntryContent(onStartSample) }
        item(key = "header-appearance") { Header(stringResource(Res.string.servers_appearance)) }
        item(key = "theme-switch") {
          GlassPanel(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            EnergyThemeSwitchRow(
              mode = themeMode,
              onModeChange = onThemeMode,
              title = stringResource(Res.string.servers_appearance),
              lightLabel = stringResource(Res.string.theme_light),
              darkLabel = stringResource(Res.string.theme_dark),
            )
          }
        }
        if (onReplayOnboarding != null) {
          item(key = "replay-onboarding") {
            GlassPanel(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
              EnergyRow(
                title = stringResource(Res.string.servers_rerun_guide),
                subtitle = stringResource(Res.string.servers_rerun_guide_subtitle),
                leading = {
                  Icon(
                    painterResource(Res.drawable.ic_play),
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                },
                onClick = onReplayOnboarding,
              )
            }
          }
        }
        diagnostics?.let { section ->
          item(key = "diagnostics") { Box(Modifier.padding(top = 8.dp)) { section() } }
        }
        item(key = "about") { AboutSection(onCheckForUpdates = onCheckForUpdates) }
      }
    }
  }
}

private fun previewServersState(canSearch: Boolean = true): ServersUiState =
  ServersUiState(
    saved =
      persistentListOf(
        SavedRow("pc-1", "Living Room PC", "192.168.1.20", paired = true, active = true),
        SavedRow("pc-2", "Workstation", "192.168.1.35", paired = true, active = false),
        SavedRow("pc-3", "Media Server", "192.168.1.48:9878", paired = false, active = false),
      ),
    found =
      if (canSearch) {
        persistentListOf(
          FoundRow(
            FoundServer("srv-1", "Living Room PC", listOf("192.168.1.20"), 9877),
            "pc-1",
            paired = true,
          ),
          FoundRow(
            FoundServer("srv-4", "Studio-Desktop", listOf("192.168.1.62"), 9877),
            null,
            paired = false,
          ),
        )
      } else {
        persistentListOf()
      },
    canSearch = canSearch,
  )

@Preview(name = "Servers - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ServersLightPreview() {
  PreviewTheme(dark = false) {
    ServersContent(
      state = previewServersState(),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = true,
    )
  }
}

@Preview(
  name = "Servers - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ServersDarkPreview() {
  PreviewTheme(dark = true) {
    ServersContent(
      state = previewServersState(),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = true,
    )
  }
}

@Composable
private fun Header(text: String) {
  EnergySectionHeader(
    title = text,
    hue = EnergyHue.Aqua,
    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
  )
}

@Composable
private fun Hint(text: String) {
  Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun Searching() {
  LuminousContactSheetHero(
    active = true,
    hue = EnergyHue.Aqua,
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          painterResource(Res.drawable.ic_computer),
          null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            stringResource(Res.string.servers_searching),
            style = MaterialTheme.typography.titleSmall,
          )
          Hint(stringResource(Res.string.servers_none_found))
        }
      }
      LuminousPulseStrip(active = true, hue = EnergyHue.Aqua)
    }
  }
}

@Composable
private fun FoundCard(row: FoundRow, onPair: () -> Unit) {
  val status = if (row.paired) Res.string.servers_paired else Res.string.servers_needs_pairing
  GlassPanel(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        painterResource(Res.drawable.ic_computer),
        null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          row.server.name.ifBlank { row.server.address },
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          row.server.address + " · " + stringResource(status),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!row.paired) {
        EnergySecondaryButton(onClick = onPair) { Text(stringResource(Res.string.action_pair)) }
      }
    }
  }
}

@Composable
private fun SavedCard(
  row: SavedRow,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onRemove: () -> Unit,
  onPair: () -> Unit,
) {
  GlassPanel(
    shape = MaterialTheme.shapes.large,
    hue = if (row.active) EnergyHue.Emerald else null,
    glow = { if (row.active) 0.50f else 0f },
    modifier = Modifier.fillMaxWidth().sharedContainer(serverContainerKey(row.localId)),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .selectable(
            selected = row.active,
            enabled = row.paired,
            role = Role.RadioButton,
            onClick = onSelect,
          )
          .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      EnergyRadio(
        selected = row.active,
        onClick = onSelect,
        enabled = row.paired,
        hue = EnergyHue.Emerald,
      )
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(row.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
        val status =
          when {
            !row.paired -> stringResource(Res.string.servers_needs_pairing)
            row.active -> stringResource(Res.string.servers_active)
            else -> row.address
          }
        Text(
          status,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (!row.paired) {
          EnergySecondaryButton(onClick = onPair) { Text(stringResource(Res.string.action_pair)) }
        }
        val editLabel = stringResource(Res.string.action_edit)
        IconTooltip(editLabel) {
          EnergyIconButton(onClick = onEdit, hue = EnergyHue.Aqua) {
            Icon(painterResource(Res.drawable.ic_edit), editLabel)
          }
        }
        val removeLabel = stringResource(Res.string.action_remove)
        IconTooltip(removeLabel) {
          EnergyIconButton(onClick = onRemove, hue = EnergyHue.Coral) {
            Icon(painterResource(Res.drawable.ic_delete), removeLabel)
          }
        }
      }
    }
  }
}
