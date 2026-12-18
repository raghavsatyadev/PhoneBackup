package io.github.raghavsatyadev.phonebackup.shared.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

actual val isDesktop: Boolean = false

actual fun localLanServerAddress(port: Int): String? = null

@Composable
actual fun rememberCopyToClipboard(): (String) -> Boolean {
  val context = LocalContext.current
  return remember(context) {
    { text ->
      runCatching {
          val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return@runCatching false
          clipboard.setPrimaryClip(ClipData.newPlainText("PhoneBackup", text))
          true
        }
        .getOrDefault(false)
    }
  }
}

actual fun folderFreeSpaceBytes(path: String): Long? = null
