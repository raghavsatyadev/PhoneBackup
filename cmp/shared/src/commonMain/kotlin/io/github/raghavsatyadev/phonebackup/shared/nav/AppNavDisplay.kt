@file:OptIn(KoinExperimentalAPI::class, ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.phonebackup.shared.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import io.github.raghavsatyadev.appkit.nav3.LocalSharedTransitionScope
import io.github.raghavsatyadev.appkit.nav3.NavTransitions
import io.github.raghavsatyadev.appkit.nav3.growsFromCard
import io.github.raghavsatyadev.phonebackup.shared.AppNav
import io.github.raghavsatyadev.phonebackup.shared.LocalAppNav
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.core.annotation.KoinExperimentalAPI

/**
 * The one NavDisplay both apps use, showing the screens declared in navigationModule. Screens opened
 * on top (Settings) get their own ViewModels, cleared when they close. Transitions: [NavTransitions].
 */
@Composable
fun AppNavDisplay(nav: AppNav) {
  val backStack = nav.backStack
  val screens = koinEntryProvider<NavKey>()
  val motionOn = animationsEnabled()
  val none = remember { EnterTransition.None togetherWith ExitTransition.None }
  val tabMetadataNoMotion =
    remember(none) {
      NavDisplay.transitionSpec { none } +
        NavDisplay.popTransitionSpec { none } +
        NavDisplay.predictivePopTransitionSpec { none }
    }
  val pushSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    remember(motionOn) { if (motionOn) NavTransitions.push<NavKey>() else ({ none }) }
  val popSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    remember(motionOn) { if (motionOn) NavTransitions.pop<NavKey>() else ({ none }) }
  val predictivePopSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform =
    remember(motionOn) { if (motionOn) NavTransitions.predictivePop<NavKey>() else ({ _ -> none }) }
  val entries =
    remember(screens, motionOn) {
      { key: NavKey ->
        val entry = screens(key)
        if (key == ShareKey || key == LibraryKey || key == BackupKey) {
          val tabMeta = if (motionOn) NavTransitions.TabMetadata else tabMetadataNoMotion
          NavEntry(key, entry.contentKey, entry.metadata + tabMeta) { entry.Content() }
        } else if (key is ServerEditKey || (key is PersonKey && key.fromCard) || key is TransferKey) {
          // Opened from a card or button: the screen grows out of it (see sharedContainer).
          NavEntry<NavKey>(key, entry.contentKey, entry.metadata + growsFromCard) { entry.Content() }
        } else {
          entry
        }
      }
    }
  SharedTransitionLayout {
    CompositionLocalProvider(
      LocalAppNav provides nav,
      LocalSharedTransitionScope provides this,
    ) {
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
        transitionSpec = pushSpec,
        popTransitionSpec = popSpec,
        predictivePopTransitionSpec = predictivePopSpec,
      )
    }
  }
}
