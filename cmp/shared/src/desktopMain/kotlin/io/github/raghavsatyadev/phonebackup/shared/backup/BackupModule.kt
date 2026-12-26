@file:OptIn(KoinExperimentalAPI::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.phonebackup.shared.LocalAppNav
import io.github.raghavsatyadev.phonebackup.shared.backup.data.BackupApi
import io.github.raghavsatyadev.phonebackup.shared.backup.data.TransferFeed
import io.github.raghavsatyadev.phonebackup.shared.nav.BackupKey
import io.github.raghavsatyadev.phonebackup.shared.nav.PhoneFoldersKey
import io.github.raghavsatyadev.phonebackup.shared.nav.ServersKey
import io.github.raghavsatyadev.phonebackup.shared.nav.TransferKey
import io.github.raghavsatyadev.phonebackup.shared.nav.open
import io.github.raghavsatyadev.phonebackup.shared.nav.transferContainerKey
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

/**
 * The Backup tab (desktop only): phone-to-PC backups run by the bundled server on this PC.
 * [pickFolder] chooses the PC folder to back up into, [pickStatusFile] a saved
 * `phonebackup_status.json` to carry on with; either may be null (the field still takes a path).
 */
fun backupModule(pickFolder: (suspend (String) -> String?)?, pickStatusFile: (suspend () -> String?)?) = module {
  single { BackupApi() }
  single { TransferFeed(get(), get()) }
  // A single, not a viewModel: the form and the live list outlive switching tabs.
  single { BackupViewModel(get(), get(), pickFolder, pickStatusFile) }
  viewModel { (serial: String) -> PhoneFoldersViewModel(get(), serial) }
  viewModel { (id: String) -> TransferViewModel(id, get(), get()) }

  navigation<BackupKey> {
    val backStack = LocalAppNav.current.backStack
    BackupRoute(
      koinInject(),
      BackupNav(
        onBrowsePhone = { backStack.open(PhoneFoldersKey(it)) },
        onOpenTransfer = { backStack.open(TransferKey(it)) },
        onOpenSettings = { backStack.open(ServersKey) },
      ),
    )
  }
  navigation<PhoneFoldersKey> { key ->
    val backStack = LocalAppNav.current.backStack
    val backup = koinInject<BackupViewModel>()
    PhoneFoldersRoute(
      koinViewModel<PhoneFoldersViewModel> { parametersOf(key.serial) },
      onBack = { backStack.pop(key) },
      onAdd = {
        backup.onEvent(BackupEvent.AddSources(it))
        backStack.pop(key)
      },
    )
  }
  navigation<TransferKey> { key ->
    val backStack = LocalAppNav.current.backStack
    val backup = koinInject<BackupViewModel>()
    // Grows out of the backup's card in the Backup tab (see AppNavDisplay and sharedContainer).
    Box(
      Modifier.sharedContainer(
        transferContainerKey(key.id),
        fullScreen = true,
        backdrop = MaterialTheme.colorScheme.background,
      )
    ) {
      TransferRoute(
        koinViewModel<TransferViewModel> { parametersOf(key.id) },
        rememberConfirmingActions(rememberTransferActions(backup::onEvent)),
        onBack = { backStack.pop(key) },
      )
    }
  }
}

/** Pops [key] only while it is on top, so a second tap during the exit cannot pop the root. */
private fun NavBackStack<NavKey>.pop(key: NavKey) {
  if (size > 1 && lastOrNull() == key) removeAt(lastIndex)
}
