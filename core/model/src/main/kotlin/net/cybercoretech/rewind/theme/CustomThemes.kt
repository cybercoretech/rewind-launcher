package net.cybercoretech.rewind.theme

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.RewindJson

/** One of the owner's themes: the pack and the id of the theme it was copied from. */
@Serializable
data class CustomPack(val pack: ThemePack, val basedOn: String)

/** A stored custom theme as this build reads it. [index] is its place in [RewindConfig.customPacks]. */
sealed interface CustomEntry {
    val index: Int

    data class Usable(override val index: Int, val custom: CustomPack) : CustomEntry
    /** Decodes, but can't be used: fails the readability rules, has a bad id, or repeats another theme's id. */
    data class NeedsFixing(override val index: Int, val custom: CustomPack, val reason: String) : CustomEntry
    /** Can't be decoded by this build (a newer build's field, value or schema). Kept byte for byte. */
    data class Unreadable(override val index: Int, val raw: JsonElement) : CustomEntry
}

const val CUSTOM_THEME_LIMIT = 20
const val THEME_NAME_MAX = 32
const val SAME_ID_REASON = "Same id as another theme"

private val CUSTOM_ID_RE = Regex("my-[0-9a-f]{8}")

fun RewindConfig.customEntries(): List<CustomEntry> {
    val seen = BuiltInPacks.IDS.toMutableSet()
    return customPacks.mapIndexed { i, raw ->
        val custom = runCatching { RewindJson.decodeFromJsonElement(CustomPack.serializer(), raw) }.getOrNull()
            ?.takeIf { it.pack.schema <= PACK_SCHEMA }
            ?: return@mapIndexed CustomEntry.Unreadable(i, raw)
        val id = custom.pack.id
        when {
            id in seen -> CustomEntry.NeedsFixing(i, custom, SAME_ID_REASON)
            !CUSTOM_ID_RE.matches(id) -> CustomEntry.NeedsFixing(i, custom, "theme id '$id' is not my-<8 hex>")
            else -> {
                val error = custom.pack.validationError()
                if (error != null) CustomEntry.NeedsFixing(i, custom, error)
                else CustomEntry.Usable(i, custom).also { seen += id }
            }
        }
    }
}

fun RewindConfig.usableCustomPack(id: String): ThemePack? =
    customEntries().firstNotNullOfOrNull { (it as? CustomEntry.Usable)?.custom?.pack?.takeIf { p -> p.id == id } }

/** A fresh `my-xxxxxxxx` id not in [taken]; [random] supplies 32-bit values. */
fun newCustomThemeId(taken: Set<String>, random: () -> Int): String {
    while (true) {
        val id = "my-%08x".format(random())
        if (id !in taken) return id
    }
}

/** Ids already used by built-ins and by every stored entry this build can read an id from. */
fun RewindConfig.takenThemeIds(): Set<String> = BuiltInPacks.IDS.toSet() + customPacks.mapNotNull(::entryId)

/** The pack id of a raw entry, read without decoding the whole entry. */
private fun entryId(raw: JsonElement): String? =
    (((raw as? JsonObject)?.get("pack") as? JsonObject)?.get("id") as? JsonPrimitive)?.contentOrNull

private fun encode(custom: CustomPack): JsonElement = RewindJson.encodeToJsonElement(CustomPack.serializer(), custom)

/** Adds a copy of [source] under [newId] named [copyName]; null at [CUSTOM_THEME_LIMIT]. */
fun RewindConfig.duplicateTheme(source: ThemePack, newId: String, copyName: String): RewindConfig? {
    if (customPacks.size >= CUSTOM_THEME_LIMIT) return null
    return copy(customPacks = customPacks + encode(CustomPack(source.copy(id = newId, name = copyName), source.id)))
}

/**
 * Stores [pack] and uses it. It replaces the readable entry with its id (keeping that entry's `basedOn`), or is
 * appended with [basedOn] when there is none (a new copy saved for the first time).
 */
fun RewindConfig.saveTheme(pack: ThemePack, basedOn: String? = null): RewindConfig {
    require(pack.validationError() == null) { "only a readable theme can be saved" }
    val existing = customEntries().firstOrNull { it.idOrNull() == pack.id && it !is CustomEntry.Unreadable }
    val list = if (existing != null) {
        val keep = when (existing) {
            is CustomEntry.Usable -> existing.custom.basedOn
            is CustomEntry.NeedsFixing -> existing.custom.basedOn
            is CustomEntry.Unreadable -> error("unreachable")
        }
        customPacks.toMutableList().also { it[existing.index] = encode(CustomPack(pack, keep)) }
    } else {
        customPacks + encode(CustomPack(pack, basedOn ?: BuiltInPacks.PLAIN.id))
    }
    return copy(customPacks = list, packId = pack.id)
}

/** Renames a readable theme; the name is trimmed and cut to [THEME_NAME_MAX] characters. Null when blank. */
fun RewindConfig.renameTheme(id: String, name: String): RewindConfig? {
    val clean = name.trim().take(THEME_NAME_MAX).trim()
    if (clean.isEmpty()) return null
    val entry = customEntries().firstOrNull { it.idOrNull() == id && it !is CustomEntry.Unreadable } ?: return this
    val custom = when (entry) {
        is CustomEntry.Usable -> entry.custom
        is CustomEntry.NeedsFixing -> entry.custom
        is CustomEntry.Unreadable -> return this
    }
    return copy(customPacks = customPacks.toMutableList().also { it[entry.index] = encode(custom.copy(pack = custom.pack.copy(name = clean))) })
}

/**
 * Removes the first entry with [id], readable or not. If it was in use, [RewindConfig.packId] becomes the theme it
 * was copied from when that still resolves, else Plain.
 */
fun RewindConfig.deleteTheme(id: String): RewindConfig = deleteThemeAt(customPacks.indexOfFirst { entryId(it) == id })

/** [deleteTheme] by place in [RewindConfig.customPacks], for an entry this build can't read an id from. */
fun RewindConfig.deleteThemeAt(index: Int): RewindConfig {
    if (index !in customPacks.indices) return this
    val id = entryId(customPacks[index])
    val basedOn = (customEntries()[index] as? CustomEntry.Usable)?.custom?.basedOn
        ?: (customEntries()[index] as? CustomEntry.NeedsFixing)?.custom?.basedOn
    val left = copy(customPacks = customPacks.filterIndexed { i, _ -> i != index })
    if (id == null || packId != id) return left
    val fallback = basedOn?.takeIf { it in BuiltInPacks.IDS || left.usableCustomPack(it) != null } ?: BuiltInPacks.PLAIN.id
    return left.copy(packId = fallback)
}

private fun CustomEntry.idOrNull(): String? = when (this) {
    is CustomEntry.Usable -> custom.pack.id
    is CustomEntry.NeedsFixing -> custom.pack.id
    is CustomEntry.Unreadable -> null
}

/** The id an unreadable entry was stored under, when it has one. */
val CustomEntry.Unreadable.storedId: String? get() = entryId(raw)

/** The name an unreadable entry was stored under, when it has one. */
val CustomEntry.Unreadable.storedName: String?
    get() = (((raw as? JsonObject)?.get("pack") as? JsonObject)?.get("name") as? JsonPrimitive)?.contentOrNull

/**
 * Undoes one delete: [raw] goes back at [index] (or the end, if the list got shorter) in the *current* list, so changes
 * made meanwhile survive. [RewindConfig.packId] goes back to [packIdBefore] only if the delete changed it and it is
 * still the fallback the delete chose ([packIdAfter]).
 */
fun RewindConfig.undoDeleteTheme(raw: JsonElement, index: Int, packIdBefore: String, packIdAfter: String): RewindConfig {
    val list = customPacks.toMutableList().also { it.add(index.coerceIn(0, it.size), raw) }
    val pack = if (packIdBefore != packIdAfter && packId == packIdAfter) packIdBefore else packId
    return copy(customPacks = list, packId = pack)
}
