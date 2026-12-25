package io.github.raghavsatyadev.phonebackup.shared.data

import java.io.File
import java.util.Properties
import java.util.prefs.Preferences

/**
 * Settings in the user's Java preferences (the registry on Windows), or in a `preferences.properties`
 * file inside [prefsDir] when set (via `PHONEBACKUP_PREFS_DIR` for isolated profiles).
 */
class DesktopKeyValueStore(
  private val prefsDir: File? = System.getenv(ENV_PREFS_DIR)?.takeIf { it.isNotBlank() }?.let(::File),
) : KeyValueStore {
  private val prefs: Preferences? =
    if (prefsDir == null) Preferences.userRoot().node(PREFS_NODE) else null
  private val lock = Any()
  private val fileProps: Properties? = prefsDir?.let(::loadProps)

  override fun get(key: String): String? =
    synchronized(lock) {
      if (prefs != null) prefs.get(key, null) else fileProps?.getProperty(key)
    }

  override fun put(values: Map<String, String>) {
    synchronized(lock) {
      if (prefs != null) {
        values.forEach { (k, v) -> prefs.put(k, v) }
        prefs.flush()
      } else {
        val props = fileProps ?: return
        values.forEach { (k, v) -> props.setProperty(k, v) }
        saveProps(checkNotNull(prefsDir), props)
      }
    }
  }

  private fun loadProps(dir: File): Properties {
    val file = File(dir, PREFS_FILE)
    val props = Properties()
    if (file.isFile) {
      runCatching { file.inputStream().use { props.load(it) } }
    }
    return props
  }

  private fun saveProps(dir: File, props: Properties) {
    dir.mkdirs()
    val target = File(dir, PREFS_FILE)
    val tmp = File(dir, "$PREFS_FILE.tmp")
    tmp.outputStream().use { props.store(it, "PhoneBackup desktop preferences") }
    if (!tmp.renameTo(target)) {
      target.delete()
      if (!tmp.renameTo(target)) {
        tmp.copyTo(target, overwrite = true)
        tmp.delete()
      }
    }
  }

  companion object {
    const val ENV_PREFS_DIR = "PHONEBACKUP_PREFS_DIR"
    private const val PREFS_NODE = "io/github/raghavsatyadev/phonebackup"
    private const val PREFS_FILE = "preferences.properties"
  }
}
