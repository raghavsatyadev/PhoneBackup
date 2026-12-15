@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggleButton
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberHideOnScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.phonebackup.shared.data.TransferPhase
import io.github.raghavsatyadev.phonebackup.shared.data.TransferProgress
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.app_title
import io.github.raghavsatyadev.phonebackup.shared.resources.copying_photos
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_chevron_right
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_sell
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.msg_upload_done
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewShareQueueState
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShareRoute(viewModel: ShareViewModel, onPickPhotos: () -> Unit, onOpenSettings: () -> Unit) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  val haptics = LocalHapticFeedback.current
  LaunchedEffect(viewModel) {
    viewModel.messages.collect {
      val ok = it.text == Res.string.msg_upload_done
      haptics.performHapticFeedback(if (ok) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
      snackbar.showSnackbar(getString(it.text, it.arg))
    }
  }
  ShareContent(
    state = state,
    onEvent = viewModel::onEvent,
    onPickPhotos = onPickPhotos,
    onOpenSettings = onOpenSettings,
    snackbar = snackbar,
  )
}

/** Stateless Share screen: setup banner, album/tag form, photo grid, upload bar, and date picker. */
@Composable
fun ShareContent(
  state: ShareUiState,
  onEvent: (ShareEvent) -> Unit,
  onPickPhotos: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
  // The top bar slides away while scrolling so the photos get the screen.
  val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
  val bars = rememberHideOnScroll()
  var showOrganize by rememberSaveable { mutableStateOf(false) }
  Scaffold(
    modifier = modifier.imePadding().nestedScroll(bars.connection).nestedScroll(scroll.nestedScrollConnection),
    topBar = {
      TopAppBar(
        scrollBehavior = scroll,
        title = { Text(stringResource(Res.string.app_title)) },
        actions = {
          if (state.showPcPicker) PcPicker(state, onEvent, onOpenSettings)
          ThemeToggleButton()
          IconTooltip(stringResource(Res.string.action_settings)) {
            IconButton(onClick = onOpenSettings, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_settings), stringResource(Res.string.action_settings))
            }
          }
        },
      )
    },
    snackbarHost = { SnackbarHost(snackbar) },
    // Only while copying or uploading when photos are scrolled off-screen.
    bottomBar = { if (state.photos.isNotEmpty()) UploadProgressBar(state) },
  ) { padding ->
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 150.dp),
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
        ShareHeroCard(
          state = state,
          onEvent = onEvent,
          onPickPhotos = onPickPhotos,
          onOpenSettings = onOpenSettings,
        )
      }
      if (state.photos.isNotEmpty()) {
        item(key = "organize", span = { GridItemSpan(maxLineSpan) }) {
          OrganizeToggleSection(
            state = state,
            expanded = showOrganize,
            onToggle = { showOrganize = !showOrganize },
            onEvent = onEvent,
            onPickPhotos = onPickPhotos,
          )
        }
        items(state.photos, key = { it.id }) { photo ->
          PhotoTile(
            photo = photo,
            progress = if (photo.status == UploadStatus.Uploading) state.currentProgress else 0f,
            onEditDate = { onEvent(ShareEvent.EditDate(DateTarget.One(photo.id))) },
            onRemove = { onEvent(ShareEvent.RemovePhoto(photo.id)) },
            modifier = Modifier.animateItem(),
          )
        }
      }
    }
  }
  val target = state.dateTarget
  if (target != null) {
    val initial =
      when (target) {
        is DateTarget.One -> state.photos.firstOrNull { it.id == target.id }?.takenAt
        DateTarget.All -> state.photos.firstOrNull { !it.isFinished }?.takenAt
      }
    if (initial != null) {
      DateTimeDialog(
        initial = initial,
        onDismiss = { onEvent(ShareEvent.DismissDateEdit) },
        onConfirm = { onEvent(ShareEvent.DateChosen(it)) },
      )
    }
  }
}

@Preview(name = "Empty Setup Needed - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareEmptySetupLightPreview() {
  PreviewTheme(dark = false) { ShareContent(state = ShareUiState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {}) }
}

@Preview(
  name = "Empty Setup Needed - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ShareEmptySetupDarkPreview() {
  PreviewTheme(dark = true) { ShareContent(state = ShareUiState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {}) }
}

@Preview(name = "Copying Shared Photos", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareCopyingPreview() {
  PreviewTheme(dark = false) {
    ShareContent(
      state = ShareUiState(serverConfigured = true, copying = TransferProgress(TransferPhase.Copying, done = 3, total = 8)),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
    )
  }
}

@Preview(name = "Uploading Queue - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareUploadingLightPreview() {
  PreviewTheme(dark = false) {
    ShareContent(state = previewShareQueueState(isUploading = true), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
  }
}

@Preview(
  name = "Uploading Queue - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ShareUploadingDarkPreview() {
  PreviewTheme(dark = true) {
    ShareContent(state = previewShareQueueState(isUploading = true), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
  }
}

@Preview(name = "All Done", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareAllDonePreview() {
  PreviewTheme(dark = false) {
    ShareContent(
      state = previewShareQueueState(isUploading = false, allDone = true),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
    )
  }
}

@Composable
private fun OrganizeToggleSection(
  state: ShareUiState,
  expanded: Boolean,
  onToggle: () -> Unit,
  onEvent: (ShareEvent) -> Unit,
  onPickPhotos: () -> Unit,
) {
  val summary =
    buildList {
        if (state.album.isNotBlank()) add("Album: ${state.album}")
        if (state.tags.isNotEmpty()) add("${state.tags.size} tag(s)")
      }
      .joinToString(" · ")
      .ifBlank { "Optional album, tags & date" }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      onClick = onToggle,
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          painterResource(Res.drawable.ic_sell),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Organize photos",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          painterResource(Res.drawable.ic_chevron_right),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    AnimatedVisibility(visible = expanded) {
      GroupForm(state, onEvent, onPickPhotos)
    }
  }
}

@Composable
internal fun CopyingProgress(copy: TransferProgress, modifier: Modifier = Modifier) {
  Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(stringResource(Res.string.copying_photos, copy.done, copy.total), style = MaterialTheme.typography.bodyLarge)
    if (copy.total == 0) {
      LinearWavyProgressIndicator(Modifier.fillMaxWidth())
    } else {
      LinearWavyProgressIndicator(progress = { copy.fraction }, modifier = Modifier.fillMaxWidth())
    }
  }
}
