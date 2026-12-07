@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.raghavsatyadev.phonebackup.shared.nav.NavTransitions
import io.github.raghavsatyadev.phonebackup.shared.nav.rememberPredictiveBack
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_back
import io.github.raghavsatyadev.phonebackup.shared.resources.action_refresh
import io.github.raghavsatyadev.phonebackup.shared.resources.action_retry
import io.github.raghavsatyadev.phonebackup.shared.resources.action_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.hide_similar
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_arrow_back
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_burst
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_refresh
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.library_empty
import io.github.raghavsatyadev.phonebackup.shared.resources.library_error
import io.github.raghavsatyadev.phonebackup.shared.resources.library_title
import io.github.raghavsatyadev.phonebackup.shared.resources.no_category
import io.github.raghavsatyadev.phonebackup.shared.resources.view_albums
import io.github.raghavsatyadev.phonebackup.shared.resources.view_all
import io.github.raghavsatyadev.phonebackup.shared.resources.view_categories
import io.github.raghavsatyadev.phonebackup.shared.resources.view_events
import io.github.raghavsatyadev.phonebackup.shared.resources.view_people
import io.github.raghavsatyadev.phonebackup.shared.ui.IconTooltip
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggleButton
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewLibraryState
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
  // Back closes the open photo or album before it leaves the Library tab; a back swipe drags it.
  val backState = rememberNavigationEventState(NavigationEventInfo.None)
  NavigationBackHandler(
    state = backState,
    isBackEnabled = state.viewer != null || state.bucket != null,
    onBackCompleted = { onEvent(LibraryEvent.Back) },
  )
  val viewer = state.viewer
  val viewerBack = rememberPredictiveBack(target = viewer, back = null, backState)
  val albumBack = rememberPredictiveBack(target = state.bucket, back = null, backState, enabled = viewer == null)
  Box(Modifier.fillMaxSize()) {
    // The grid stays under the viewer, so closing a photo shows it where it was.
    LibraryScaffold(
      state = state,
      onEvent = onEvent,
      onOpenSettings = onOpenSettings,
      albumTransition = albumBack.transition,
      albumTransitionSpec = {
        if (targetState != null) NavTransitions.forward() else NavTransitions.backward()
      },
      modifier = if (viewer != null) Modifier.clearAndSetSemantics {} else Modifier,
    )
    viewerBack.transition.AnimatedContent(
      // No size animation: the viewer shrinks itself, the box around it must not clip it.
      transitionSpec = {
        when {
          targetState != null ->
            (fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.92f)) togetherWith ExitTransition.None
          else -> EnterTransition.None togetherWith (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.94f))
        } using null
      },
      contentKey = { it != null },
    ) { open ->
      if (open != null) PhotoViewer(state, open, onEvent)
    }
  }
}

/** Stateless Library screen body: M3E connected view group, filter chip, album buckets, and rounded photo grid. */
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
    albumTransitionSpec = { if (targetState != null) NavTransitions.forward() else NavTransitions.backward() },
    modifier = modifier,
  )
}

@Preview(name = "All Photos - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryAllLightPreview() {
  PreviewTheme(dark = false) { LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {}) }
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
  PreviewTheme(dark = true) { LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {}) }
}

@Preview(name = "Albums Grid", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryAlbumsPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(state = previewLibraryState(view = LibraryView.Albums), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(name = "Inside Album", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryInsideAlbumPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(
      state = previewLibraryState(view = LibraryView.Albums, bucket = "Diwali 2026", hideSimilar = false),
      onEvent = {},
      onOpenSettings = {},
    )
  }
}

@Preview(name = "Loading", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryLoadingPreview() {
  PreviewTheme(dark = false) {
    LibraryContent(state = previewLibraryState(loading = true, empty = true), onEvent = {}, onOpenSettings = {})
  }
}

@Preview(name = "Empty", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun LibraryEmptyPreview() {
  PreviewTheme(dark = false) { LibraryContent(state = previewLibraryState(empty = true), onEvent = {}, onOpenSettings = {}) }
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
  // The top bar slides away while scrolling so the photos get the screen.
  val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
  Scaffold(
    modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        scrollBehavior = scroll,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = {
          Text(state.bucket ?: stringResource(Res.string.library_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
          if (state.bucket != null) {
            val backLabel = stringResource(Res.string.action_back)
            IconTooltip(backLabel) {
              IconButton(onClick = { onEvent(LibraryEvent.Back) }, shapes = IconButtonDefaults.shapes()) {
                Icon(painterResource(Res.drawable.ic_arrow_back), backLabel)
              }
            }
          }
        },
        actions = {
          val refreshLabel = stringResource(Res.string.action_refresh)
          IconTooltip(refreshLabel) {
            IconButton(onClick = { onEvent(LibraryEvent.Refresh) }, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_refresh), refreshLabel)
            }
          }
          ThemeToggleButton()
          val settingsLabel = stringResource(Res.string.action_settings)
          IconTooltip(settingsLabel) {
            IconButton(onClick = onOpenSettings, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_settings), settingsLabel)
            }
          }
        },
      )
    },
  ) { padding ->
    Column(Modifier.fillMaxSize().padding(padding)) {
      LibraryFilterBar(state = state, onEvent = onEvent)
      // Opening an album slides it in; Back (or a back swipe) slides it out.
      albumTransition.AnimatedContent(
        transitionSpec = albumTransitionSpec,
        modifier = Modifier.fillMaxSize().clipToBounds(),
      ) { bucket ->
        val shown = state.copy(bucket = bucket)
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
          val error = shown.error
          when {
            error != null && shown.photos.isEmpty() ->
              Message(stringResource(Res.string.library_error, error)) {
                Button(onClick = { onEvent(LibraryEvent.Refresh) }, shapes = ButtonDefaults.shapes()) {
                  Text(stringResource(Res.string.action_retry))
                }
              }
            shown.photos.isEmpty() && !shown.loading -> Message(stringResource(Res.string.library_empty)) {}
            shown.view == LibraryView.People && shown.bucket == null ->
              PeopleGrid(shown, onOpenPerson = { id, name -> onEvent(LibraryEvent.OpenPerson(id, name)) })
            shown.view != LibraryView.All && shown.bucket == null ->
              BucketGrid(shown.config, shown.buckets(uncategorized)) { onEvent(LibraryEvent.OpenBucket(it)) }
            else -> PhotoGrid(state, shown.gridPhotos(uncategorized), onEvent)
          }
        }
      }
    }
  }
}

/** M3E connected pill group + similarity filter chip (zero underline TabRow or wireframe divider). */
@Composable
private fun LibraryFilterBar(state: LibraryUiState, onEvent: (LibraryEvent) -> Unit) {
  BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
    val wide = maxWidth >= 720.dp
    if (wide && state.bucket == null) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        ConnectedViewButtons(selected = state.view, onSelect = { onEvent(LibraryEvent.SelectView(it)) })
        Spacer(Modifier.width(16.dp))
        SimilarChipAndBusy(state, onEvent)
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (state.bucket == null) {
          Row(Modifier.horizontalScroll(rememberScrollState())) {
            ConnectedViewButtons(selected = state.view, onSelect = { onEvent(LibraryEvent.SelectView(it)) })
          }
        }
        SimilarChipAndBusy(state, onEvent)
      }
    }
  }
}

@Composable
private fun ConnectedViewButtons(selected: LibraryView, onSelect: (LibraryView) -> Unit) {
  val labels =
    mapOf(
      LibraryView.All to Res.string.view_all,
      LibraryView.Albums to Res.string.view_albums,
      LibraryView.People to Res.string.view_people,
      LibraryView.Categories to Res.string.view_categories,
      LibraryView.Events to Res.string.view_events,
    )
  val views = LibraryView.entries
  Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
    views.forEachIndexed { index, v ->
      ToggleButton(
        checked = v == selected,
        onCheckedChange = { onSelect(v) },
        shapes =
          when (index) {
            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
            views.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
          },
        modifier = Modifier.semantics { role = Role.Tab },
      ) {
        Text(stringResource(labels.getValue(v)), maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
private fun SimilarChipAndBusy(state: LibraryUiState, onEvent: (LibraryEvent) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    if (state.view != LibraryView.People) {
      FilterChip(
        selected = state.hideSimilar,
        onClick = { onEvent(LibraryEvent.ToggleHideSimilar) },
        label = { Text(stringResource(Res.string.hide_similar)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_burst), null, Modifier.size(18.dp)) },
      )
    }
    if (state.loading) LoadingIndicator(Modifier.padding(start = 12.dp).size(28.dp))
  }
}

@Composable
private fun Message(text: String, action: @Composable () -> Unit) {
  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(
      Modifier.widthIn(max = 520.dp).padding(32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      action()
    }
  }
}
