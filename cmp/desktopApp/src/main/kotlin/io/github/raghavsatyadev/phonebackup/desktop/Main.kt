package io.github.raghavsatyadev.phonebackup.desktop

import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.raghavsatyadev.appkit.desktop.tray.TrayFlyoutIcons
import io.github.raghavsatyadev.appkit.desktop.tray.TrayFlyoutWindow
import io.github.raghavsatyadev.appkit.desktop.tray.TrayIcon
import io.github.raghavsatyadev.appkit.desktop.tray.TrayMenuItem
import io.github.raghavsatyadev.appkit.desktop.tray.enableWindowsDarkAppMode
import io.github.raghavsatyadev.appkit.desktop.window.AppWindowFrame
import io.github.raghavsatyadev.appkit.desktop.window.SingleInstance
import io.github.raghavsatyadev.appkit.desktop.window.StartAtSignIn
import io.github.raghavsatyadev.appkit.desktop.window.StartupLog
import io.github.raghavsatyadev.appkit.diagnostics.DesktopDiagnosticsPlatform
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.phonebackup.desktop.server.PairingDialog
import io.github.raghavsatyadev.phonebackup.desktop.server.PairingRequests
import io.github.raghavsatyadev.phonebackup.desktop.server.ServerProcess
import io.github.raghavsatyadev.phonebackup.desktop.server.dataDir
import io.github.raghavsatyadev.phonebackup.shared.ViewerApp
import io.github.raghavsatyadev.phonebackup.shared.appModule
import io.github.raghavsatyadev.phonebackup.shared.backup.backupModule
import io.github.raghavsatyadev.phonebackup.shared.data.DesktopKeyValueStore
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.DesktopPairingHost
import io.github.raghavsatyadev.phonebackup.shared.ui.onboarding.PairRequestInfo
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogParent
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.dialogs.openFilePicker
import java.awt.Desktop
import java.awt.KeyboardFocusManager
import java.io.File
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * PhoneBackup for Windows: runs the PhoneBackup server in the background and shows its photos.
 * Closing the window keeps it in the tray (the server keeps taking photos); Quit in the tray menu
 * stops both.
 */
fun main() {
  enableWindowsDarkAppMode()
  val visible = MutableStateFlow(true)
  // PHONEBACKUP_INSTANCE_DIR lets a dev build run beside the installed app.
  val isDev = System.getProperty("phonebackup.variant") == "dev"
  val instanceDir =
    System.getenv("PHONEBACKUP_INSTANCE_DIR")?.let(::File)
      ?: File(dataDir(), if (isDev) "instance-dev" else "instance")
  if (!SingleInstance(instanceDir).acquire(onShow = { visible.value = true })) exitProcess(0)
  // jpackage sets the version in the installed app; a Gradle run has none.
  val version = System.getProperty("jpackage.app-version") ?: "dev"
  DiagnosticsManager.initialize(
    DiagnosticsConfig("PhoneBackup", version, "raghavsatyadev/PhoneBackup"),
    DesktopDiagnosticsPlatform("PhoneBackup"),
  )
  val server = ServerProcess()
  val initialServerUp = server.start()
  if (!initialServerUp)
    System.err.println("The PhoneBackup server did not start; see ${server.logFile}")
  StartAtSignIn("PhoneBackup").removeOldEntry()

  val host =
    runCatching { java.net.InetAddress.getLocalHost().hostName }.getOrNull()
      ?: System.getProperty("user.name").orEmpty()
  // PHONEBACKUP_PREFS_DIR stores preferences in a file inside that folder instead of Java
  // preferences.
  val settings = SettingsStore(DesktopKeyValueStore())
  addThisPc(settings) // after the server is up: it writes the token on first start
  startKoin {
    modules(
      appModule(
        settings,
        deviceName = host,
        pickFolder = { chooseFolder(it, "Folder for photos from phones") },
      ),
      backupModule(
        pickFolder = { chooseFolder(it, "Folder to back the phone up into") },
        pickStatusFile = ::chooseStatusFile,
      ),
    )
  }

  val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  val pairing = PairingRequests(scope).also { it.start() }
  AgentSettingsFolder(settings, GlobalContext.get().get()).start(scope)
  val quits = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val tray =
    TrayIcon.create(
      tooltip = "PhoneBackup",
      menu =
        listOf(
          TrayMenuItem("Open PhoneBackup", TrayFlyoutIcons.OpenWindow) { visible.value = true },
          TrayMenuItem("Quit", TrayFlyoutIcons.Quit, dividerBefore = true) { quits.tryEmit(Unit) },
        ),
      windowClass = "phonebackup.tray",
      onOpen = { visible.value = true },
    )
  if (!tray.available) visible.value = true
  val icon = appIcon()
  try {
    application(exitProcessOnExit = false) {
      val shown by visible.collectAsState()
      val menuRequest by tray.menuRequests.collectAsState()
      var toldAboutTray by remember { mutableStateOf(false) }
      LaunchedEffect(Unit) { quits.collect { exitApplication() } }
      LaunchedEffect(Unit) {
        // A phone asks to pair: say so and bring the window up, where the dialog is.
        var known = emptySet<String>()
        pairing.pending.drop(1).collect { list ->
          val new = list.filter { it.id !in known }
          known = list.map { it.id }.toSet()
          new.firstOrNull()?.let {
            tray.notify(
              "Allow ${it.name.ifBlank { "a phone" }}?",
              "Code ${it.code}. Open PhoneBackup to answer.",
              sound = true,
            )
            visible.value = true
          }
        }
      }

      val themeMode by settings.themeMode.collectAsState()
      menuRequest?.let { request ->
        TrayFlyoutWindow(
          request = request,
          items = tray.menuItems,
          onDismiss = tray::dismissMenu,
          title = "PhoneBackup",
          theme = { content -> AppTheme(dark = themeMode.isDark, content = content) },
        )
      }

      Window(
        onCloseRequest = {
          if (tray.available) {
            visible.value = false
            if (!toldAboutTray) {
              toldAboutTray = true
              tray.notify(
                "PhoneBackup is still running",
                "Phones can keep sending photos. Quit from the tray icon.",
                sound = false,
              )
            }
          } else {
            exitApplication()
          }
        },
        visible = shown,
        title = "PhoneBackup",
        icon = icon,
        state = rememberWindowState(width = 1280.dp, height = 840.dp),
      ) {
        LaunchedEffect(Unit) { StartupLog.firstContentDrawn() }
        LaunchedEffect(shown) {
          if (shown) {
            window.isMinimized = false
            window.toFront()
            window.requestFocus()
          }
        }
        val dark = themeMode.isDark
        val onboardingCompleted by settings.onboardingCompleted.collectAsState()
        var serverUp by remember { mutableStateOf(initialServerUp) }
        var retryingServer by remember { mutableStateOf(false) }
        val uiScope = rememberCoroutineScope()
        val pendingPairs by pairing.pending.collectAsState()
        val lastAllowedName by pairing.lastAllowedName.collectAsState()
        val desktopPairing =
          remember(pendingPairs, lastAllowedName) {
            DesktopPairingHost(
              pendingRequests =
                pendingPairs.map { PairRequestInfo(it.id, it.name, it.code, it.ip) },
              lastPairedPhoneName = lastAllowedName,
              onDecidePair = pairing::decide,
            )
          }
        // AppKit's title bar takes its colours from the surrounding theme.
        AppTheme(dark = dark) {
          AppWindowFrame(title = "PhoneBackup", icon = icon, dark = dark) {
            ViewerApp(desktopPairing = desktopPairing)
            if (onboardingCompleted) {
              AppTheme(dark = dark) { PairingDialog(pairing) }
            }
            if (!serverUp) {
              AppTheme(dark = dark) {
                EnergyDialog(
                  onDismissRequest = {},
                  title = { Text("Local server could not start") },
                  text = {
                    Text(
                      "PhoneBackup could not start its background server. Check the log file or retry." +
                        "\n\nLog: ${server.logFile.absolutePath}"
                    )
                  },
                  confirmButton = {
                    EnergyButton(
                      enabled = !retryingServer,
                      hue = EnergyHue.Aqua,
                      onClick = {
                        retryingServer = true
                        uiScope.launch(Dispatchers.IO) {
                          val started = server.start()
                          if (started) addThisPc(settings)
                          serverUp = started
                          retryingServer = false
                        }
                      },
                    ) {
                      Text(if (retryingServer) "Starting…" else "Retry")
                    }
                  },
                  dismissButton = {
                    EnergyGhostButton(
                      onClick = {
                        runCatching {
                          if (Desktop.isDesktopSupported() && server.logFile.exists()) {
                            Desktop.getDesktop().open(server.logFile)
                          }
                        }
                      }
                    ) {
                      Text("Open log")
                    }
                  },
                )
              }
            }
          }
        }
      }
    }
  } finally {
    scope.cancel()
    tray.close()
    server.stop()
  }
  exitProcess(0)
}

private fun appIcon(): Painter? =
  Thread.currentThread().contextClassLoader.getResourceAsStream("app_icon.png")?.use {
    BitmapPainter(loadImageBitmap(it))
  }

private suspend fun dialogSettings(title: String): FileKitDialogSettings {
  val owner =
    withContext(Dispatchers.Swing) {
      KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
    }
  return FileKitDialogSettings(title = title, parent = owner?.let { FileKitDialogParent.awt(it) })
}

/**
 * The native OS folder picker (Windows 11 Explorer dialog), starting at [start]; null when
 * cancelled.
 */
private suspend fun chooseFolder(start: String, title: String): String? {
  val initial =
    File(start).takeIf { it.isDirectory } ?: File(start).parentFile?.takeIf { it.isDirectory }
  return FileKit.openDirectoryPicker(
      directory = initial?.let(::PlatformFile),
      dialogSettings = dialogSettings(title),
    )
    ?.file
    ?.absolutePath
}

/** The native OS file picker for a saved `phonebackup_status.json`; null when cancelled. */
private suspend fun chooseStatusFile(): String? =
  FileKit.openFilePicker(
      type = FileKitType.File(setOf("json")),
      dialogSettings = dialogSettings("Open a backup status file"),
    )
    ?.file
    ?.absolutePath
