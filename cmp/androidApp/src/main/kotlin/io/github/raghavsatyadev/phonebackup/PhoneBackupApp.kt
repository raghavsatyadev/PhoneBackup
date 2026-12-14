package io.github.raghavsatyadev.phonebackup

import android.app.Activity
import android.app.Application
import android.net.Uri
import android.net.nsd.NsdManager
import android.os.Build
import android.provider.Settings
import android.os.Bundle
import io.github.raghavsatyadev.diagnostics.AndroidDiagnosticsPlatform
import io.github.raghavsatyadev.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.phonebackup.discovery.LocalNetworkAccess
import io.github.raghavsatyadev.phonebackup.discovery.NsdDiscovery
import io.github.raghavsatyadev.phonebackup.shared.appModule
import io.github.raghavsatyadev.phonebackup.shared.sample.sampleAppModule
import org.koin.core.module.Module
import io.github.raghavsatyadev.phonebackup.shared.data.ShareQueue
import kotlinx.coroutines.CoroutineScope
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import io.github.raghavsatyadev.phonebackup.shared.data.AndroidPhotoImporter
import io.github.raghavsatyadev.phonebackup.shared.data.AndroidKeyValueStore
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsTransfer
import io.github.raghavsatyadev.phonebackup.transfer.TransferNotifications
import io.github.raghavsatyadev.phonebackup.transfer.TransferService
import io.github.raghavsatyadev.phonebackup.update.GitHubUpdater
import io.github.raghavsatyadev.phonebackup.shared.update.NoAppUpdater
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class PhoneBackupApp : Application(), KoinComponent {
  val queue: ShareQueue by inject()
  private val scope: CoroutineScope by inject()

  lateinit var localNetwork: LocalNetworkAccess
    private set

  /** Null in the Play build and in sample mode (which never touches the network). */
  var updater: GitHubUpdater? = null
    private set

  private lateinit var importer: AndroidPhotoImporter
  private var startedActivities = 0

  override fun onCreate() {
    super.onCreate()
    localNetwork = LocalNetworkAccess(this)
    val sample = AndroidSampleMode(this)
    // Early, so an opted-in crash in the start-up below is kept. Sample mode never prompts, nor do
    // the profile and benchmark builds, whose UI journeys the dialog would block.
    val automated = listOf("benchmark", "nonMinified").any { BuildConfig.BUILD_TYPE.startsWith(it) }
    DiagnosticsManager.initialize(
      DiagnosticsConfig("PhoneBackup", BuildConfig.VERSION_NAME, "raghavsatyadev/PhoneBackup"),
      AndroidDiagnosticsPlatform(this),
      promptOnFirstRun = !sample.active && !automated,
    )
    if (BuildConfig.SELF_UPDATE_ENABLED && !sample.active) updater = GitHubUpdater(this)
    startKoin { modules(if (sample.active) sampleModule(sample) else realModule(sample)) }
    importer = AndroidPhotoImporter(this, if (sample.active) AndroidSampleMode.INCOMING_FOLDER else "incoming")
    TransferNotifications.createChannels(this)
    registerActivityLifecycleCallbacks(VisibilityTracker())
    if (!sample.active) {
      val transfer = SettingsTransfer(get<SettingsStore>())
      registerActivityLifecycleCallbacks(AgentSettingsDrop(this, scope, { transfer.exportJson() }, { transfer.importJson(it) }))
    }
    // Restoring isn't a transfer: no progress, so no service.
    scope.launch { queue.add(importer.restore()) }
    // Any copy or upload (always started by the user while the app is open) gets the
    // foreground service and its progress notification.
    scope.launch {
      queue.progress.map { it != null }.distinctUntilChanged().collect { busy ->
        if (busy) TransferService.start(this@PhoneBackupApp)
      }
    }
    // The screen shows its own message; the notification is for when the app is closed.
    scope.launch {
      queue.summaries.collect { if (startedActivities == 0) TransferNotifications.postSummary(this@PhoneBackupApp, it) }
    }
  }

  private fun realModule(sample: AndroidSampleMode) =
    appModule(
      settings = SettingsStore(AndroidKeyValueStore(this)),
      discovery = NsdDiscovery(getSystemService(NsdManager::class.java), localNetwork),
      deviceName = deviceName(),
      sample = sample,
      updater = updater ?: NoAppUpdater,
    )

  /** The made-up PC: no network at all (see SampleServer). */
  private fun sampleModule(sample: AndroidSampleMode): Module = sampleAppModule(sample, deviceName())

  /** The name the user gave the phone (shown on the PC when pairing), else the model. */
  private fun deviceName(): String =
    Settings.Global.getString(contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL

  fun importPhotos(uris: List<Uri>) {
    if (uris.isEmpty()) return
    scope.launch { queue.add(queue.copying(uris.size) { report -> importer.import(uris, report) }) }
  }

  private inner class VisibilityTracker : ActivityLifecycleCallbacks {
    override fun onActivityStarted(activity: Activity) {
      startedActivities++
    }

    override fun onActivityStopped(activity: Activity) {
      startedActivities--
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityResumed(activity: Activity) {}

    override fun onActivityPaused(activity: Activity) {}

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {}
  }
}
