package io.github.raghavsatyadev.phonebackup.shared.nav

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** The Share tab (Android only): photos waiting to go to the PC. */
@Serializable data object ShareKey : NavKey

/** The Library tab: photos already on the PC. */
@Serializable data object LibraryKey : NavKey

/** Every photo on the PC carrying [tag] (an AI tag or one of the user's own). */
@Serializable data class TagKey(val tag: String) : NavKey

/** Every photo the PC found person [id] in; [name] is blank until the user names them. */
/** [fromCard]: opened from the person's card, so the screen grows out of it. */
@Serializable data class PersonKey(val id: Long, val name: String = "", val fromCard: Boolean = false) : NavKey

/** Saved PCs, PCs found on the network, and which one receives photos. */
@Serializable data object ServersKey : NavKey

/** Adds a PC by address ([localId] null) or edits a saved one. */
@Serializable data class ServerEditKey(val localId: String? = null) : NavKey

/** Asks the PC at [address] to allow this phone; the PC answers with the token. */
@Serializable data class PairKey(val address: String, val name: String) : NavKey

/** The Backup tab (PC app only): copy folders from a phone over ADB. */
@Serializable data object BackupKey : NavKey

/** Picks folders on the phone [serial] to back up. */
@Serializable data class PhoneFoldersKey(val serial: String) : NavKey

/** Adaptive branching onboarding journey (first run or replayed from Settings). */
@Serializable data object OnboardingKey : NavKey

/** One backup's progress, speed, activity and failed files. */
@Serializable data class TransferKey(val id: String) : NavKey

/** Saves the back stack on every platform: Nav3 needs each [NavKey] registered. */
val NavConfig = SavedStateConfiguration {
  serializersModule = SerializersModule {
    polymorphic(NavKey::class) {
      subclass(OnboardingKey::class, OnboardingKey.serializer())
      subclass(ShareKey::class, ShareKey.serializer())
      subclass(LibraryKey::class, LibraryKey.serializer())
      subclass(TagKey::class, TagKey.serializer())
      subclass(PersonKey::class, PersonKey.serializer())
      subclass(ServersKey::class, ServersKey.serializer())
      subclass(ServerEditKey::class, ServerEditKey.serializer())
      subclass(PairKey::class, PairKey.serializer())
      subclass(BackupKey::class, BackupKey.serializer())
      subclass(PhoneFoldersKey::class, PhoneFoldersKey.serializer())
      subclass(TransferKey::class, TransferKey.serializer())
    }
  }
}

/** Opens [key] on top unless it is already showing. */
fun NavBackStack<NavKey>.open(key: NavKey) {
  if (lastOrNull() != key) add(key)
}

/**
 * Shows a tab. The [home] tab is always at the bottom, so Back from another tab returns to it
 * and the home entry keeps its saved state meanwhile.
 */
fun NavBackStack<NavKey>.selectTab(tab: NavKey, home: NavKey = ShareKey) {
  while (size > 1) removeAt(lastIndex)
  if (firstOrNull() != home) {
    clear()
    add(home)
  }
  if (tab != home) add(tab)
}

/** The container of saved PC [localId]: its card in the PC list and its edit screen. */
fun serverContainerKey(localId: String): String = "server-card-$localId"

/** The container of the add-by-address button and the empty PC form it opens. */
const val NEW_SERVER_CONTAINER_KEY = "server-new"

/**
 * Corner of the add-by-address extended FAB, pinned on the FAB and passed as the morph's start
 * corner. It equals M3's default extended FAB shape (CornerLarge, i.e. this theme's shapes.large).
 */
val NewServerCorner: Dp = 24.dp

/** The container of person [id]: their card in the People grid and their photos screen. */
fun personContainerKey(id: Long): String = "person-$id"

/** The container of the album, category or event [name]: its card and its photo grid. */
fun bucketContainerKey(name: String): String = "bucket-$name"

/** The container of backup [id] (desktop): its card in the Backup tab and its detail screen. */
fun transferContainerKey(id: String): String = "transfer-$id"
