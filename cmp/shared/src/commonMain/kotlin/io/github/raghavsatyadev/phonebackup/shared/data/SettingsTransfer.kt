package io.github.raghavsatyadev.phonebackup.shared.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** The PC app's upload folder, kept by the PhoneBackup server; absent on the phone. */
interface UploadDirSetting {
  suspend fun get(): String

  /** Saves [path]; returns an error message, or null when it was saved. */
  suspend fun set(path: String): String?
}

/**
 * Every PhoneBackup setting as one JSON document, so an AI agent can read or set all of them at
 * once. The format is published as `docs/settings.schema.json`; see `docs/agent-settings.md`.
 *
 * Import applies only the fields present: `servers` replaces the whole list of saved PCs, and
 * `uploadDir` (PC app only) moves where photos from phones are saved. A bad field is reported and
 * skipped, the rest still apply; unknown keys are reported as ignored.
 */
class SettingsTransfer(private val store: SettingsStore, private val uploadDir: UploadDirSetting? = null) {

  suspend fun exportJson(): String {
    val dir = uploadDir?.let { runCatching { it.get() }.getOrNull() }
    return json.encodeToString(
      JsonObject.serializer(),
      buildJsonObject {
        put("\$schema", SCHEMA_URL)
        put("schemaVersion", SCHEMA_VERSION)
        put("app", APP_ID)
        val list = store.servers.value
        val activeId = list.active?.localId
        put(
          "servers",
          JsonArray(
            list.servers.map { s ->
              buildJsonObject {
                put("name", s.name)
                put("address", s.address)
                put("token", s.token)
                put("serverId", s.serverId)
                put("active", s.localId == activeId)
              }
            }
          ),
        )
        dir?.let { put("uploadDir", it) }
      },
    )
  }

  /** Applies [text] and returns the result document as JSON. */
  suspend fun importJson(text: String): String {
    val root =
      try {
        json.parseToJsonElement(text).jsonObject
      } catch (e: Exception) {
        return result(emptyList(), emptyList(), listOf("Not a valid settings file: ${e.message}"))
      }
    val known = if (uploadDir == null) BASE_KEYS else BASE_KEYS + "uploadDir"
    val ignored = (root.keys - known).toList()
    val applied = mutableListOf<String>()
    val errors = mutableListOf<String>()
    val app = (root["app"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: APP_ID
    if (app != APP_ID) return result(emptyList(), ignored, listOf("This file is for \"$app\""))

    root["servers"]?.let { value ->
      val parsed = parseServers(value)
      if (parsed == null) {
        errors += "servers: must be a list of {\"address\", \"token\", \"name\"?, \"serverId\"?, \"active\"?}"
      } else {
        store.update { old -> replaceServers(old, parsed) }
        applied += "servers"
      }
    }
    val dir = uploadDir
    root["uploadDir"]?.takeIf { dir != null }?.let { value ->
      val path = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
      val error = if (path.isNullOrBlank()) "must be a full folder path" else dir!!.set(path)
      if (error == null) applied += "uploadDir" else errors += "uploadDir: $error"
    }
    return result(applied, ignored, errors)
  }

  private class Entry(val server: SavedServer, val active: Boolean)

  private fun parseServers(value: JsonElement): List<Entry>? {
    val items = value as? JsonArray ?: return null
    return items.map { item ->
      val o = item as? JsonObject ?: return null
      val address = o.str("address")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
      val token = o.str("token")?.trim() ?: return null
      val active = o["active"]?.let { a -> (a as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull ?: return null } ?: false
      Entry(
        SavedServer(
          name = o.str("name")?.trim().orEmpty(),
          address = address,
          token = token,
          serverId = o.str("serverId")?.trim().orEmpty(),
        ),
        active,
      )
    }
  }

  /** The new list keeps the local ids of PCs already saved, matched by PC id or address. */
  private fun replaceServers(old: ServerList, entries: List<Entry>): ServerList {
    val used = mutableSetOf<String>()
    val servers =
      entries.map { e ->
        val s = e.server
        val match =
          old.servers.firstOrNull { it.localId !in used && s.serverId.isNotBlank() && it.serverId == s.serverId }
            ?: old.servers.firstOrNull { it.localId !in used && it.address == s.address }
        val kept = if (match == null) s else s.copy(localId = match.localId)
        used += kept.localId
        kept
      }
    val activeIndex = entries.indexOfFirst { it.active }
    val activeId =
      if (activeIndex >= 0) servers[activeIndex].localId
      else old.activeId?.takeIf { id -> servers.any { it.localId == id } } ?: servers.firstOrNull()?.localId
    return ServerList(servers, activeId)
  }

  private fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

  private fun result(applied: List<String>, ignored: List<String>, errors: List<String>): String =
    json.encodeToString(
      JsonObject.serializer(),
      buildJsonObject {
        put("ok", errors.isEmpty())
        put("applied", JsonArray(applied.map(::JsonPrimitive)))
        put("ignored", JsonArray(ignored.map(::JsonPrimitive)))
        put("errors", JsonArray(errors.map(::JsonPrimitive)))
      },
    )

  private companion object {
    const val SCHEMA_VERSION = 1
    const val APP_ID = "phonebackup"
    const val SCHEMA_URL = "https://raw.githubusercontent.com/raghavsatyadev/PhoneBackup/master/docs/settings.schema.json"
    val BASE_KEYS = setOf("\$schema", "schemaVersion", "app", "servers")
    val json = Json { prettyPrint = true }
  }
}
