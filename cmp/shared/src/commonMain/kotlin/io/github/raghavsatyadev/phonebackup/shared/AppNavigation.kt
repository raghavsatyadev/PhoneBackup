@file:OptIn(KoinExperimentalAPI::class)

package io.github.raghavsatyadev.phonebackup.shared

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.raghavsatyadev.phonebackup.shared.nav.BackupKey
import io.github.raghavsatyadev.phonebackup.shared.nav.LibraryKey
import io.github.raghavsatyadev.phonebackup.shared.nav.OnboardingKey
import io.github.raghavsatyadev.phonebackup.shared.nav.PairKey
import io.github.raghavsatyadev.phonebackup.shared.nav.PersonKey
import io.github.raghavsatyadev.phonebackup.shared.nav.TagKey
import io.github.raghavsatyadev.phonebackup.shared.nav.ServerEditKey
import io.github.raghavsatyadev.phonebackup.shared.nav.ServersKey
import io.github.raghavsatyadev.phonebackup.shared.nav.ShareKey
import io.github.raghavsatyadev.phonebackup.shared.nav.open
import io.github.raghavsatyadev.phonebackup.shared.nav.personContainerKey
import io.github.raghavsatyadev.phonebackup.shared.nav.selectTab
import io.github.raghavsatyadev.phonebackup.shared.nav.sharedContainer
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.OnboardingPermissions
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.OnboardingRole
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.PhoneBackupOnboardingRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.library.PersonRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.library.PhotoSetRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.library.hasTag
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.tag_empty
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.remember
import io.github.raghavsatyadev.phonebackup.shared.ui.servers.PairRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.servers.PairViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.servers.ServersRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.servers.ServersViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.settings.FolderRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.settings.FolderViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.settings.SettingsRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.settings.SettingsViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareRoute
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

/**
 * What the screens need from [App] or [ViewerApp], provided around the NavDisplay. The tab
 * ViewModels live up there so switching tabs keeps them; [share] is null in the desktop viewer.
 */
@Immutable
class AppNav(
  val backStack: NavBackStack<NavKey>,
  val library: LibraryViewModel,
  val share: ShareViewModel?,
  val onPickPhotos: () -> Unit,
  val isDesktop: Boolean = false,
  val onboardingPermissions: OnboardingPermissions = OnboardingPermissions(),
)

val LocalAppNav = staticCompositionLocalOf<AppNav> { error("No AppNav") }

private fun NavBackStack<NavKey>.back() {
  removeLastOrNull()
}

/** Every screen, one Koin `navigation` entry per key; [AppNavDisplay] shows them. */
val navigationModule = module {
  navigation<OnboardingKey> {
    val nav = LocalAppNav.current
    PhoneBackupOnboardingRoute(
      isDesktop = nav.isDesktop,
      permissions = nav.onboardingPermissions,
      onOpenServers = { nav.backStack.open(ServersKey) },
      onPairDiscovered = { address, name -> nav.backStack.open(PairKey(address, name)) },
      onEditActiveServer = { localId -> nav.backStack.open(ServerEditKey(localId)) },
      onFinished = { role ->
        if (nav.isDesktop) {
          val target = if (role == OnboardingRole.RESTORE) LibraryKey else BackupKey
          nav.backStack.selectTab(target, home = BackupKey)
        } else {
          val target = if (role == OnboardingRole.RESTORE) LibraryKey else ShareKey
          nav.backStack.selectTab(target, home = ShareKey)
        }
      },
    )
  }
  navigation<ShareKey> {
    val nav = LocalAppNav.current
    nav.share?.let { share ->
      ShareRoute(share, onPickPhotos = nav.onPickPhotos, onOpenSettings = { nav.backStack.open(ServersKey) })
    }
  }
  navigation<LibraryKey> {
    val nav = LocalAppNav.current
    LibraryRoute(
      nav.library,
      onOpenSettings = { nav.backStack.open(ServersKey) },
      onOpenTag = { nav.backStack.open(TagKey(it)) },
      onOpenPerson = { id, name ->
        // From the People grid (not from an open photo) the screen grows out of the person's card.
        nav.backStack.open(PersonKey(id, name, fromCard = nav.library.state.value.viewer == null))
      },
    )
  }
  navigation<TagKey> { key ->
    val nav = LocalAppNav.current
    PhotoSetRoute(
      library = nav.library,
      title = key.tag,
      empty = stringResource(Res.string.tag_empty),
      filter = remember(key.tag) { { photo -> photo.hasTag(key.tag) } },
      onBack = { nav.backStack.back() },
      onOpenTag = { nav.backStack.open(TagKey(it)) },
      onOpenPerson = { id, name -> nav.backStack.open(PersonKey(id, name)) },
    )
  }
  navigation<PersonKey> { key ->
    val nav = LocalAppNav.current
    Box(if (key.fromCard) Modifier.sharedContainer(personContainerKey(key.id), fullScreen = true) else Modifier) {
      PersonRoute(
        library = nav.library,
        initialId = key.id,
        initialName = key.name,
        onBack = { nav.backStack.back() },
        onOpenTag = { nav.backStack.open(TagKey(it)) },
        onOpenPerson = { id, name -> nav.backStack.open(PersonKey(id, name)) },
      )
    }
  }
  navigation<ServersKey> {
    val backStack = LocalAppNav.current.backStack
    ServersRoute(
      koinViewModel<ServersViewModel>(),
      onBack = { backStack.back() },
      onAdd = { backStack.open(ServerEditKey()) },
      onEdit = { backStack.open(ServerEditKey(it)) },
      onPair = { address, name -> backStack.open(PairKey(address, name)) },
      onReplayOnboarding = { backStack.open(OnboardingKey) },
    )
  }
  navigation<ServerEditKey> { key ->
    val backStack = LocalAppNav.current.backStack
    SettingsRoute(
      koinViewModel<SettingsViewModel> { parametersOf(key.localId) },
      isNew = key.localId == null,
      localId = key.localId,
      onBack = { backStack.back() },
      onPair = { address, name -> backStack.open(PairKey(address, name)) },
      extra = {
        val pick = koinInject<DeviceInfo>().pickFolder
        if (pick != null && key.localId != null) {
          FolderRoute(koinViewModel<FolderViewModel> { parametersOf(key.localId, pick) })
        }
      },
    )
  }
  navigation<PairKey> { key ->
    val backStack = LocalAppNav.current.backStack
    PairRoute(
      koinViewModel<PairViewModel> { parametersOf(key.address, key.name) },
      name = key.name,
      onBack = { backStack.back() },
      // Back to the PC list (or the screen that opened pairing), skipping the address form.
      onDone = {
        backStack.back()
        if (backStack.lastOrNull() is ServerEditKey) backStack.back()
      },
    )
  }
}
