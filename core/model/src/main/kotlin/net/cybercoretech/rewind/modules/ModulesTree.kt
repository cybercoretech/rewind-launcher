package net.cybercoretech.rewind.modules

import java.util.Locale
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleRow
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.OTHER_ID
import net.cybercoretech.rewind.model.otherApps
import net.cybercoretech.rewind.search.AppSearch

/** One line of the Modules drawer, at [depth] 0 (category), 1 (sub-folder or a category's row) or 2 (a sub-folder's row). */
sealed interface ModuleLine {
    val id: String
    val depth: Int
}

/** A category, or Other when [isOther] (its [name] is then blank: the drawer shows its own translated label). */
data class CategoryLine(
    override val id: String,
    val name: String,
    val glyph: String?,
    /** The visible apps in it and in its sub-folders, each once. */
    val appKeys: List<AppKey>,
    val expanded: Boolean,
    val isOther: Boolean,
) : ModuleLine {
    override val depth: Int get() = 0
}

data class FolderLine(
    override val id: String,
    val categoryId: String,
    val name: String,
    val glyph: String?,
    val appKeys: List<AppKey>,
    val expanded: Boolean,
) : ModuleLine {
    override val depth: Int get() = 1
}

/** An app row. [id] is the row id, or [otherLineId] in Other. [label] is the row's own name, else the app's label. */
data class AppLine(
    override val id: String,
    val key: AppKey,
    val label: String,
    val parentId: String,
    override val depth: Int,
) : ModuleLine

/** The line id of an app shown in Other (Other's apps have no stored row). */
fun otherLineId(key: AppKey): String = "other-${key.packageName}/${key.className}/${key.userSerial}"

/**
 * The drawer's lines. Without a [query]: categories in order, each followed (when its id is in [expanded]) by its
 * sub-folders, each with its rows when expanded, then its own rows; Other last when [ModulesConfig.showOther].
 * Rows of apps not in [visible] (a switched-off profile, say) are skipped but stay saved.
 *
 * With a non-blank [query]: one flat list of matching apps across the whole tree and Other (even when hidden), ranked by
 * [AppSearch.rank] over the app labels and the rows' own names, each app once.
 */
fun modulesLines(
    modules: ModulesConfig,
    visible: List<AppEntry>,
    expanded: Set<String>,
    query: String,
    locale: Locale,
): List<ModuleLine> {
    val byKey = visible.associateBy { it.key }
    if (query.isNotBlank()) return searchLines(modules, visible, byKey, query, locale)

    fun label(row: ModuleRow): String? = when (row) {
        is AppModuleRow -> byKey[row.key]?.let { row.name ?: it.label }
    }
    fun keyOf(row: ModuleRow): AppKey? = (row as? AppModuleRow)?.key?.takeIf { it in byKey }
    fun rowLines(rows: List<ModuleRow>, parentId: String, depth: Int) = rows.mapNotNull { row ->
        val key = keyOf(row) ?: return@mapNotNull null
        AppLine(row.id, key, label(row)!!, parentId, depth)
    }

    return buildList {
        for (c in modules.categories) {
            val open = c.id in expanded
            val keys = (c.rows + c.folders.flatMap { it.rows }).mapNotNull(::keyOf).distinct()
            add(CategoryLine(c.id, c.name, c.glyph, keys, open, isOther = false))
            if (!open) continue
            for (f in c.folders) {
                val folderOpen = f.id in expanded
                add(FolderLine(f.id, c.id, f.name, f.glyph, f.rows.mapNotNull(::keyOf).distinct(), folderOpen))
                if (folderOpen) addAll(rowLines(f.rows, f.id, depth = 2))
            }
            addAll(rowLines(c.rows, c.id, depth = 1))
        }
        if (modules.showOther) {
            val other = modules.otherApps(visible)
            val open = OTHER_ID in expanded
            add(CategoryLine(OTHER_ID, "", null, other.map { it.key }, open, isOther = true))
            if (open) other.forEach { add(AppLine(otherLineId(it.key), it.key, it.label, OTHER_ID, depth = 1)) }
        }
    }
}

private class Place(val rowId: String, val categoryId: String, val label: String)

private fun searchLines(
    modules: ModulesConfig,
    visible: List<AppEntry>,
    byKey: Map<AppKey, AppEntry>,
    query: String,
    locale: Locale,
): List<ModuleLine> {
    // Where each placed app is first found, in drawer order; a row's own name is also a search candidate.
    val places = LinkedHashMap<AppKey, Place>()
    val named = mutableListOf<AppEntry>()
    for (c in modules.categories) {
        for (row in c.rows + c.folders.flatMap { it.rows }) {
            if (row !is AppModuleRow) continue
            val app = byKey[row.key] ?: continue
            places.getOrPut(row.key) { Place(row.id, c.id, row.name ?: app.label) }
            row.name?.let { named += app.copy(label = it) }
        }
    }
    // Every visible app is searchable, even with Other hidden: search must always reach every app.
    return AppSearch.rank(query, visible + named, locale)
        .distinctBy { it.key }
        .map { hit ->
            val place = places[hit.key]
            if (place != null) AppLine(place.rowId, hit.key, place.label, place.categoryId, depth = 0)
            else AppLine(otherLineId(hit.key), hit.key, byKey.getValue(hit.key).label, OTHER_ID, depth = 0)
        }
}
