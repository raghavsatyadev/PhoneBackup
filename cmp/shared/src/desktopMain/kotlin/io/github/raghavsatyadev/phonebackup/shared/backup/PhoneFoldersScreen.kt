@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyCheckbox
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.phonebackup.shared.backup.data.RemoteEntry
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.DelayedLoadingIndicator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PhoneFoldersRoute(
  viewModel: PhoneFoldersViewModel,
  onBack: () -> Unit,
  onAdd: (List<String>) -> Unit,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  PhoneFoldersContent(state, viewModel::onEvent, onBack, onAdd)
}

/**
 * Stateless Borealis phone folder browser: glass folder rows, multi-select checkboxes, and Add CTA.
 */
@Composable
fun PhoneFoldersContent(
  state: PhoneFoldersUiState,
  onEvent: (PhoneFoldersEvent) -> Unit,
  onBack: () -> Unit,
  onAdd: (List<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  EnergyScaffold(
    modifier = modifier,
    topBar = {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconTooltip(stringResource(Res.string.action_back)) {
          EnergyIconButton(onClick = onBack, hue = EnergyHue.Aqua) {
            Icon(
              painterResource(Res.drawable.ic_arrow_back),
              stringResource(Res.string.action_back),
            )
          }
        }
        Column(Modifier.weight(1f)) {
          Text(
            stringResource(Res.string.backup_folders_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            state.path,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
          )
        }
        IconTooltip(stringResource(Res.string.backup_reload)) {
          EnergyIconButton(onClick = { onEvent(PhoneFoldersEvent.Reload) }, hue = EnergyHue.Aqua) {
            Icon(painterResource(Res.drawable.ic_refresh), stringResource(Res.string.backup_reload))
          }
        }
      }
    },
    bottomBar = {
      EnergyButton(
        onClick = { onAdd(state.checked.toList()) },
        enabled = state.checked.isNotEmpty(),
        hue = EnergyHue.Aqua,
        modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp),
      ) {
        Text(
          pluralStringResource(
            Res.plurals.backup_add_folders,
            state.checked.size,
            state.checked.size,
          ),
          fontWeight = FontWeight.SemiBold,
        )
      }
    },
  ) { padding ->
    Box(Modifier.fillMaxSize()) {
      StageLight(hue = { EnergyHue.Aqua }, gain = { 0.25f })
      Box(Modifier.fillMaxSize().padding(padding)) {
        when {
          state.loading -> DelayedLoadingIndicator(Modifier.align(Alignment.Center))
          state.error != null ->
            Text(
              stringResource(Res.string.backup_folders_error, state.error),
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
          else -> FolderList(state, onEvent)
        }
      }
    }
  }
}

private fun previewPhoneFoldersState() =
  PhoneFoldersUiState(
    path = "/sdcard/Android/media",
    loading = false,
    entries =
      persistentListOf(
        RemoteEntry("com.whatsapp", "/sdcard/Android/media/com.whatsapp", isDir = true),
        RemoteEntry("DCIM", "/sdcard/Android/media/DCIM", isDir = true),
        RemoteEntry("VoiceNotes", "/sdcard/Android/media/VoiceNotes", isDir = true),
        RemoteEntry(".nomedia", "/sdcard/Android/media/.nomedia", isDir = false, size = 0),
        RemoteEntry("index.json", "/sdcard/Android/media/index.json", isDir = false, size = 1024),
      ),
    checked = persistentSetOf("/sdcard/Android/media/com.whatsapp", "/sdcard/Android/media/DCIM"),
  )

@Preview(name = "Folders - Light", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersLightPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(state = previewPhoneFoldersState(), onEvent = {}, onBack = {}, onAdd = {})
  }
}

@Preview(
  name = "Folders - Dark",
  showBackground = true,
  widthDp = 720,
  heightDp = 640,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhoneFoldersDarkPreview() {
  PreviewTheme(dark = true) {
    PhoneFoldersContent(state = previewPhoneFoldersState(), onEvent = {}, onBack = {}, onAdd = {})
  }
}

@Preview(name = "Loading", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersLoadingPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(
      state = PhoneFoldersUiState(loading = true),
      onEvent = {},
      onBack = {},
      onAdd = {},
    )
  }
}

@Preview(name = "Error", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersErrorPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(
      state = PhoneFoldersUiState(loading = false, error = "device 'R5CX109ABCD' not found"),
      onEvent = {},
      onBack = {},
      onAdd = {},
    )
  }
}

@Preview(name = "Empty", showBackground = true, widthDp = 720, heightDp = 640)
@Composable
private fun PhoneFoldersEmptyPreview() {
  PreviewTheme(dark = false) {
    PhoneFoldersContent(
      state = PhoneFoldersUiState(path = "/sdcard/EmptyFolder", loading = false),
      onEvent = {},
      onBack = {},
      onAdd = {},
    )
  }
}

@Composable
private fun FolderList(state: PhoneFoldersUiState, onEvent: (PhoneFoldersEvent) -> Unit) {
  val folders = state.entries.filter { it.isDir }
  val files = state.entries.size - folders.size
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (state.canGoUp) {
      item(key = "..", contentType = "up") {
        GlassPanel(shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier =
              Modifier.fillMaxWidth().clickable { onEvent(PhoneFoldersEvent.Up) }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(painterResource(Res.drawable.ic_arrow_back), null)
            Text(
              stringResource(Res.string.backup_folder_up),
              style = MaterialTheme.typography.titleSmall,
            )
          }
        }
      }
    }
    items(folders, key = { it.path }, contentType = { "folder" }) { entry ->
      val checked = entry.path in state.checked
      GlassPanel(
        shape = MaterialTheme.shapes.medium,
        hue = if (checked) EnergyHue.Aqua else null,
        glow = { if (checked) 0.35f else 0f },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clickable { onEvent(PhoneFoldersEvent.Open(entry.path)) }
              .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          EnergyCheckbox(
            checked = checked,
            onCheckedChange = { onEvent(PhoneFoldersEvent.Toggle(entry.path)) },
            hue = EnergyHue.Aqua,
          )
          Text(
            entry.name,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
          )
          Icon(
            painterResource(Res.drawable.ic_chevron_right),
            stringResource(Res.string.backup_folder_open),
          )
        }
      }
    }
    if (folders.isEmpty()) {
      item(key = "empty", contentType = "hint") {
        Text(
          stringResource(Res.string.backup_folder_empty),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp),
        )
      }
    }
    if (files > 0) {
      item(key = "files", contentType = "hint") {
        Text(
          pluralStringResource(Res.plurals.backup_folder_files, files, files),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp),
        )
      }
    }
  }
}
