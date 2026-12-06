package net.cybercoretech.rewind.modules

import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleRow
import net.cybercoretech.rewind.model.ModulesConfig

/** One app tile on the Modules page: its row, app, shown label and the category or sub-folder holding it. */
data class PageApp(val rowId: String, val key: AppKey, val label: String, val parentId: String)

/** A block of the Modules page: the module's own apps ([folderId] null, no title), or one sub-folder's apps. */
data class PageSection(val folderId: String?, val title: String?, val apps: List<PageApp>)

/**
 * What the Modules page shows for category [categoryId]: its own apps first (always, even when empty), then one
 * section per sub-folder that has an installed app. Apps not in [visible] are left out; a row's name beats the app's
 * label. An unknown category gives nothing.
 */
fun modulePageSections(modules: ModulesConfig, visible: List<AppEntry>, categoryId: String): List<PageSection> {
    val category = modules.categories.firstOrNull { it.id == categoryId } ?: return emptyList()
    val labels = visible.associate { it.key to it.label }
    fun apps(rows: List<ModuleRow>, parentId: String): List<PageApp> = rows.mapNotNull { row ->
        val app = row as? AppModuleRow ?: return@mapNotNull null
        val label = labels[app.key] ?: return@mapNotNull null
        PageApp(app.id, app.key, app.name ?: label, parentId)
    }
    val own = PageSection(null, null, apps(category.rows, category.id))
    val folders = category.folders.map { PageSection(it.id, it.name, apps(it.rows, it.id)) }.filter { it.apps.isNotEmpty() }
    return listOf(own) + folders
}

/** [id] while it is still a category, else the first category's id, else null (no modules). */
fun ModulesConfig.selectedOrFirst(id: String?): String? =
    categories.firstOrNull { it.id == id }?.id ?: categories.firstOrNull()?.id
