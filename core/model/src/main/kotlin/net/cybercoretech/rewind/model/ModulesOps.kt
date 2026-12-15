package net.cybercoretech.rewind.model

import net.cybercoretech.rewind.catalog.AppCategory
import net.cybercoretech.rewind.catalog.AppEntry

/**
 * Every change the Modules drawer can make. [RewindConfig.applyModules] is the only writer, and it never produces a
 * config that [validationError] rejects: names are trimmed and cut to [MODULE_NAME_MAX], blank names are ignored
 * (a blank row name clears it), new ids come from [ItemIds], and unknown ids change nothing.
 */
sealed interface ModulesEdit {
    /** Answers the first-run question: [autoSort] sorts [apps] into starter categories, otherwise all start in Other. */
    data class SetUp(val autoSort: Boolean, val apps: List<AppEntry>) : ModulesEdit
    data class AddCategory(val name: String) : ModulesEdit
    data class AddFolder(val categoryId: String, val name: String) : ModulesEdit
    /** Renames a category, sub-folder or row. */
    data class Rename(val id: String, val name: String) : ModulesEdit
    /** Moves a category, sub-folder or row [delta] places among its siblings, clamped to the ends. */
    data class Move(val id: String, val delta: Int) : ModulesEdit
    /** Deletes a category, sub-folder or row. Apps placed nowhere else return to Other. */
    data class Delete(val id: String) : ModulesEdit
    /** Adds [keys] to a category or sub-folder, skipping apps it already holds. */
    data class AddApps(val targetId: String, val keys: List<AppKey>) : ModulesEdit
    /** Moves a row to another category or sub-folder; if that one already holds the app, the row just leaves. */
    data class MoveRow(val rowId: String, val targetId: String) : ModulesEdit
    /**
     * Moves a row into [containerId] (a category or sub-folder), just before [beforeRowId], or at the end when it is
     * null. Unknown ids, or a [beforeRowId] not in that container, change nothing; if the container already holds the
     * same app elsewhere, the row just leaves.
     */
    data class Place(val rowId: String, val containerId: String, val beforeRowId: String?) : ModulesEdit
}

fun RewindConfig.applyModules(edit: ModulesEdit): RewindConfig = copy(modules = modules.applied(edit))

/** Every app placed in any category or sub-folder. */
fun ModulesConfig.placedKeys(): Set<AppKey> = buildSet {
    for (c in categories) {
        c.rows.forEach { (it as? AppModuleRow)?.let { r -> add(r.key) } }
        c.folders.forEach { f -> f.rows.forEach { (it as? AppModuleRow)?.let { r -> add(r.key) } } }
    }
}

/** The apps of [visible] placed nowhere, in [visible] order: the built-in Other category. */
fun ModulesConfig.otherApps(visible: List<AppEntry>): List<AppEntry> {
    val placed = placedKeys()
    return visible.filter { it.key !in placed }
}

private class Starter(val category: AppCategory, val name: String, val glyph: String?)

private val STARTERS = listOf(
    Starter(AppCategory.SOCIAL, "Social", "messages"),
    Starter(AppCategory.AUDIO, "Music", "music"),
    Starter(AppCategory.VIDEO, "Video", "camera"),
    Starter(AppCategory.IMAGE, "Photos", "gallery"),
    Starter(AppCategory.PRODUCTIVITY, "Productivity", "notes"),
    Starter(AppCategory.MAPS, "Maps", "maps"),
    Starter(AppCategory.NEWS, "News", "browser"),
    Starter(AppCategory.GAME, "Games", null),
    Starter(AppCategory.ACCESSIBILITY, "Accessibility", null),
)

private fun starterId(category: AppCategory) = "starter-${category.name.lowercase()}"

/**
 * Sorts the apps of [apps] placed nowhere into starter categories by their Android category tag. Placed apps never
 * move; untagged apps stay in Other. Starter categories keep fixed ids, so running this again reuses them (even
 * after a rename) instead of adding a second Music.
 */
fun ModulesConfig.autoSorted(apps: List<AppEntry>): ModulesConfig {
    val placed = placedKeys()
    val byCategory = apps.filter { it.key !in placed && it.category != AppCategory.UNDEFINED }.groupBy { it.category }
    var result = this
    for (s in STARTERS) {
        val keys = byCategory[s.category]?.map { it.key }?.distinct().orEmpty()
        if (keys.isEmpty()) continue
        val id = starterId(s.category)
        if (result.categories.none { it.id == id }) {
            result = result.copy(categories = result.categories + ModuleCategory(id, s.name, s.glyph))
        }
        result = result.withRows(id) { rows -> rows.plusApps(keys) }
    }
    return result
}

private fun cleanName(name: String): String = name.trim().take(MODULE_NAME_MAX)

private fun List<ModuleRow>.plusApps(keys: List<AppKey>): List<ModuleRow> {
    val held = mapNotNull { (it as? AppModuleRow)?.key }.toMutableSet()
    val added = keys.filter { held.add(it) }.map { AppModuleRow(ItemIds.new(), it) }
    return this + added
}

private fun <T> List<T>.moved(index: Int, delta: Int): List<T> {
    val to = (index + delta).coerceIn(0, size - 1)
    if (to == index) return this
    return toMutableList().apply { add(to, removeAt(index)) }
}

/** Applies [edit] to the rows of the category or sub-folder [id]; unchanged when there is none. */
private fun ModulesConfig.withRows(id: String, edit: (List<ModuleRow>) -> List<ModuleRow>): ModulesConfig =
    copy(categories = categories.map { c ->
        when {
            c.id == id -> c.copy(rows = edit(c.rows))
            c.folders.any { it.id == id } -> c.copy(folders = c.folders.map { f -> if (f.id == id) f.copy(rows = edit(f.rows)) else f })
            else -> c
        }
    })

/** Applies [edit] to every row list (each category's and each sub-folder's). */
private fun ModulesConfig.everyRowList(edit: (List<ModuleRow>) -> List<ModuleRow>): ModulesConfig =
    copy(categories = categories.map { c -> c.copy(rows = edit(c.rows), folders = c.folders.map { f -> f.copy(rows = edit(f.rows)) }) })

private fun ModulesConfig.hasContainer(id: String): Boolean = categories.any { c -> c.id == id || c.folders.any { it.id == id } }

private fun ModulesConfig.findRow(id: String): ModuleRow? =
    categories.asSequence().flatMap { c -> c.rows.asSequence() + c.folders.asSequence().flatMap { it.rows.asSequence() } }.firstOrNull { it.id == id }

private fun ModuleRow.renamed(name: String?): ModuleRow = when (this) {
    is AppModuleRow -> copy(name = name)
}

private fun ModulesConfig.applied(edit: ModulesEdit): ModulesConfig = when (edit) {
    is ModulesEdit.SetUp -> copy(setUp = true).let { if (edit.autoSort) it.autoSorted(edit.apps) else it }
    is ModulesEdit.AddCategory -> cleanName(edit.name).let { n ->
        if (n.isEmpty()) this else copy(categories = categories + ModuleCategory(ItemIds.new(), n))
    }
    is ModulesEdit.AddFolder -> cleanName(edit.name).let { n ->
        if (n.isEmpty()) this
        else copy(categories = categories.map { c -> if (c.id == edit.categoryId) c.copy(folders = c.folders + ModuleFolder(ItemIds.new(), n)) else c })
    }
    is ModulesEdit.Rename -> rename(edit.id, cleanName(edit.name))
    is ModulesEdit.Move -> move(edit.id, edit.delta)
    is ModulesEdit.Delete -> copy(
        categories = categories.filter { it.id != edit.id }.map { c -> c.copy(folders = c.folders.filter { it.id != edit.id }) },
    ).everyRowList { rows -> rows.filter { it.id != edit.id } }
    is ModulesEdit.AddApps -> withRows(edit.targetId) { it.plusApps(edit.keys) }
    is ModulesEdit.MoveRow -> moveRow(edit.rowId, edit.targetId)
    is ModulesEdit.Place -> place(edit.rowId, edit.containerId, edit.beforeRowId)
}

private fun ModulesConfig.rename(id: String, name: String): ModulesConfig {
    val rowName = name.ifEmpty { null }
    return copy(categories = categories.map { c ->
        c.copy(
            name = if (c.id == id && name.isNotEmpty()) name else c.name,
            folders = c.folders.map { f -> if (f.id == id && name.isNotEmpty()) f.copy(name = name) else f },
        )
    }).everyRowList { rows -> rows.map { if (it.id == id) it.renamed(rowName) else it } }
}

private fun ModulesConfig.move(id: String, delta: Int): ModulesConfig {
    categories.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let { return copy(categories = categories.moved(it, delta)) }
    val folderMoved = copy(categories = categories.map { c ->
        val i = c.folders.indexOfFirst { it.id == id }
        if (i >= 0) c.copy(folders = c.folders.moved(i, delta)) else c
    })
    return folderMoved.everyRowList { rows ->
        val i = rows.indexOfFirst { it.id == id }
        if (i >= 0) rows.moved(i, delta) else rows
    }
}

private fun ModulesConfig.moveRow(rowId: String, targetId: String): ModulesConfig {
    val row = findRow(rowId) ?: return this
    if (!hasContainer(targetId)) return this
    val without = everyRowList { rows -> rows.filter { it.id != rowId } }
    return without.withRows(targetId) { rows ->
        val alreadyThere = row is AppModuleRow && rows.any { (it as? AppModuleRow)?.key == row.key }
        if (alreadyThere) rows else rows + row
    }
}

private fun ModulesConfig.rowsOf(containerId: String): List<ModuleRow>? {
    for (c in categories) {
        if (c.id == containerId) return c.rows
        c.folders.firstOrNull { it.id == containerId }?.let { return it.rows }
    }
    return null
}

private fun ModulesConfig.place(rowId: String, containerId: String, beforeRowId: String?): ModulesConfig {
    val row = findRow(rowId) ?: return this
    val target = rowsOf(containerId) ?: return this
    if (beforeRowId == rowId) return this
    if (beforeRowId != null && target.none { it.id == beforeRowId }) return this
    val without = everyRowList { rows -> rows.filter { it.id != rowId } }
    return without.withRows(containerId) { rows ->
        val alreadyThere = row is AppModuleRow && rows.any { (it as? AppModuleRow)?.key == row.key }
        when {
            alreadyThere -> rows
            beforeRowId == null -> rows + row
            else -> rows.indexOfFirst { it.id == beforeRowId }.let { i -> rows.take(i) + row + rows.drop(i) }
        }
    }
}
