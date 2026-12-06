@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.nav.rememberPredictiveBack
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_back
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_arrow_back
import io.github.raghavsatyadev.phonebackup.shared.resources.photo_count
import io.github.raghavsatyadev.phonebackup.shared.resources.tag_empty
import io.github.raghavsatyadev.phonebackup.shared.ui.IconTooltip
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewLibraryState
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A grid of the library photos matching [filter] (one tag, one person) with its own viewer, pushed
 * over the Library tab so Back returns to the photo that opened it. Reads the Library's loaded
 * photos, so nothing is fetched again.
 */
@Composable
fun PhotoSetRoute(
  library: LibraryViewModel,
  title: String,
  empty: String,
  filter: (GalleryPhoto) -> Boolean,
  onBack: () -> Unit,
  onOpenTag: (String) -> Unit,
  onOpenPerson: (Long, String) -> Unit,
  actions: @Composable RowScope.() -> Unit = {},
  hero: (@Composable () -> Unit)? = null,
) {
  val libraryState by library.state.collectAsStateWithLifecycle()
  // The open photo and whether the viewer pages through its similar shots instead of this set.
  var openId by rememberSaveable { mutableStateOf<String?>(null) }
  var similar by rememberSaveable { mutableStateOf(false) }
  val photos = remember(libraryState.photos, filter) { libraryState.photos.filter(filter).toImmutableList() }
  val viewer =
    remember(openId, similar, photos, libraryState.photos) {
      val id = openId ?: return@remember null
      val ids = (if (similar) libraryState.similarTo(id) else photos).map { it.id }
      if (id !in ids) null else ViewerState(ids.toImmutableList(), ids.indexOf(id))
    }
  // hideSimilar off: a tag or face belongs to that exact shot, so every match shows.
  val state = libraryState.copy(view = LibraryView.All, bucket = null, hideSimilar = false, viewer = viewer)
  val onEvent: (LibraryEvent) -> Unit = { event ->
    when (event) {
      is LibraryEvent.Open -> {
        openId = event.id
        similar = false
      }
      is LibraryEvent.OpenSimilar -> {
        openId = event.id
        similar = true
      }
      is LibraryEvent.OpenTag -> onOpenTag(event.tag)
      is LibraryEvent.OpenPerson -> onOpenPerson(event.id, event.name)
      LibraryEvent.Refresh -> library.onEvent(event)
      LibraryEvent.Back -> if (openId != null) openId = null else onBack()
      else -> Unit
    }
  }
  // Back closes the open photo first; with none open, NavDisplay pops this screen.
  val backState = rememberNavigationEventState(NavigationEventInfo.None)
  NavigationBackHandler(state = backState, isBackEnabled = viewer != null, onBackCompleted = { openId = null })
  val viewerBack = rememberPredictiveBack(target = viewer, back = null, backState)
  Box(Modifier.fillMaxSize()) {
    PhotoSetContent(
      state = state,
      title = title,
      empty = empty,
      photos = photos,
      onEvent = onEvent,
      onBack = onBack,
      actions = actions,
      hero = hero,
      modifier = if (viewer != null) Modifier.clearAndSetSemantics {} else Modifier,
    )
    viewerBack.transition.AnimatedContent(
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

/** Stateless photo-set screen: a top bar with the set's name and count over the photo grid. */
@Composable
fun PhotoSetContent(
  state: LibraryUiState,
  title: String,
  empty: String,
  photos: List<GalleryPhoto>,
  onEvent: (LibraryEvent) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  actions: @Composable RowScope.() -> Unit = {},
  hero: (@Composable () -> Unit)? = null,
) {
  val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
  Scaffold(
    modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        scrollBehavior = scroll,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = {
          Column {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
              pluralStringResource(Res.plurals.photo_count, photos.size, photos.size),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          val backLabel = stringResource(Res.string.action_back)
          IconTooltip(backLabel) {
            IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_arrow_back), backLabel)
            }
          }
        },
        actions = actions,
      )
    },
  ) { padding ->
    Column(Modifier.fillMaxSize().padding(padding)) {
      hero?.invoke()
      Box(Modifier.weight(1f).fillMaxSize()) {
        when {
          photos.isEmpty() && state.loading -> LoadingIndicator(Modifier.align(Alignment.Center).size(48.dp))
          photos.isEmpty() ->
            Text(
              empty,
              textAlign = TextAlign.Center,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.align(Alignment.Center).padding(32.dp),
            )
          else -> PhotoGrid(state, photos, onEvent)
        }
      }
    }
  }
}

@Preview(name = "Tag - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun PhotoSetLightPreview() {
  val state = previewLibraryState(hideSimilar = false)
  PreviewTheme(dark = false) {
    PhotoSetContent(state, "sunset", "", state.photos.take(5), onEvent = {}, onBack = {})
  }
}

@Preview(
  name = "Tag - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhotoSetDarkPreview() {
  val state = previewLibraryState(hideSimilar = false)
  PreviewTheme(dark = true) {
    PhotoSetContent(state, "sunset", "", state.photos.take(5), onEvent = {}, onBack = {})
  }
}

@Preview(name = "Tag - Empty", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun PhotoSetEmptyPreview() {
  PreviewTheme(dark = false) {
    PhotoSetContent(
      previewLibraryState(empty = true),
      "receipts",
      stringResource(Res.string.tag_empty),
      emptyList(),
      onEvent = {},
      onBack = {},
    )
  }
}
