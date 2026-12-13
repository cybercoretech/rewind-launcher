package net.cybercoretech.rewind.exports

import android.content.Context
import androidx.core.content.edit
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.CustomEntry
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.customEntries
import net.cybercoretech.rewind.theme.usableCustomPack
import net.cybercoretech.rewind.theme.ui.PackLoad

/** The theme each Rewind widget on another launcher was given when it was added, by app widget id. */
class ExportThemes(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("export-themes", Context.MODE_PRIVATE)

    fun packId(widgetId: Int): String? = prefs.getString(widgetId.toString(), null)

    fun set(widgetId: Int, packId: String) {
        prefs.edit { putString(widgetId.toString(), packId) }
    }

    /** Forgets the themes of widgets that were removed. */
    fun clear(widgetIds: IntArray) {
        prefs.edit { widgetIds.forEach { remove(it.toString()) } }
    }
}

/**
 * The pack a widget is drawn in: a built-in through [catalog], else one of the user's My themes in [config], else
 * Plain (an unknown, deleted or unreadable theme never leaves a widget blank).
 */
fun resolveExportPack(config: RewindConfig?, packId: String?, catalog: (String) -> PackLoad): ThemePack {
    if (packId == null) return BuiltInPacks.PLAIN
    if (packId in BuiltInPacks.IDS || packId == BuiltInPacks.PLAIN.id) {
        return (catalog(packId) as? PackLoad.Ok)?.pack ?: BuiltInPacks.PLAIN
    }
    return config?.usableCustomPack(packId) ?: BuiltInPacks.PLAIN
}

/** The themes offered when a widget is added: the built-ins first, then the usable My themes in their saved order. */
fun exportChoices(config: RewindConfig?, catalog: () -> List<ThemePack>): List<ThemePack> =
    catalog() + config?.customEntries().orEmpty().mapNotNull { (it as? CustomEntry.Usable)?.custom?.pack }
