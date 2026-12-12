// Adapted from Ghostdeck 34bb178:core/model/src/main/kotlin/net/cybercoretech/ghostdeck/catalog/Reconcile.kt
package net.cybercoretech.rewind.catalog

import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleRow
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.placedKeys
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.GridItem
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.WidgetItem
import net.cybercoretech.rewind.model.collapsed

/** Every app key the config places anywhere: favourites, grid items, folders, the dock and Modules rows. */
fun RewindConfig.allAppKeys(): Set<AppKey> = buildSet {
    addAll(dock)
    addAll(modules.placedKeys())
    for (page in pages) when (val c = page.content) {
        is ListContent -> addAll(c.favourites)
        is GridContent -> c.items.forEach {
            when (it) {
                is AppItem -> add(it.key)
                is FolderItem -> addAll(it.apps)
                is WidgetItem -> Unit
            }
        }
        ModulesContent -> Unit
    }
}

/**
 * Keeps the saved config in step with a catalog event ([state] already includes it). Package removal
 * deletes that package's keys everywhere, except for a profile that is unavailable, whose slots stay
 * so they reappear on unlock. An upsert follows renamed launcher components via [resolveStale].
 */
fun RewindConfig.reconcile(event: CatalogEvent, state: CatalogState): RewindConfig = when (event) {
    is CatalogEvent.PackageRemoved ->
        if (event.userSerial in state.unavailableUsers) this
        else removeKeys { it.userSerial == event.userSerial && it.packageName == event.packageName }
    is CatalogEvent.PackageUpserted, is CatalogEvent.Snapshot -> resolveStale(state)
    else -> this
}

/**
 * Cold-start cleanup for packages removed while Rewind was not running (no removal event ever arrives for
 * those). Every placed key whose user is available and that is missing from [CatalogState.entries] is checked
 * with [isInstalled]; only packages that are really gone are removed, exactly like a [CatalogEvent.PackageRemoved].
 * A key whose package is still installed (e.g. a renamed activity) is kept, as is any key of an unavailable profile.
 */
fun RewindConfig.pruneUninstalled(
    state: CatalogState,
    isInstalled: (packageName: String, userSerial: Long) -> Boolean,
): RewindConfig {
    val missing = allAppKeys()
        .filter { it !in state.entries && it.userSerial !in state.unavailableUsers }
        .map { it.userSerial to it.packageName }
        .distinct()
    return missing.filterNot { (user, pkg) -> isInstalled(pkg, user) }.fold(this) { config, (user, pkg) ->
        config.reconcile(CatalogEvent.PackageRemoved(user, pkg), state)
    }
}

/**
 * Remaps placed keys whose launcher component vanished (e.g. an update renamed the activity) when the
 * package now exposes exactly one launcher activity for that user. Never creates a repeated key in a
 * list, dock, folder or grid page: where the replacement is already present the stale key is dropped.
 */
fun RewindConfig.resolveStale(state: CatalogState): RewindConfig {
    // Hidden apps aren't placed anywhere, so they're checked here too.
    val stale = (allAppKeys() + hiddenApps).filter { it !in state.entries && it.userSerial !in state.unavailableUsers }
    return stale.fold(this) { config, key ->
        val candidates = state.entries.keys.filter { it.packageName == key.packageName && it.userSerial == key.userSerial }
        if (candidates.size == 1) config.remapKey(key, candidates.single()) else config
    }
}

private fun RewindConfig.removeKeys(match: (AppKey) -> Boolean): RewindConfig = copy(
    pages = pages.map { page ->
        when (val c = page.content) {
            is ListContent -> page.copy(content = ListContent(c.favourites.filterNot(match)))
            is GridContent -> page.copy(content = c.copy(items = c.items.mapNotNull { it.withoutKeys(match) }))
            ModulesContent -> page
        }
    },
    dock = dock.filterNot(match),
    modules = modules.mapRowLists { rows -> rows.filterNot { it is AppModuleRow && match(it.key) } },
    hiddenApps = hiddenApps.filterNot(match),
)

private fun GridItem.withoutKeys(match: (AppKey) -> Boolean): GridItem? = when (this) {
    is AppItem -> if (match(key)) null else this
    is FolderItem -> collapsed(apps.filterNot(match))
    is WidgetItem -> this
}

private fun RewindConfig.remapKey(old: AppKey, new: AppKey): RewindConfig = copy(
    pages = pages.map { page -> page.remapKey(old, new) },
    dock = dock.remapped(old, new),
    modules = modules.mapRowLists { rows -> rows.remappedRows(old, new) },
    hiddenApps = hiddenApps.remapped(old, new),
)

/** Applies [edit] to every Modules row list: each category's and each sub-folder's. */
private fun ModulesConfig.mapRowLists(edit: (List<ModuleRow>) -> List<ModuleRow>): ModulesConfig =
    copy(categories = categories.map { c -> c.copy(rows = edit(c.rows), folders = c.folders.map { f -> f.copy(rows = edit(f.rows)) }) })

/** Rows keep their id and custom name; where [new] is already in the list, the [old] rows are dropped instead. */
private fun List<ModuleRow>.remappedRows(old: AppKey, new: AppKey): List<ModuleRow> =
    if (any { it is AppModuleRow && it.key == new }) filterNot { it is AppModuleRow && it.key == old }
    else map { if (it is AppModuleRow && it.key == old) it.copy(key = new) else it }

private fun List<AppKey>.remapped(old: AppKey, new: AppKey): List<AppKey> =
    if (new in this) filterNot { it == old } else map { if (it == old) new else it }

private fun Page.remapKey(old: AppKey, new: AppKey): Page = when (val c = content) {
    is ListContent -> copy(content = ListContent(c.favourites.remapped(old, new)))
    is GridContent -> {
        val newOnPage = c.items.any {
            when (it) {
                is AppItem -> it.key == new
                is FolderItem -> new in it.apps
                is WidgetItem -> false
            }
        }
        val items = if (newOnPage) {
            c.items.mapNotNull { it.withoutKeys { k -> k == old } }
        } else {
            c.items.map {
                when (it) {
                    is AppItem -> if (it.key == old) it.copy(key = new) else it
                    is FolderItem -> it.copy(apps = it.apps.remapped(old, new), labels = it.labels.map { l -> if (l.key == old) l.copy(key = new) else l })
                    is WidgetItem -> it
                }
            }
        }
        copy(content = c.copy(items = items))
    }
    ModulesContent -> this
}
