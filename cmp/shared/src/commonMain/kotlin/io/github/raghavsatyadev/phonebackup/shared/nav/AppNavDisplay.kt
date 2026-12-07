@file:OptIn(KoinExperimentalAPI::class, ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.phonebackup.shared.nav

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import io.github.raghavsatyadev.phonebackup.shared.AppNav
import io.github.raghavsatyadev.phonebackup.shared.LocalAppNav
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.core.annotation.KoinExperimentalAPI

/** SharedTransitionScope for container transforms across NavDisplay entries (null in previews). */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * The one NavDisplay both apps use, showing the screens declared in navigationModule. Screens opened
 * on top (Settings) get their own ViewModels, cleared when they close. Transitions: [NavTransitions].
 */
@Composable
fun AppNavDisplay(nav: AppNav) {
  val backStack = nav.backStack
  val screens = koinEntryProvider<NavKey>()
  val entries =
    remember(screens) {
      { key: NavKey ->
        val entry = screens(key)
        if (key == ShareKey || key == LibraryKey || key == BackupKey) {
          NavEntry(key, entry.contentKey, entry.metadata + NavTransitions.TabMetadata) { entry.Content() }
        } else if (key is ServerEditKey || (key is PersonKey && key.fromCard) || key is TransferKey) {
          // Opened from a card or button: the screen grows out of it (see sharedContainer).
          NavEntry<NavKey>(key, entry.contentKey, entry.metadata + growsFromCard) { entry.Content() }
        } else {
          entry
        }
      }
    }
  SharedTransitionLayout {
    CompositionLocalProvider(LocalAppNav provides nav, LocalSharedTransitionScope provides this) {
      val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
      val decoratedEntries =
        rememberDecoratedNavEntries(
          backStack = backStack,
          entryDecorators =
            listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
          entryProvider = entries,
        )
      val sceneState =
        rememberSceneState(
          entries = decoratedEntries,
          sceneStrategies = listOf(SinglePaneSceneStrategy()),
          // Lets shared elements cross scenes (a card into the screen it opens) without a hand-off.
          sharedTransitionScope = this,
          onBack = onBack,
        )
      val backEventState = rememberNavigationEventState(sceneState)
      NavigationBackHandler(sceneState, backEventState, onBackCompleted = onBack)
      // One state object for every back (edge swipe, back key, in-app button):
      // swapping it mid-gesture stops the screen following the finger.
      NavDisplay(
        sceneState = sceneState,
        navigationEventState = backEventState,
        transitionSpec = NavTransitions.push(),
        popTransitionSpec = NavTransitions.pop(),
        predictivePopTransitionSpec = NavTransitions.predictivePop(),
      )
    }
  }
}
