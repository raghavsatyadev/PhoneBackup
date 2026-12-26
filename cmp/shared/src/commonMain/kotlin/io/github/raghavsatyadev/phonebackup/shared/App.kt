package io.github.raghavsatyadev.phonebackup.shared

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsHost
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleMode
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleModeBannerContent
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.material3.Icon
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberHideOnScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import io.github.raghavsatyadev.phonebackup.shared.nav.AppNavDisplay
import io.github.raghavsatyadev.phonebackup.shared.nav.BackupKey
import io.github.raghavsatyadev.phonebackup.shared.nav.LibraryKey
import io.github.raghavsatyadev.phonebackup.shared.nav.NavConfig
import io.github.raghavsatyadev.phonebackup.shared.nav.OnboardingKey
import io.github.raghavsatyadev.phonebackup.shared.nav.ShareKey
import io.github.raghavsatyadev.phonebackup.shared.nav.selectTab
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.DesktopPairingHost
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.OnboardingPermissions
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_cloud_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_photo_library
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_smartphone
import io.github.raghavsatyadev.phonebackup.shared.resources.tab_backup
import io.github.raghavsatyadev.phonebackup.shared.resources.no_category
import io.github.raghavsatyadev.phonebackup.shared.resources.tab_library
import io.github.raghavsatyadev.phonebackup.shared.resources.tab_share
import io.github.raghavsatyadev.phonebackup.shared.ui.AppImageLoader
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryContent
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.previewLibraryState
import io.github.raghavsatyadev.phonebackup.shared.ui.previewShareQueueState
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareContent
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.LocalThemeToggle
import io.github.raghavsatyadev.appkit.theme.ThemeRevealHost
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.data.NetworkServers
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.ShareQueue
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The Android app: Share and Library tabs, plus the PC list. */
@Composable
fun App(
  onPickPhotos: () -> Unit,
  onDarkChange: (Boolean) -> Unit = {},
  /** Called once the first screen is composed; Android reports the app as fully drawn here. */
  onFirstContent: () -> Unit = {},
  /** Live Android permission checks/prompts used inside the adaptive onboarding flow. */
  onboardingPermissions: OnboardingPermissions = OnboardingPermissions(),
  /** Platform dialogs drawn over the app, inside its theme (Android's update dialog). */
  overlay: @Composable () -> Unit = {},
) {
  SavedTheme(onDarkChange) {
    overlay()
    AppImageLoader()
    // Created here, not per entry, so switching tabs keeps the form and the loaded library.
    val share = koinViewModel<ShareViewModel>()
    val queue = koinInject<ShareQueue>()
    val sample = koinInject<SampleMode>()
    val library = libraryViewModel()
    val backStack = rememberStartStack(ShareKey)
    WatchNetwork()
    // Photos shared from another app always land on the Share tab.
    LaunchedEffect(queue) { queue.deliveries.drop(1).collect { backStack.selectTab(ShareKey) } }
    val top = backStack.lastOrNull()
    // The full-screen photo viewer lives in the Library tab's state; the bottom bar leaves for it.
    val libraryState = library.state.collectAsStateWithLifecycle()
    val viewerOpen by remember { derivedStateOf { libraryState.value.viewer != null } }
    val onTab = top == ShareKey || (top == LibraryKey && !viewerOpen)
    AppContent(
      selectedTab = top,
      onTab = onTab,
      sampleBannerVisible = sample.active,
      onSelectTab = { backStack.selectTab(it, ShareKey) },
      onExitSample = sample::exit,
    ) {
      AppNavDisplay(
        AppNav(
          backStack = backStack,
          library = library,
          share = share,
          onPickPhotos = onPickPhotos,
          isDesktop = false,
          onboardingPermissions = onboardingPermissions,
        )
      )
      LaunchedEffect(Unit) { onFirstContent() }
    }
  }
}

/**
 * The app theme with the saved light/dark choice. A change made from the theme rows grows in as a
 * circle; [onDarkChange] lets the platform match its system bars.
 */
@Composable
private fun SavedTheme(onDarkChange: (Boolean) -> Unit = {}, content: @Composable () -> Unit) {
  val mode by koinInject<SettingsStore>().themeMode.collectAsStateWithLifecycle()
  val dark = mode.isDark
  LaunchedEffect(dark) { onDarkChange(dark) }
  val settings = koinInject<SettingsStore>()
  val toggle =
    remember(mode, settings) { ThemeToggle(mode, settings::setThemeMode) }
  ThemeRevealHost(themeKey = mode) {
    AppTheme(dark = dark) {
      CompositionLocalProvider(LocalThemeToggle provides toggle, content = content)
      DiagnosticsHost()
    }
  }
}

/** Stateless Android app navigation shell around [content]. */
@Composable
fun AppContent(
  selectedTab: NavKey?,
  onTab: Boolean,
  sampleBannerVisible: Boolean,
  onSelectTab: (NavKey) -> Unit,
  onExitSample: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val bars = rememberHideOnScroll()
  // A bottom bar on phones, a rail on tablets and unfolded foldables.
  val type = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo())
  val isBar =
    type == NavigationSuiteType.ShortNavigationBarCompact ||
      type == NavigationSuiteType.ShortNavigationBarMedium ||
      type == NavigationSuiteType.NavigationBar
  val suite = rememberNavigationSuiteScaffoldState()
  // Only the bottom bar scrolls away; the rail stays while a tab is open.
  val showSuite = onTab && (bars.visible || !isBar)
  LaunchedEffect(showSuite) { if (showSuite) suite.show() else suite.hide() }
  // A tab that cannot scroll could never bring a hidden bar back.
  LaunchedEffect(selectedTab) { bars.show() }
  SampleBannerOver(visible = sampleBannerVisible, onExit = onExitSample, modifier = modifier) {
    NavigationSuiteScaffold(
      navigationItems = {
        Tab(selected = selectedTab == ShareKey, onClick = { onSelectTab(ShareKey) }, Res.drawable.ic_cloud_upload, Res.string.tab_share)
        Tab(selected = selectedTab == LibraryKey, onClick = { onSelectTab(LibraryKey) }, Res.drawable.ic_photo_library, Res.string.tab_library)
      },
      navigationSuiteType = type,
      state = suite,
    ) {
      Scaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).nestedScroll(bars.connection)) {
          content()
        }
      }
    }
  }
}

@Preview(name = "Phone Shell - Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun AppPhoneLightPreview() {
  PreviewTheme(dark = false) {
    AppContent(
      selectedTab = ShareKey,
      onTab = true,
      sampleBannerVisible = false,
      onSelectTab = {},
      onExitSample = {},
    ) {
      ShareContent(state = previewShareQueueState(), onEvent = {}, onPickPhotos = {}, onOpenSettings = {})
    }
  }
}

@Preview(
  name = "Phone Shell - Dark (Sample Mode)",
  showBackground = true,
  widthDp = 412,
  heightDp = 915,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun AppPhoneSampleDarkPreview() {
  PreviewTheme(dark = true) {
    AppContent(
      selectedTab = LibraryKey,
      onTab = true,
      sampleBannerVisible = true,
      onSelectTab = {},
      onExitSample = {},
    ) {
      LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
    }
  }
}

/** In sample mode, the banner above [content]; the screens below no longer pad for the status bar. */
@Composable
private fun SampleBannerOver(
  visible: Boolean,
  onExit: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  if (!visible) {
    Box(modifier.fillMaxSize()) { content() }
    return
  }
  Column(modifier.fillMaxSize()) {
    SampleModeBannerContent(onExit)
    Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars)) { content() }
  }
}

/**
 * The desktop app: the photo viewer and the PC list (sharing happens on the phone), plus the
 * Backup tab, whose screens the desktop module registers.
 */
@Composable
fun ViewerApp(desktopPairing: DesktopPairingHost = DesktopPairingHost()) {
  SavedTheme {
    AppImageLoader()
    val library = libraryViewModel()
    val backStack = rememberStartStack(BackupKey)
    WatchNetwork()
    val top = backStack.lastOrNull()
    val inBackup = LibraryKey !in backStack
    val appNav = AppNav(backStack, library, share = null, onPickPhotos = {}, isDesktop = true, desktopPairing = desktopPairing)
    // Movable, so opening the PC list from the setup guide (which brings in the rail) keeps screen state.
    val navDisplay = remember { movableContentOf<AppNav> { AppNavDisplay(it) } }
    if (top == OnboardingKey) {
      navDisplay(appNav)
    } else {
      ViewerAppContent(inBackup = inBackup, onSelectTab = { backStack.selectTab(it, BackupKey) }) {
        navDisplay(appNav)
      }
    }
  }
}

/** Stateless desktop navigation-rail shell around [content]. */
@Composable
fun ViewerAppContent(
  inBackup: Boolean,
  onSelectTab: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  NavigationSuiteScaffold(
    modifier = modifier,
    navigationItems = {
      Tab(selected = !inBackup, onClick = { onSelectTab(LibraryKey) }, Res.drawable.ic_photo_library, Res.string.tab_library)
      Tab(selected = inBackup, onClick = { onSelectTab(BackupKey) }, Res.drawable.ic_smartphone, Res.string.tab_backup)
    },
    navigationSuiteType = NavigationSuiteType.NavigationRail,
  ) {
    content()
  }
}

@Preview(name = "Desktop Shell - Light", showBackground = true, widthDp = 1100, heightDp = 720)
@Composable
private fun ViewerAppLightPreview() {
  PreviewTheme(dark = false) {
    ViewerAppContent(inBackup = false, onSelectTab = {}) {
      LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
    }
  }
}

@Preview(
  name = "Desktop Shell - Dark (Backup Tab)",
  showBackground = true,
  widthDp = 1100,
  heightDp = 720,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ViewerAppBackupDarkPreview() {
  PreviewTheme(dark = true) {
    ViewerAppContent(inBackup = true, onSelectTab = {}) {
      LibraryContent(state = previewLibraryState(), onEvent = {}, onOpenSettings = {})
    }
  }
}

/** Opens the adaptive setup guide over [root] on first run, so Back/Skip lands on the hero screen. */
@Composable
private fun rememberStartStack(root: NavKey): NavBackStack<NavKey> {
  // Decided once: completing onboarding later pops it cleanly without resetting the stack.
  val settings = koinInject<SettingsStore>()
  val firstRun = rememberSaveable { !settings.onboardingCompleted.value }
  return if (firstRun) rememberNavBackStack(NavConfig, root, OnboardingKey) else rememberNavBackStack(NavConfig, root)
}

/** Looks for PCs on the network while the app is on screen. */
@Composable
private fun WatchNetwork() {
  val network = koinInject<NetworkServers>()
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(network, lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { network.watch() } }
}

@Composable
private fun libraryViewModel(): LibraryViewModel {
  val uncategorized = stringResource(Res.string.no_category)
  val label: () -> String = { uncategorized }
  return koinViewModel { parametersOf(label) }
}

@Composable
private fun Tab(
  selected: Boolean,
  onClick: () -> Unit,
  icon: DrawableResource,
  label: StringResource,
) {
  NavigationSuiteItem(
    selected = selected,
    onClick = onClick,
    icon = { Icon(painterResource(icon), null) },
    label = { Text(stringResource(label)) },
  )
}
