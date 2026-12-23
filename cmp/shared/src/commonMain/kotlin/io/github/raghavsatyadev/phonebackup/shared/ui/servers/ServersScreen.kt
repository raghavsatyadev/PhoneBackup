@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.servers

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsSettingsSection
import io.github.raghavsatyadev.phonebackup.shared.data.FoundServer
import io.github.raghavsatyadev.phonebackup.shared.nav.NEW_SERVER_CONTAINER_KEY
import io.github.raghavsatyadev.phonebackup.shared.nav.NewServerCorner
import io.github.raghavsatyadev.phonebackup.shared.nav.serverContainerKey
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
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
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleMode
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleModeEntryContent
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.LuminousContactSheetHero
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.LuminousPulseStrip
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import kotlinx.collections.immutable.persistentListOf
import org.koin.compose.koinInject
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeSwitchRow
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_dark
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_light
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
    diagnostics = if (DiagnosticsManager.currentConfig() != null) ({ DiagnosticsSettingsSection() }) else null,
  )
}

/** Stateless PC list screen showing discovered and saved servers plus an optional sample-mode entry. */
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
  /** Null hides "Check for updates" (builds that don't update themselves). */
  onCheckForUpdates: (() -> Unit)? = null,
  /** Opens the adaptive setup guide again from Settings. */
  onReplayOnboarding: (() -> Unit)? = null,
  /** Local crash logs and bug reports; null in previews. */
  diagnostics: (@Composable () -> Unit)? = null,
) {
  // U9: rememberSaveable keeps the delete confirmation dialog open across rotation.
  var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
  val pendingDelete = pendingDeleteId?.let { id -> state.saved.firstOrNull { it.localId == id } }
  pendingDelete?.let { row ->
    AlertDialog(
      onDismissRequest = { pendingDeleteId = null },
      title = { Text(stringResource(Res.string.servers_remove_title, row.label)) },
      text = { Text(stringResource(Res.string.servers_remove_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            pendingDeleteId = null
            onEvent(ServersEvent.Remove(row.localId))
          },
        ) {
          Text(stringResource(Res.string.action_remove), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteId = null }) {
          Text(stringResource(Res.string.action_cancel))
        }
      },
    )
  }
  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(Res.string.servers_title)) },
        navigationIcon = {
          val backLabel = stringResource(Res.string.action_back)
          IconTooltip(backLabel) {
            IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_arrow_back), backLabel)
            }
          }
        },
      )
    },
    floatingActionButton = {
      val addLabel = stringResource(Res.string.action_add_by_address)
      ExtendedFloatingActionButton(
        // Its own label, so TalkBack names the button, not just "Button", whatever the text does.
        modifier =
          Modifier.sharedContainer(NEW_SERVER_CONTAINER_KEY, cardCorner = NewServerCorner).semantics {
            contentDescription = addLabel
          },
        // Pinned so the form it opens morphs from this exact corner (see NewServerCorner).
        shape = RoundedCornerShape(NewServerCorner),
        onClick = onAdd,
        icon = { Icon(painterResource(Res.drawable.ic_add), null) },
        text = { Text(addLabel) },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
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
      if (showSampleEntry) item { SampleModeEntryContent(onStartSample) }
      item(key = "header-appearance") { Header(stringResource(Res.string.servers_appearance)) }
      item(key = "theme-switch") {
        ExpressiveThemeSwitchRow(
          themeMode,
          onThemeMode,
          // The row adds its own 16 dp side margin on top of the list's; widen it to match the other cards.
          modifier =
            Modifier.layout { measurable, constraints ->
              val extra = 32.dp.roundToPx()
              val placeable = measurable.measure(constraints.offset(horizontal = extra))
              layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
            },
          lightLabel = stringResource(Res.string.theme_light),
          darkLabel = stringResource(Res.string.theme_dark),
        )
      }
      if (onReplayOnboarding != null) {
        item(key = "replay-onboarding") {
          Card(
            onClick = onReplayOnboarding,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          ) {
            ListItem(
              headlineContent = { Text(stringResource(Res.string.servers_rerun_guide)) },
              supportingContent = { Text(stringResource(Res.string.servers_rerun_guide_subtitle)) },
              leadingContent = { Icon(painterResource(Res.drawable.ic_play), null, tint = MaterialTheme.colorScheme.primary) },
              colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
            )
          }
        }
      }
      diagnostics?.let { section ->
        // The section draws its own title.
        item(key = "diagnostics") { Box(Modifier.padding(top = 12.dp)) { section() } }
      }
      item(key = "about") { AboutSection(onCheckForUpdates = onCheckForUpdates) }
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
          FoundRow(FoundServer("srv-1", "Living Room PC", listOf("192.168.1.20"), 9877), "pc-1", paired = true),
          FoundRow(FoundServer("srv-4", "Studio-Desktop", listOf("192.168.1.62"), 9877), null, paired = false),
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

@Preview(name = "Searching & Empty", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ServersSearchingEmptyPreview() {
  PreviewTheme(dark = false) {
    ServersContent(
      state = ServersUiState(canSearch = true),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = true,
    )
  }
}

@Preview(name = "Desktop Mode", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun ServersDesktopPreview() {
  PreviewTheme(dark = false) {
    ServersContent(
      state = previewServersState(canSearch = false),
      onEvent = {},
      onBack = {},
      onAdd = {},
      onEdit = {},
      onPair = { _, _ -> },
      showSampleEntry = false,
    )
  }
}

@Composable
private fun Header(text: String) {
  Text(
    text,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
  )
}

@Composable
private fun Hint(text: String) {
  Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Searching() {
  LuminousContactSheetHero(
    active = true,
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    androidx.compose.foundation.layout.Column(
      Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(Res.drawable.ic_computer), null, tint = MaterialTheme.colorScheme.primary)
        androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(stringResource(Res.string.servers_searching), style = MaterialTheme.typography.titleSmall)
          Hint(stringResource(Res.string.servers_none_found))
        }
      }
      LuminousPulseStrip(active = true)
    }
  }
}

@Composable
private fun FoundCard(row: FoundRow, onPair: () -> Unit) {
  Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
    ListItem(
      headlineContent = { Text(row.server.name.ifBlank { row.server.address }) },
      supportingContent = {
        val status = if (row.paired) Res.string.servers_paired else Res.string.servers_needs_pairing
        Text(row.server.address + " · " + stringResource(status))
      },
      leadingContent = { Icon(painterResource(Res.drawable.ic_computer), null) },
      trailingContent = {
        if (!row.paired) {
          FilledTonalButton(onClick = onPair, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.action_pair))
          }
        }
      },
      colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    )
  }
}

@Composable
private fun SavedCard(row: SavedRow, onSelect: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit, onPair: () -> Unit) {
  val c = MaterialTheme.colorScheme
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = if (row.active) c.secondaryContainer else c.surfaceContainer),
    modifier = Modifier.fillMaxWidth().sharedContainer(serverContainerKey(row.localId)),
  ) {
    ListItem(
      modifier = Modifier.selectable(selected = row.active, enabled = row.paired, role = Role.RadioButton, onClick = onSelect),
      headlineContent = { Text(row.label) },
      supportingContent = {
        val status =
          when {
            !row.paired -> stringResource(Res.string.servers_needs_pairing)
            row.active -> stringResource(Res.string.servers_active)
            else -> row.address
          }
        Text(status)
      },
      leadingContent = { RadioButton(selected = row.active, onClick = null, enabled = row.paired) },
      trailingContent = {
        Row {
          if (!row.paired) {
            FilledTonalButton(onClick = onPair, shapes = ButtonDefaults.shapes()) {
              Text(stringResource(Res.string.action_pair))
            }
          }
          val editLabel = stringResource(Res.string.action_edit)
          IconTooltip(editLabel) {
            IconButton(onClick = onEdit, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_edit), editLabel)
            }
          }
          val removeLabel = stringResource(Res.string.action_remove)
          IconTooltip(removeLabel) {
            IconButton(onClick = onRemove, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_delete), removeLabel)
            }
          }
        }
      },
      colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    )
  }
}
