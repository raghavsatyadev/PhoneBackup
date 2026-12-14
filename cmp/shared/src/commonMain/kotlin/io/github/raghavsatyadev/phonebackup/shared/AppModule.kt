package io.github.raghavsatyadev.phonebackup.shared

import io.github.raghavsatyadev.phonebackup.shared.data.GalleryClient
import io.github.raghavsatyadev.phonebackup.shared.data.NetworkServers
import io.github.raghavsatyadev.phonebackup.shared.data.NoDiscovery
import io.github.raghavsatyadev.phonebackup.shared.data.PairClient
import io.github.raghavsatyadev.phonebackup.shared.data.PhotoSender
import io.github.raghavsatyadev.phonebackup.shared.data.ServerDiscovery
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.ShareDraft
import io.github.raghavsatyadev.phonebackup.shared.data.ShareQueue
import io.github.raghavsatyadev.phonebackup.shared.data.UploadClient
import io.github.raghavsatyadev.phonebackup.shared.data.authedImageClient
import io.github.raghavsatyadev.phonebackup.shared.data.createHttpClient
import io.github.raghavsatyadev.phonebackup.shared.sample.NoSampleMode
import io.github.raghavsatyadev.phonebackup.shared.sample.SampleMode
import io.ktor.client.HttpClient
import io.github.raghavsatyadev.phonebackup.shared.ui.library.LibraryViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.servers.PairViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.servers.ServersViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.settings.FolderViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.settings.SettingsViewModel
import io.github.raghavsatyadev.phonebackup.shared.ui.share.ShareViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import io.github.raghavsatyadev.phonebackup.shared.update.AppUpdater
import io.github.raghavsatyadev.phonebackup.shared.update.NoAppUpdater

/**
 * [name] is what the PC shows when this device asks to pair; [canSearch] is false on the desktop
 * viewer. [pickFolder] opens a folder chooser (starting at the given path) and returns the pick, or
 * null; only the desktop app has one, so the PC photo folder is never changed from a phone.
 */
class DeviceInfo(val name: String, val canSearch: Boolean, val pickFolder: (suspend (String) -> String?)? = null)

/** The HTTP client the image loader uses for gallery thumbnails; it sends the token in a header. */
val ImageHttp = named("imageHttp")

/**
 * App dependencies, started once by the platform app. Singles are created on first use. In sample
 * mode [httpClient] builds the in-memory sample PC's client instead of a real one.
 */
fun appModule(
  settings: SettingsStore,
  discovery: ServerDiscovery = NoDiscovery,
  deviceName: String = "",
  pickFolder: (suspend (String) -> String?)? = null,
  sample: SampleMode = NoSampleMode,
  updater: AppUpdater = NoAppUpdater,
  httpClient: () -> HttpClient = ::createHttpClient,
) =
  module {
    includes(navigationModule)
    single { settings }
    single { sample }
    single { updater }
    single { DeviceInfo(deviceName, canSearch = discovery !== NoDiscovery, pickFolder) }
    single { httpClient() }
    single(ImageHttp) { authedImageClient(get(), httpClient()) }
    // App-wide scope: work here outlives any screen.
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { UploadClient(get()) }
    single { GalleryClient(get()) }
    single { PairClient(get()) }
    single { NetworkServers(discovery, get()) }
    single {
      val uploads = get<UploadClient>()
      val sender = PhotoSender { config, photo, album, tags, onProgress ->
        uploads
          .upload(config, photo.path, photo.fileName, photo.sizeBytes, album, tags, photo.takenAt) { done, total ->
            if (total > 0) onProgress(done.toFloat() / total)
          }
          .skipped
      }
      ShareQueue(get(), sender) { settings.saveDraft(ShareDraft()) }
    }

    viewModel { ShareViewModel(get(), get(), get()) }
    viewModel { p -> LibraryViewModel(get(), get(), p.get(0)) }
    viewModel { ServersViewModel(get(), get<NetworkServers>().found, get<DeviceInfo>().canSearch) }
    viewModel { p -> SettingsViewModel(get(), get(), p.getOrNull<String>()) }
    viewModel { p -> FolderViewModel(get(), get(), p.get(0), p.get(1)) }
    viewModel { p -> PairViewModel(get(), get(), get<DeviceInfo>().name, p.get(0), p.get(1)) }
  }
