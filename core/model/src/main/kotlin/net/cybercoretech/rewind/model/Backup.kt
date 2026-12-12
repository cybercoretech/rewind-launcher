package net.cybercoretech.rewind.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import net.cybercoretech.rewind.catalog.allAppKeys

/** The `format` value that marks a Rewind backup file. */
const val BACKUP_FORMAT = "rewind-backup"

/** The newest backup file version this build reads and the one it writes. */
const val BACKUP_VERSION = 1

/** What reading a backup file gave. */
sealed interface BackupRead {
    data class Ok(val config: RewindConfig, val created: String?) : BackupRead
    /** Not JSON, or JSON that is neither a backup nor a saved config. */
    data object NotABackup : BackupRead
    /** Written by a newer Rewind: a newer file version, or settings this build doesn't know. */
    data object Newer : BackupRead
    data class Damaged(val reason: String) : BackupRead
}

/** What a backup holds, shown before it replaces the setup. [missing]: its apps not installed here, in config order. */
data class BackupSummary(val created: String?, val pages: Int, val dockApps: Int, val missing: List<AppKey>, val themes: Int = 0)

/** The backup file for [config]: `{"format","version","created","app","config"}`. */
fun encodeBackup(config: RewindConfig, created: String, app: String): String = JsonObject(
    mapOf(
        "format" to JsonPrimitive(BACKUP_FORMAT),
        "version" to JsonPrimitive(BACKUP_VERSION),
        "created" to JsonPrimitive(created),
        "app" to JsonPrimitive(app),
        "config" to RewindJson.encodeToJsonElement(RewindConfig.serializer(), config),
    ),
).toString()

private val Lenient = Json(from = RewindJson) { ignoreUnknownKeys = true }

/** Reads a backup file, or a bare `config.json` copied by hand. */
fun decodeBackup(text: String): BackupRead {
    val root = runCatching { RewindJson.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return BackupRead.NotABackup
    val config: JsonElement
    val created: String?
    if ("format" in root) {
        if ((root["format"] as? JsonPrimitive)?.contentOrNull != BACKUP_FORMAT) return BackupRead.NotABackup
        val version = (root["version"] as? JsonPrimitive)?.intOrNull ?: return BackupRead.Damaged("no version")
        if (version > BACKUP_VERSION) return BackupRead.Newer
        config = root["config"] as? JsonObject ?: return BackupRead.Damaged("no config")
        created = runCatching { root["created"]?.jsonPrimitive?.contentOrNull }.getOrNull()
    } else {
        if ("pages" !in root || "homePageId" !in root) return BackupRead.NotABackup
        config = root
        created = null
    }
    val reason = try {
        val decoded = RewindJson.decodeFromJsonElement(RewindConfig.serializer(), config)
        if (decoded.schema != 1) "unsupported schema ${decoded.schema}"
        else decoded.validationError() ?: return BackupRead.Ok(decoded, created)
    } catch (e: Exception) {
        // A strict read failed: if ignoring unknown keys reads it, a newer build wrote settings this one doesn't know.
        if (runCatching { Lenient.decodeFromJsonElement(RewindConfig.serializer(), config) }.isSuccess) return BackupRead.Newer
        e.message ?: e.javaClass.simpleName
    }
    return BackupRead.Damaged(reason)
}

fun RewindConfig.backupSummary(created: String?, isInstalled: (AppKey) -> Boolean): BackupSummary =
    BackupSummary(created, pages.size, dock.size, allAppKeys().filterNot(isInstalled), customPacks.size)
