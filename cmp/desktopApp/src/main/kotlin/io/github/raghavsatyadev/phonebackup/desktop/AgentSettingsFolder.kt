package io.github.raghavsatyadev.phonebackup.desktop

import io.github.raghavsatyadev.appkit.settings.AgentSettingsFolder as DropFolder
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsTransfer
import io.github.raghavsatyadev.phonebackup.shared.data.UploadClient
import io.github.raghavsatyadev.phonebackup.shared.data.UploadDirSetting
import java.io.File
import kotlinx.coroutines.CoroutineScope

/**
 * Lets an AI agent read and set every setting of the PC app through files in the PhoneBackup
 * config folder (`%APPDATA%\phonebackup` on Windows), the same folder the server keeps its token in:
 * - `settings-import.json`, written by the agent, is applied within a few seconds, then
 *   deleted.
 * - `settings-import.result.json` says what was applied, ignored or rejected.
 * - `settings-export.request`, an empty file made by the agent, makes the app write every setting to
 *   `settings.current.json`, which is deleted about a minute later.
 *
 * See `docs/agent-settings.md`.
 */
class AgentSettingsFolder(settings: SettingsStore, client: UploadClient) {
  private val dir = configDir()?.let { File(it, "phonebackup") }
  private val transfer = SettingsTransfer(settings, ServerFolder(client))

  /** Watches the drop folder through AppKit's [DropFolder]; nothing where there is no config dir. */
  fun start(scope: CoroutineScope) {
    val dir = dir ?: return
    DropFolder(dir, exportJson = { transfer.exportJson() }, importJson = { transfer.importJson(it) }).start(scope)
  }

  /** The photo folder, through the server on this PC (it only takes the change from this PC). */
  private class ServerFolder(private val client: UploadClient) : UploadDirSetting {
    override suspend fun get(): String = client.folder(local()).path

    override suspend fun set(path: String): String? =
      runCatching { client.setFolder(local(), path) }.exceptionOrNull()?.let { it.message ?: "could not change it" }

    private fun local(): ServerConfig {
      val token = configDir()?.let { File(it, "phonebackup/upload_token") }
        ?.let { runCatching { it.readText().trim() }.getOrNull() }.orEmpty()
      return ServerConfig("127.0.0.1:${ServerConfig.DEFAULT_PORT}", token)
    }
  }
}
