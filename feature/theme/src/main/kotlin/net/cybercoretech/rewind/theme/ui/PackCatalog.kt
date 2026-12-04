package net.cybercoretech.rewind.theme.ui

import android.content.Context
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.parsePack
import net.cybercoretech.rewind.theme.validationError

/** Result of loading a pack: either the pack, or Plain plus why [failedId] was not applied. */
sealed interface PackLoad {
    data class Ok(val pack: ThemePack) : PackLoad
    data class Fallback(val pack: ThemePack, val failedId: String, val reason: String) : PackLoad
}

/** Loads theme packs through [read] (`packs/<id>/pack.json` -> JSON text, or null when missing). */
class PackCatalog(private val read: (path: String) -> String?) {

    fun load(id: String): PackLoad {
        if (id == BuiltInPacks.PLAIN.id) return PackLoad.Ok(BuiltInPacks.PLAIN)
        fun fail(reason: String) = PackLoad.Fallback(BuiltInPacks.PLAIN, id, reason)
        if (id !in BuiltInPacks.IDS) return fail("unknown pack id")
        val json = runCatching { read("packs/$id/pack.json") }.getOrNull()
            ?: return fail("pack.json missing")
        val pack = parsePack(json).getOrElse { return fail("parse error: ${it.message ?: "invalid JSON"}") }
        if (pack.id != id) return fail("folder '$id' does not match pack id '${pack.id}'")
        pack.validationError()?.let { return fail(it) }
        return PackLoad.Ok(pack)
    }

    /** Plain first, then the valid bundled packs in [BuiltInPacks.IDS] order. */
    fun all(): List<ThemePack> =
        listOf(BuiltInPacks.PLAIN) + BuiltInPacks.IDS.filter { it != BuiltInPacks.PLAIN.id }
            .mapNotNull { (load(it) as? PackLoad.Ok)?.pack }
}

/** Reads bundled assets; returns null when the asset is missing. */
fun assetReader(context: Context): (String) -> String? = { path ->
    runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }.getOrNull()
}
