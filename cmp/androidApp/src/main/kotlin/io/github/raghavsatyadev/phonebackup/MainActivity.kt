package io.github.raghavsatyadev.phonebackup

import android.Manifest
import android.app.UiModeManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import android.graphics.Color
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.raghavsatyadev.phonebackup.shared.App
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.OnboardingPermissions
import io.github.raghavsatyadev.appkit.updater.ui.UpdateDialog
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import io.github.raghavsatyadev.appkit.lan.LocalNetworkAccess
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val app
    get() = application as PhoneBackupApp

  // The system file picker, not the photo picker: the photo picker hides the real file
  // names (it reports "<id>.jpg"), and the name is a date clue for photos without EXIF.
  private val picker =
    registerForActivityResult(OpenMultipleDocuments()) { uris -> app.importPhotos(uris.take(MAX_PICK)) }

  private var notificationsGranted by mutableStateOf(true)
  private var notificationsDenied by mutableStateOf(false)
  private var localNetworkGranted by mutableStateOf(true)
  private var localNetworkDenied by mutableStateOf(false)

  private val notificationPermission =
    registerForActivityResult(RequestPermission()) { granted ->
      notificationsGranted = granted
      notificationsDenied = !granted
    }

  // Either answer lets the search start; it only runs when granted.
  private val localNetworkPermission =
    registerForActivityResult(RequestPermission()) { granted ->
      localNetworkGranted = granted || !app.localNetwork.needed
      localNetworkDenied = app.localNetwork.needed && !granted
      app.localNetwork.onAnswered()
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    // Before anything else: plays the animated splash, then swaps in the app theme.
    installSplashScreen()
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    refreshPermissionStates()
    askForNotificationsOnFirstTransfer()
    // Ask in onCreate only for returning users; first-run asks inside the onboarding flow.
    if (app.onboardingCompleted) askForLocalNetwork(firstStart = savedInstanceState == null)
    // On recreation the share was already imported; a relaunch from Recents replays the old intent.
    val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    if (savedInstanceState == null && !fromHistory) handleShare(intent)
    app.updater?.check(manual = false)
    setContent {
      // Tells the system when the first screen is up, so cold-start time to full display is measured.
      var firstContentLoaded by remember { mutableStateOf(false) }
      ReportDrawnWhen { firstContentLoaded }
      App(
        onFirstContent = { firstContentLoaded = true },
        onPickPhotos = { picker.launch(arrayOf("image/*")) },
        onboardingPermissions =
          OnboardingPermissions(
            notificationsNeeded = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            notificationsGranted = notificationsGranted,
            notificationsDenied = notificationsDenied,
            localNetworkNeeded = app.localNetwork.needed,
            localNetworkGranted = localNetworkGranted,
            localNetworkDenied = localNetworkDenied,
            onRequestNotifications = ::requestNotificationsNow,
            onRequestLocalNetwork = ::requestLocalNetworkNow,
            onLocalNetworkAnswered = { app.localNetwork.onAnswered() },
            onOpenAppSettings = ::openAppSettings,
          ),
        // Status and navigation bar icons follow the app's own light/dark choice.
        onDarkChange = { dark ->
          val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
          enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
          // Later cold starts draw the splash in the saved theme, not the system's.
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val night = if (dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
            getSystemService(UiModeManager::class.java).setApplicationNightMode(night)
          }
        },
        overlay = { app.updater?.let { UpdateDialog(it) } },
      )
    }
  }

  override fun onResume() {
    super.onResume()
    refreshPermissionStates()
  }

  private fun refreshPermissionStates() {
    notificationsGranted =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    if (notificationsGranted) notificationsDenied = false
    localNetworkGranted = !app.localNetwork.needed || app.localNetwork.granted()
    if (localNetworkGranted) localNetworkDenied = false
  }

  private fun openAppSettings() {
    startActivity(
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
      }
    )
  }

  private fun requestNotificationsNow() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      notificationsGranted = true
      return
    }
    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
  }

  private fun requestLocalNetworkNow() {
    val access = app.localNetwork
    if (!access.needed || access.granted()) {
      localNetworkGranted = true
      access.onAnswered()
      return
    }
    localNetworkPermission.launch(LocalNetworkAccess.PERMISSION)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleShare(intent)
  }

  private fun handleShare(intent: Intent) {
    val uris: List<Uri> =
      when (intent.action) {
        Intent.ACTION_SEND ->
          listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        Intent.ACTION_SEND_MULTIPLE ->
          IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        else -> emptyList()
      }
    // Some apps only fill ClipData.
    val clip = intent.clipData
    val all =
      if (uris.isEmpty() && clip != null) (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
      else uris
    app.importPhotos(all)
  }

  /** Asks once per screen, when a copy or upload first starts, so the progress bar can show. */
  /** Android 17+: asked once, so the app can find PCs without the system's device picker. */
  private fun askForLocalNetwork(firstStart: Boolean) {
    val access = app.localNetwork
    if (!access.needed || access.granted() || !firstStart) {
      access.onAnswered()
      return
    }
    localNetworkPermission.launch(LocalNetworkAccess.PERMISSION)
  }

  private fun askForNotificationsOnFirstTransfer() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    lifecycleScope.launch {
      app.queue.progress.filterNotNull().first()
      val granted =
        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  private companion object {
    const val MAX_PICK = 100
  }
}
