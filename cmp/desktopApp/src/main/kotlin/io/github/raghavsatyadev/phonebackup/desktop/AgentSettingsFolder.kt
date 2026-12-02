package io.github.raghavsatyadev.phonebackup.desktop

import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsStore
import io.github.raghavsatyadev.phonebackup.shared.data.SettingsTransfer
import io.github.raghavsatyadev.phonebackup.shared.data.UploadClient
import io.github.raghavsatyadev.phonebackup.shared.data.UploadDirSetting
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lets an AI agent read and set every setting of the PC app through files in the PhoneBackup
 * config folder (`%APPDATA%\phonebackup` on Windows), the same folder the server keeps its token in:
 * - `settings-import.json`, written by the agent, is applied within a few seconds, then renamed to
 *   `settings-import.applied.json`.
 * - `settings-import.result.json` says what was applied, ignored or rejected.
 * - `settings.current.json` holds every setting, rewritten at start and after each import.
 *
 * See `docs/agent-settings.md`.
 */
class AgentSettingsFolder(settings: SettingsStore, client: UploadClient) {
  private val dir = configDir()?.let { File(it, "phonebackup") }
  private val transfer = SettingsTransfer(settings, ServerFolder(client))

  fun start(scope: CoroutineScope) {
    val dir = dir ?: return
    scope.launch(Dispatchers.IO) {
      writeCurrent(dir)
      while (isActive) {
        val drop = File(dir, IMPORT)
        if (drop.isFile) {
          val result = runCatching { transfer.importJson(drop.readText()) }
            .getOrElse { "{\"ok\": false, \"applied\": [], \"ignored\": [], \"errors\": [\"${it.message.orEmpty().replace("\"", "'")}\"]}" }
          File(dir, RESULT).writeText(result)
          val applied = File(dir, APPLIED)
          applied.delete()
          if (!drop.renameTo(applied)) drop.delete()
          writeCurrent(dir)
        }
        delay(POLL_MS)
      }
    }
  }

  private suspend fun writeCurrent(dir: File) {
    runCatching {
      dir.mkdirs()
      File(dir, CURRENT).writeText(transfer.exportJson())
    }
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

  private companion object {
    const val IMPORT = "settings-import.json"
    const val APPLIED = "settings-import.applied.json"
    const val RESULT = "settings-import.result.json"
    const val CURRENT = "settings.current.json"
    const val POLL_MS = 3_000L
  }
}
