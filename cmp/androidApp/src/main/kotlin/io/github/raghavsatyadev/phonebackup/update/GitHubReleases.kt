package io.github.raghavsatyadev.phonebackup.update

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** The APK attached to a GitHub release. [version] is the tag without its leading "v". */
data class AppRelease(val version: String, val apkUrl: String, val apkSize: Long)

/** The latest published (not draft or pre-release) release of this app. */
object GitHubReleases {
  private const val LATEST =
    "https://api.github.com/repos/raghavsatyadev/PhoneBackup/releases/latest"
  private const val TIMEOUT_MS = 15_000

  /** Null when nothing is published yet or the latest release has no APK. */
  suspend fun latest(): AppRelease? =
    withContext(Dispatchers.IO) {
      val connection = open(LATEST)
      try {
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        when (val code = connection.responseCode) {
          HttpURLConnection.HTTP_OK ->
            parse(connection.inputStream.bufferedReader().use { it.readText() })
          HttpURLConnection.HTTP_NOT_FOUND -> null
          else -> throw IOException("GitHub answered HTTP $code")
        }
      } finally {
        connection.disconnect()
      }
    }

  /** Downloads [release] into [folder], replacing older downloads; [onProgress] gets 0..1. */
  suspend fun download(release: AppRelease, folder: File, onProgress: (Float) -> Unit): File =
    withContext(Dispatchers.IO) {
      folder.mkdirs()
      folder.listFiles()?.forEach { it.delete() }
      val partial = File(folder, "update.apk.part")
      val connection = open(release.apkUrl)
      try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
          throw IOException("Download answered HTTP ${connection.responseCode}")
        }
        var done = 0L
        connection.inputStream.use { input ->
          partial.outputStream().use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
              ensureActive()
              val read = input.read(buffer)
              if (read < 0) break
              output.write(buffer, 0, read)
              done += read
              if (release.apkSize > 0) {
                onProgress((done.toFloat() / release.apkSize).coerceAtMost(1f))
              }
            }
          }
        }
        if (release.apkSize > 0 && done != release.apkSize) throw IOException("Incomplete download")
        val apk = File(folder, "update.apk")
        if (!partial.renameTo(apk)) throw IOException("Could not save the download")
        apk
      } finally {
        connection.disconnect()
      }
    }

  /** True when dotted version [candidate] is higher than [current]; missing parts count as 0. */
  fun isNewer(candidate: String, current: String): Boolean {
    val new = numbers(candidate)
    val old = numbers(current)
    for (i in 0 until maxOf(new.size, old.size)) {
      val difference = new.getOrElse(i) { 0 }.compareTo(old.getOrElse(i) { 0 })
      if (difference != 0) return difference > 0
    }
    return false
  }

  private fun numbers(version: String): List<Int> =
    version.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }

  private fun open(url: String): HttpURLConnection =
    (URL(url).openConnection() as HttpURLConnection).apply {
      connectTimeout = TIMEOUT_MS
      readTimeout = TIMEOUT_MS
      // GitHub rejects API requests without one.
      setRequestProperty("User-Agent", "PhoneBackup-Android")
    }

  private fun parse(body: String): AppRelease? {
    val json = JSONObject(body)
    val assets = json.getJSONArray("assets")
    val apk =
      (0 until assets.length())
        .map { assets.getJSONObject(it) }
        .firstOrNull { it.getString("name").endsWith(".apk", ignoreCase = true) } ?: return null
    return AppRelease(
      version = json.getString("tag_name").removePrefix("v"),
      apkUrl = apk.getString("browser_download_url"),
      apkSize = apk.optLong("size"),
    )
  }
}
