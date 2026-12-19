package io.github.raghavsatyadev.phonebackup.desktop.server

import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A phone asking to pair, as the server's backup API lists it. */
@Serializable
data class PairRequest(val id: String, val name: String = "", val code: String = "", val ip: String = "")

/**
 * Phones waiting for "Allow this phone?", read from the local server's backup API (which only
 * answers this PC). Polls every 2 s, so the app can ask even while the window is hidden.
 */
class PairingRequests(private val scope: CoroutineScope) {
  private val _pending = MutableStateFlow<List<PairRequest>>(emptyList())
  val pending: StateFlow<List<PairRequest>> = _pending

  private val _lastAllowedName = MutableStateFlow<String?>(null)
  val lastAllowedName: StateFlow<String?> = _lastAllowedName

  private val _lastError = MutableStateFlow<String?>(null)
  val lastError: StateFlow<String?> = _lastError

  fun start() {
    scope.launch(Dispatchers.IO) {
      while (isActive) {
        fetch()?.let { _pending.value = it }
        delay(POLL_MS)
      }
    }
  }

  /** Answers a request; restores it and sets [lastError] if the local server rejects the call. */
  fun decide(id: String, allow: Boolean) {
    val previous = _pending.value
    val target = previous.firstOrNull { it.id == id }
    _lastError.value = null
    _pending.value = previous.filterNot { it.id == id }
    scope.launch(Dispatchers.IO) {
      val ok = post("/api/pair/decide", """{"id":${Json.encodeToString(id)},"allow":$allow}""")
      if (ok) {
        if (allow && target != null) {
          _lastAllowedName.value = target.name.ifBlank { target.ip }
        }
      } else {
        _pending.value = previous
        _lastError.value = "Could not reach the local server to respond to the pairing request."
      }
    }
  }

  private fun fetch(): List<PairRequest>? {
    val c = runCatching { open("/api/pair/pending") }.getOrNull() ?: return null
    return try {
      if (c.responseCode != 200) {
        c.errorStream?.use { it.readBytes() }
        null
      } else {
        c.inputStream.bufferedReader().use { json.decodeFromString<List<PairRequest>>(it.readText()) }
      }
    } catch (_: Exception) {
      null
    } finally {
      c.disconnect()
    }
  }

  private suspend fun post(path: String, body: String): Boolean =
    withContext(Dispatchers.IO) {
      val c = runCatching { open(path) }.getOrNull() ?: return@withContext false
      try {
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.outputStream.use { it.write(body.toByteArray()) }
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        stream?.use { it.readBytes() }
        code in 200..299
      } catch (_: Exception) {
        false
      } finally {
        c.disconnect()
      }
    }

  private fun open(path: String) =
    (URI("http://127.0.0.1:$DASHBOARD_PORT$path").toURL().openConnection() as HttpURLConnection).apply {
      connectTimeout = 1000
      readTimeout = 2000
    }

  private companion object {
    const val DASHBOARD_PORT = 9876
    const val POLL_MS = 2000L
    val json = Json { ignoreUnknownKeys = true }
  }
}
