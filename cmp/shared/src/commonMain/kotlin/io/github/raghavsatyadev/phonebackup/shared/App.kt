package io.github.raghavsatyadev.phonebackup.shared

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsHost
import io.github.raghavsatyadev.appkit.energy.EnergyDockItem
import io.github.raghavsatyadev.appkit.energy.EnergyFloatingDock
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyNavRail
import io.github.raghavsatyadev.appkit.theme.ThemeRevealHost
import io.github.raghavsatyadev.phonebackup.shared.data.NetworkServers
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.ShareQueue
import io.github.raghavsatyadev.phonebackup.shared.nav.AppNavDisplay
import io.github.raghavsatyadev.phonebackup.shared.nav.BackupKey
import io.github.raghavsatyadev.phonebackup.shared.nav.LibraryKey
import io.github.raghavsatyadev.phonebackup.shared.nav.NavConfig
import io.github.raghavsatyadev.phonebackup.shared.nav.OnboardingKey
import io.github.raghavsatyadev.phonebackup.shared.nav.ShareKey
import io.github.raghavsatyadev.phonebackup.shared.nav.selectTab
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_cloud_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_photo_library
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_smartphone
import io.github.raghavsatyadev.phonebackup.shared.resources.no_category
import io.github.raghavsatyadev.phonebackup.shared.resources.tab_backup
import io.github.raghavsatyadev.phonebackup.shared.resources.tab_library
import io.github.raghavsatyadev.phonebackup.shared.resources.tab_share
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleMode
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleModeBannerContent
import io.github.raghavsatyadev.phonebackup.shared.ui.AppImageLoader
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryContent
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.DesktopPairingHost
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.OnboardingPermissions
import io.github.raghavsatyadev.phonebackup.shared.ui.previewLibraryState
import io.github.raghavsatyadev.phonebackup.shared.ui.previewShareQueueState
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareContent
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.LocalThemeToggle
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.ThemeToggle
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberHideOnScroll
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The Android app: Share and Library tabs, plus the PC list. */
@Composable
fun App(
  onPickPhotos: () -> Unit,
  onDarkChange: (Boolean) -> Unit = {},
  onFirstContent: () -> Unit = {},
  onboardingPermissions: OnboardingPermissions = OnboardingPermissions(),
  overlay: @Composable () -> Unit = {},
) {
  SavedTheme(onDarkChange) {
    overlay()
    AppImageLoader()
    val share = koinViewModel<ShareViewModel>()
    val queue = koinInject<ShareQueue>()
    val sample = koinInject<SampleMode>()
    val library = libraryViewModel()
    val backStack = rememberStartStack(ShareKey)
    WatchNetwork()
    LaunchedEffect(queue) { queue.deliveries.drop(1).collect { backStack.selectTab(ShareKey) } }
    val top = backStack.lastOrNull()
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
  val toggle = remember(mode, settings) { ThemeToggle(mode, settings::setThemeMode) }
  ThemeRevealHost(themeKey = mode) {
    AppTheme(dark = dark) {
      CompositionLocalProvider(LocalThemeToggle provides toggle, content = content)
      DiagnosticsHost()
    }
  }
}

/** Stateless Android Borealis navigation shell around [content]. */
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
  LaunchedEffect(selectedTab) { bars.show() }
  val shareLabel = stringResource(Res.string.tab_share)
  val libraryLabel = stringResource(Res.string.tab_library)
  val dockItems =
    listOf(
      EnergyDockItem(
        label = shareLabel,
        hue = EnergyHue.Aqua,
        icon = { Icon(painterResource(Res.drawable.ic_cloud_upload), null) },
      ),
      EnergyDockItem(
        label = libraryLabel,
        hue = EnergyHue.Emerald,
        icon = { Icon(painterResource(Res.drawable.ic_photo_library), null) },
      ),
    )
  val selectedIndex = if (selectedTab == LibraryKey) 1 else 0
  val onIndex: (Int) -> Unit = { idx -> onSelectTab(if (idx == 1) LibraryKey else ShareKey) }

  SampleBannerOver(visible = sampleBannerVisible, onExit = onExitSample, modifier = modifier) {
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
      val useRail = maxWidth >= 600.dp
      val expandRail = maxWidth >= 960.dp
      if (useRail) {
        Row(Modifier.fillMaxSize()) {
          if (onTab) {
            EnergyNavRail(
              items = dockItems,
              selectedIndex = selectedIndex,
              onSelect = onIndex,
              expanded = expandRail,
              modifier = Modifier.fillMaxHeight(),
            )
          }
          Box(Modifier.weight(1f).fillMaxHeight()) { content() }
        }
      } else {
        Box(Modifier.fillMaxSize().nestedScroll(bars.connection)) {
          content()
          AnimatedVisibility(
            visible = onTab && bars.visible,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
          ) {
            EnergyFloatingDock(
              items = dockItems,
              selectedIndex = selectedIndex,
              onSelect = onIndex,
              showLabels = true,
            )
          }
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
      ShareContent(
        state = previewShareQueueState(),
        onEvent = {},
        onPickPhotos = {},
        onOpenSettings = {},
      )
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

/**
 * In sample mode, the banner above [content]; the screens below no longer pad for the status bar.
 */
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
 * The desktop app: the photo viewer and the PC list (sharing happens on the phone), plus the Backup
 * tab, whose screens the desktop module registers.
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
    val appNav =
      AppNav(
        backStack,
        library,
        share = null,
        onPickPhotos = {},
        isDesktop = true,
        desktopPairing = desktopPairing,
      )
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

/** Stateless desktop Borealis navigation-rail shell around [content]. */
@Composable
fun ViewerAppContent(
  inBackup: Boolean,
  onSelectTab: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val libraryLabel = stringResource(Res.string.tab_library)
  val backupLabel = stringResource(Res.string.tab_backup)
  val items =
    listOf(
      EnergyDockItem(
        label = libraryLabel,
        hue = EnergyHue.Emerald,
        icon = { Icon(painterResource(Res.drawable.ic_photo_library), null) },
      ),
      EnergyDockItem(
        label = backupLabel,
        hue = EnergyHue.Aqua,
        icon = { Icon(painterResource(Res.drawable.ic_smartphone), null) },
      ),
    )
  BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    val expandRail = maxWidth >= 1040.dp
    Row(Modifier.fillMaxSize()) {
      EnergyNavRail(
        items = items,
        selectedIndex = if (inBackup) 1 else 0,
        onSelect = { idx -> onSelectTab(if (idx == 1) BackupKey else LibraryKey) },
        expanded = expandRail,
        modifier = Modifier.fillMaxHeight(),
      )
      Box(Modifier.weight(1f).fillMaxHeight()) { content() }
    }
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

/**
 * Opens the adaptive setup guide over [root] on first run, so Back/Skip lands on the hero screen.
 */
@Composable
private fun rememberStartStack(root: NavKey): NavBackStack<NavKey> {
  val settings = koinInject<SettingsStore>()
  val firstRun = rememberSaveable { !settings.onboardingCompleted.value }
  return if (firstRun) rememberNavBackStack(NavConfig, root, OnboardingKey)
  else rememberNavBackStack(NavConfig, root)
}

/** Looks for PCs on the network while the app is on screen. */
@Composable
private fun WatchNetwork() {
  val network = koinInject<NetworkServers>()
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(network, lifecycle) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { network.watch() }
  }
}

@Composable
private fun libraryViewModel(): LibraryViewModel {
  val uncategorized = stringResource(Res.string.no_category)
  val label: () -> String = { uncategorized }
  return koinViewModel { parametersOf(label) }
}
