@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.components.OverflowMenu
import io.github.raghavsatyadev.appkit.components.OverflowMenuItem
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIcon
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.nav3.NavTransitions
import io.github.raghavsatyadev.appkit.nav3.rememberPredictiveBack
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.phonebackup.shared.nav.bucketContainerKey
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_back
import io.github.raghavsatyadev.phonebackup.shared.resources.action_more
import io.github.raghavsatyadev.phonebackup.shared.resources.action_refresh
import io.github.raghavsatyadev.phonebackup.shared.resources.action_retry
import io.github.raghavsatyadev.phonebackup.shared.resources.action_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.hide_similar
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_arrow_back
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_burst
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_error
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_photo_library
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_refresh
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.resources.library_empty
import io.github.raghavsatyadev.phonebackup.shared.resources.library_empty_title
import io.github.raghavsatyadev.phonebackup.shared.resources.library_error
import io.github.raghavsatyadev.phonebackup.shared.resources.library_error_title
import io.github.raghavsatyadev.phonebackup.shared.resources.library_not_paired
import io.github.raghavsatyadev.phonebackup.shared.resources.library_not_paired_title
import io.github.raghavsatyadev.phonebackup.shared.resources.library_title
import io.github.raghavsatyadev.phonebackup.shared.resources.no_category
import io.github.raghavsatyadev.phonebackup.shared.resources.share_cta_connect_pc
import io.github.raghavsatyadev.phonebackup.shared.resources.view_albums
import io.github.raghavsatyadev.phonebackup.shared.resources.view_all
import io.github.raghavsatyadev.phonebackup.shared.resources.view_categories
import io.github.raghavsatyadev.phonebackup.shared.resources.view_events
import io.github.raghavsatyadev.phonebackup.shared.resources.view_people
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewLibraryState
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggleButton
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun LibraryRoute(
  viewModel: LibraryViewModel,
  onOpenSettings: () -> Unit,
  onOpenTag: (String) -> Unit = {},
  onOpenPerson: (Long, String) -> Unit = { _, _ -> },
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val onEvent: (LibraryEvent) -> Unit = { event ->
    when (event) {
      is LibraryEvent.OpenTag -> onOpenTag(event.tag)
      is LibraryEvent.OpenPerson -> onOpenPerson(event.id, event.name)
      else -> viewModel.onEvent(event)
    }
  }
  val backState = rememberNavigationEventState(NavigationEventInfo.None)
  NavigationBackHandler(
    state = backState,
    isBackEnabled = state.viewer != null || state.bucket != null,
    onBackCompleted = { onEvent(LibraryEvent.Back) },
  )
  val viewer = state.viewer
  val viewerBack = rememberPredictiveBack(target = viewer, back = null, backState)
  val albumBack =
    rememberPredictiveBack(target = state.bucket, back = null, backState, enabled = viewer == null)
  Box(Modifier.fillMaxSize()) {
    ViewerHost(viewerBack.transition, state, onEvent) {
      LibraryScaffold(
        state = state,
        onEvent = onEvent,
        onOpenSettings = onOpenSettings,
        albumTransition = albumBack.transition,
        albumTransitionSpec = { NavTransitions.hold() },
        modifier = if (viewer != null) Modifier.clearAndSetSemantics {} else Modifier,
      )
    }
  }
}

/**
 * Stateless Borealis Library screen: StageLight, view chips, filter chip, album buckets, and photo
 * grid.
 */
@Composable
fun LibraryContent(
  state: LibraryUiState,
  onEvent: (LibraryEvent) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bucketTransition = updateTransition(state.bucket, label = "bucket")
  LibraryScaffold(
    state = state,
    onEvent = onEvent,
    onOpenSettings = onOpenSettings,
    albumTransition = bucketTransition,
    albumTransitionSpec = { NavTransitions.hold() },
    modifier = modifier,
  )
}

@Preview(name = "All Photos - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryAllLightPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(
  name = "All Photos - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun LibraryAllDarkPreview() {
  PreviewTheme(dark = true) {
    LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(name = "Albums Grid", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryAlbumsPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(
      state = previewLibraryState(view = LibraryView.Albums),
      onEvent = {},
      onOpenSettings = {},
    )
  }
}

@Preview(name = "Inside Album", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryInsideAlbumPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(
      state =
        previewLibraryState(view = LibraryView.Albums, bucket = "Diwali 2026", hideSimilar = false),
      onEvent = {},
      onOpenSettings = {},
    )
  }
}

@Preview(name = "Empty", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryEmptyPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(state = previewLibraryState(empty = true), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(name = "Not paired", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryNotPairedPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(state = LibraryUiState(), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(name = "Error", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryErrorPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(
      state = previewLibraryState(empty = true, error = "Could not reach 192.168.1.20:9877"),
      onEvent = {},
      onOpenSettings = {},
    )
  }
}

@Composable
private fun LibraryScaffold(
  state: LibraryUiState,
  onEvent: (LibraryEvent) -> Unit,
  onOpenSettings: () -> Unit,
  albumTransition: Transition<String?>,
  albumTransitionSpec: AnimatedContentTransitionScope<String?>.() -> ContentTransform,
  modifier: Modifier = Modifier,
) {
  val uncategorized = stringResource(Res.string.no_category)
  val stageHue = if (state.view == LibraryView.People) EnergyHue.Gold else EnergyHue.Emerald
  EnergyScaffold(
    modifier = modifier,
    topBar = {
      Row(
        modifier =
          Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (state.bucket != null) {
          val backLabel = stringResource(Res.string.action_back)
          IconTooltip(backLabel) {
            EnergyIconButton(onClick = { onEvent(LibraryEvent.Back) }, hue = stageHue) {
              Icon(painterResource(Res.drawable.ic_arrow_back), backLabel)
            }
          }
        }
        Text(
          text = state.bucket ?: stringResource(Res.string.library_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        ThemeToggleButton()
        OverflowMenu(
          label = stringResource(Res.string.action_more),
          items =
            listOf(
              OverflowMenuItem(
                stringResource(Res.string.action_refresh),
                painterResource(Res.drawable.ic_refresh),
              ) {
                onEvent(LibraryEvent.Refresh)
              },
              OverflowMenuItem(
                stringResource(Res.string.action_settings),
                painterResource(Res.drawable.ic_settings),
                onClick = onOpenSettings,
              ),
            ),
        )
      }
    },
  ) { padding ->
    Box(Modifier.fillMaxSize()) {
      StageLight(hue = { stageHue }, gain = { 0.30f })
      Column(Modifier.fillMaxSize().padding(padding)) {
        LibraryFilterBar(state = state, onEvent = onEvent)
        albumTransition.AnimatedContent(
          transitionSpec = albumTransitionSpec,
          modifier = Modifier.fillMaxSize().clipToBounds(),
        ) { bucket ->
          val shown = state.copy(bucket = bucket)
          val container =
            if (bucket != null) {
              Modifier.sharedContainer(
                bucketContainerKey(bucket),
                this,
                fullScreen = true,
                backdrop = MaterialTheme.colorScheme.background,
              )
            } else {
              Modifier
            }
          val visibility = this
          Box(container.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            AnimatedContent(
              shown.view,
              transitionSpec = { NavTransitions.fadeThrough() },
              label = "view",
            ) { view ->
              val page = shown.copy(view = view)
              val error = page.error
              when {
                error != null && page.photos.isEmpty() ->
                  Message(
                    icon = Res.drawable.ic_error,
                    hue = EnergyHue.Coral,
                    title = stringResource(Res.string.library_error_title),
                    text = stringResource(Res.string.library_error, error),
                  ) {
                    EnergyButton(
                      onClick = { onEvent(LibraryEvent.Refresh) },
                      hue = EnergyHue.Coral,
                    ) {
                      Text(stringResource(Res.string.action_retry))
                    }
                  }
                page.photos.isEmpty() && !page.config.isComplete ->
                  Message(
                    icon = Res.drawable.ic_wifi,
                    hue = EnergyHue.Gold,
                    title = stringResource(Res.string.library_not_paired_title),
                    text = stringResource(Res.string.library_not_paired),
                  ) {
                    EnergyButton(onClick = onOpenSettings, hue = EnergyHue.Aqua) {
                      Text(stringResource(Res.string.share_cta_connect_pc))
                    }
                  }
                page.photos.isEmpty() && !page.loading ->
                  Message(
                    icon = Res.drawable.ic_photo_library,
                    hue = EnergyHue.Emerald,
                    title = stringResource(Res.string.library_empty_title),
                    text = stringResource(Res.string.library_empty),
                  ) {}
                page.view == LibraryView.People && page.bucket == null ->
                  PeopleGrid(
                    page,
                    onOpenPerson = { id, name -> onEvent(LibraryEvent.OpenPerson(id, name)) },
                  )
                page.view != LibraryView.All && page.bucket == null ->
                  BucketGrid(page.config, page.buckets(uncategorized), visibility) {
                    onEvent(LibraryEvent.OpenBucket(it))
                  }
                else -> PhotoGrid(state, page.gridPhotos(uncategorized), onEvent)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LibraryFilterBar(state: LibraryUiState, onEvent: (LibraryEvent) -> Unit) {
  BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
    val wide = maxWidth >= 720.dp
    if (wide && state.bucket == null) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        ViewChips(selected = state.view, onSelect = { onEvent(LibraryEvent.SelectView(it)) })
        Spacer(Modifier.width(12.dp))
        SimilarChipAndBusy(state, onEvent)
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.bucket == null) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ViewChips(selected = state.view, onSelect = { onEvent(LibraryEvent.SelectView(it)) })
          }
        }
        Box(Modifier.padding(horizontal = 16.dp)) { SimilarChipAndBusy(state, onEvent) }
      }
    }
  }
}

@Composable
private fun ViewChips(selected: LibraryView, onSelect: (LibraryView) -> Unit) {
  val labels =
    mapOf(
      LibraryView.All to Res.string.view_all,
      LibraryView.Albums to Res.string.view_albums,
      LibraryView.People to Res.string.view_people,
      LibraryView.Categories to Res.string.view_categories,
      LibraryView.Events to Res.string.view_events,
    )
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    LibraryView.entries.forEach { v ->
      val hue = if (v == LibraryView.People) EnergyHue.Gold else EnergyHue.Emerald
      EnergyChip(
        selected = v == selected,
        onClick = { onSelect(v) },
        hue = hue,
        label = { Text(stringResource(labels.getValue(v)), maxLines = 1, softWrap = false) },
        modifier = Modifier.semantics { role = Role.Tab },
      )
    }
  }
}

@Composable
private fun SimilarChipAndBusy(state: LibraryUiState, onEvent: (LibraryEvent) -> Unit) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (state.view != LibraryView.People) {
      EnergyChip(
        selected = state.hideSimilar,
        onClick = { onEvent(LibraryEvent.ToggleHideSimilar) },
        hue = EnergyHue.Aqua,
        label = { Text(stringResource(Res.string.hide_similar)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_burst), null, Modifier.size(16.dp)) },
      )
    }
    if (state.loading) EnergyOpenRing(hue = EnergyHue.Emerald, size = 24.dp)
  }
}

@Composable
private fun Message(
  icon: DrawableResource,
  hue: EnergyHue,
  title: String,
  text: String,
  action: @Composable () -> Unit,
) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    Box(
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .heightIn(min = maxHeight)
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      GlassPanel(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        hue = hue,
        glow = { 0.40f },
      ) {
        Column(
          Modifier.fillMaxWidth().padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          EnergyIcon(painter = painterResource(icon), hue = hue, onKey = false, size = 44.dp)
          Text(
            title,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          action()
        }
      }
    }
  }
}
