@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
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
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyCometPill
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergySnackbarHost
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.FlyToTargetHost
import io.github.raghavsatyadev.appkit.motion.rememberFlyToTargetState
import io.github.raghavsatyadev.phonebackup.shared.data.TransferPhase
import io.github.raghavsatyadev.phonebackup.shared.data.TransferProgress
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewShareQueueState
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggleButton
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberHideOnScroll
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShareRoute(viewModel: ShareViewModel, onPickPhotos: () -> Unit, onOpenSettings: () -> Unit) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  val haptics = LocalHapticFeedback.current
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(viewModel, lifecycle) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.watchConnection() }
  }
  LaunchedEffect(viewModel) {
    viewModel.messages.collect {
      val ok = it.text == Res.string.msg_upload_done
      haptics.performHapticFeedback(
        if (ok) HapticFeedbackType.Confirm else HapticFeedbackType.Reject
      )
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

/**
 * Stateless Borealis Share screen: StageLight, hero sync ring, organize glass, photo grid, and
 * upload bar.
 */
@Composable
fun ShareContent(
  state: ShareUiState,
  onEvent: (ShareEvent) -> Unit,
  onPickPhotos: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
  val bars = rememberHideOnScroll()
  val gridState = rememberLazyGridState()
  val showBottomProgress by remember { derivedStateOf { gridState.firstVisibleItemIndex > 0 } }
  var showOrganize by rememberSaveable { mutableStateOf(false) }
  val flyState = rememberFlyToTargetState()
  var seenFinishedIds by remember {
    mutableStateOf(state.photos.filter { it.isFinished }.map { it.id }.toSet())
  }
  var inFlightIds by remember { mutableStateOf(emptySet<String>()) }

  LaunchedEffect(state.photos) {
    val currentFinished = state.photos.filter { it.isFinished }
    val newlyFinished = currentFinished.filter { it.id !in seenFinishedIds }
    val finishedIdSet = currentFinished.map { it.id }.toSet()
    seenFinishedIds = finishedIdSet
    if (inFlightIds.isNotEmpty()) {
      inFlightIds = inFlightIds.intersect(finishedIdSet)
    }
    newlyFinished.forEach { photo ->
      inFlightIds = inFlightIds + photo.id
      flyState.launch(
        sourceKey = photoFlySourceKey(photo.id),
        targetKey = ALBUM_FLY_TARGET_KEY,
        maxDurationMillis = 480,
        onLand = { inFlightIds = inFlightIds - photo.id },
      ) {
        FlyingPhotoToken(photo = photo)
      }
    }
  }

  val actualFinished = state.photos.count { it.isFinished }
  val activeInFlight = inFlightIds.count { id -> state.photos.any { it.id == id && it.isFinished } }
  val landedFinishedCount = (actualFinished - activeInFlight).coerceAtLeast(0)
  val allDone = state.photos.isNotEmpty() && state.photos.all { it.isFinished }
  val stageHue =
    when {
      allDone -> EnergyHue.Emerald
      state.photos.any { it.status == UploadStatus.Failed } -> EnergyHue.Coral
      else -> EnergyHue.Aqua
    }

  FlyToTargetHost(state = flyState, modifier = modifier) {
    EnergyScaffold(
      modifier = Modifier.imePadding().nestedScroll(bars.connection),
      topBar = {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(Res.string.app_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
          )
          ThemeToggleButton()
          ShareMenu(state, onEvent, onOpenSettings)
        }
      },
      snackbarHost = { EnergySnackbarHost(snackbar) },
      bottomBar = {
        val motionOn = animationsEnabled()
        val active = state.copying != null || state.isUploading
        var lastActive by remember { mutableStateOf(state) }
        if (active) lastActive = state
        AnimatedVisibility(
          visible = active && state.photos.isNotEmpty() && showBottomProgress,
          enter = if (motionOn) slideInVertically { it } + fadeIn() else EnterTransition.None,
          exit = if (motionOn) slideOutVertically { it } + fadeOut() else ExitTransition.None,
        ) {
          UploadProgressBar(if (active) state else lastActive)
        }
      },
    ) { padding ->
      Box(Modifier.fillMaxSize()) {
        StageLight(hue = { stageHue }, gain = { 0.34f })
        LazyVerticalGrid(
          state = gridState,
          columns = GridCells.Adaptive(minSize = 150.dp),
          modifier = Modifier.fillMaxSize().padding(padding),
          contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 108.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
            ShareHeroCard(
              state = state,
              onEvent = onEvent,
              onPickPhotos = onPickPhotos,
              onOpenSettings = onOpenSettings,
              landedFinishedCount = landedFinishedCount,
              onOpenAlbum = { showOrganize = !showOrganize },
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
                progress =
                  if (photo.status == UploadStatus.Uploading) state.currentProgress else 0f,
                onEditDate = { onEvent(ShareEvent.EditDate(DateTarget.One(photo.id))) },
                onRemove = { onEvent(ShareEvent.RemovePhoto(photo.id)) },
                modifier = Modifier.animateItem(),
              )
            }
          }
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
  PreviewTheme(dark = false) {
    ShareContent(state = ShareUiState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
  }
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
  PreviewTheme(dark = true) {
    ShareContent(state = ShareUiState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
  }
}

@Preview(name = "Copying Shared Photos", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun ShareCopyingPreview() {
  PreviewTheme(dark = false) {
    ShareContent(
      state =
        ShareUiState(
          serverConfigured = true,
          copying = TransferProgress(TransferPhase.Copying, done = 3, total = 8),
        ),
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
    ShareContent(
      state = previewShareQueueState(isUploading = true),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
    )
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
    ShareContent(
      state = previewShareQueueState(isUploading = true),
      onEvent = {},
      onPickPhotos = {},
      onOpenSettings = {},
    )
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
  val parts = buildList {
    if (state.album.isNotBlank()) add(stringResource(Res.string.share_organize_album, state.album))
    if (state.tags.isNotEmpty())
      add(pluralStringResource(Res.plurals.share_organize_tags, state.tags.size, state.tags.size))
  }
  val summary = parts.joinToString(" · ").ifBlank { stringResource(Res.string.share_organize_hint) }
  val stateDesc =
    stringResource(if (expanded) Res.string.state_expanded else Res.string.state_collapsed)
  val chevronRotation by
    animateFloatAsState(
      targetValue = if (expanded) 90f else 0f,
      animationSpec = AppMotion.effectsOrSnap(animationsEnabled(), fast = true),
      label = "organizeChevron",
    )

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    GlassPanel(
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.fillMaxWidth().semantics { stateDescription = stateDesc },
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
            text = stringResource(Res.string.share_organize_title),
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
          modifier = Modifier.size(20.dp).rotate(chevronRotation),
        )
      }
    }
    AnimatedVisibility(visible = expanded) { GroupForm(state, onEvent, onPickPhotos) }
  }
}

@Composable
internal fun CopyingProgress(copy: TransferProgress, modifier: Modifier = Modifier) {
  val motionOn = animationsEnabled()
  Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (copy.total == 0) {
      EnergyCometPill(
        text = stringResource(Res.string.copying_photos, copy.done, copy.total),
        active = motionOn,
        hue = EnergyHue.Aqua,
      )
    } else {
      Text(
        stringResource(Res.string.copying_photos, copy.done, copy.total),
        style = MaterialTheme.typography.bodyMedium,
      )
      val smooth by
        animateFloatAsState(
          targetValue = copy.fraction.coerceIn(0f, 1f),
          animationSpec = AppMotion.effectsOrSnap(motionOn),
          label = "copyProgress",
        )
      EnergyBar(progress = { smooth }, hue = EnergyHue.Aqua, modifier = Modifier.fillMaxWidth())
    }
  }
}
