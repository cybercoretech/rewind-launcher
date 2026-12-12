package net.cybercoretech.rewind.model

private const val FOLDER_TITLE = "Folder"

/** The first free spot of size [w] x [h] half-cells in reading order, or null when nothing fits. */
fun firstFreeCell(content: GridContent, w: Int = 2, h: Int = 2): Cell? {
    for (y in 0..content.rows * 2 - h) {
        for (x in 0..content.columns * 2 - w) {
            val cell = Cell(x, y, w, h)
            if (content.items.none { it.cell.overlaps(cell) }) return cell
        }
    }
    return null
}

fun RewindConfig.placeApp(pageId: String, key: AppKey, cell: Cell): RewindConfig = editGrid(pageId) { grid ->
    if (!grid.fits(cell, ignoring = null)) null else grid.copy(items = grid.items + AppItem(ItemIds.new(), cell, key))
}

/** Moves the item's top-left corner to [cell]; the item keeps its size. */
fun RewindConfig.moveItem(pageId: String, itemId: String, cell: Cell): RewindConfig = editGrid(pageId) { grid ->
    val item = grid.items.firstOrNull { it.id == itemId } ?: return@editGrid null
    val target = Cell(cell.x, cell.y, item.cell.w, item.cell.h)
    if (!grid.fits(target, ignoring = itemId)) null else grid.replacing(item, item.withCell(target))
}

fun RewindConfig.removeItem(pageId: String, itemId: String): RewindConfig = editGrid(pageId) { grid ->
    if (grid.items.none { it.id == itemId }) null else grid.copy(items = grid.items.filterNot { it.id == itemId })
}

/** Drops an app item onto another app (new folder at the target's cell) or onto a folder (joins it). */
fun RewindConfig.makeFolder(pageId: String, dragItemId: String, targetItemId: String): RewindConfig = editGrid(pageId) { grid ->
    if (dragItemId == targetItemId) return@editGrid null
    val drag = grid.items.firstOrNull { it.id == dragItemId } as? AppItem ?: return@editGrid null
    grid.copy(items = grid.items.filterNot { it.id == dragItemId }).mergeApp(drag, targetItemId)
}

/**
 * [drag] (not in this grid) dropped on item [targetId]: onto an app makes a folder at its cell, onto a folder joins it
 * (unchanged if already inside), onto a tile of the same app adds nothing. Null when [targetId] is missing.
 */
internal fun GridContent.mergeApp(drag: AppItem, targetId: String): GridContent? {
    val target = items.firstOrNull { it.id == targetId } ?: return null
    if (target is AppItem && target.key == drag.key) return this
    val merged: GridItem = when (target) {
        is AppItem -> FolderItem(
            ItemIds.new(), target.cell, FOLDER_TITLE, listOf(target.key, drag.key),
            labels = listOfNotNull(target.label?.let { FolderLabel(target.key, it) }, drag.label?.let { FolderLabel(drag.key, it) }),
        )
        is FolderItem -> if (drag.key in target.apps) target else target.copy(
            apps = target.apps + drag.key,
            labels = target.labels + listOfNotNull(drag.label?.let { FolderLabel(drag.key, it) }),
        )
        // An app dropped on a widget makes nothing.
        is WidgetItem -> return null
    }
    return copy(items = items.map { if (it.id == targetId) merged else it })
}

/** Takes [key] out of the folder into the first free cell; a folder left with one app becomes that app. */
fun RewindConfig.removeFromFolder(pageId: String, folderId: String, key: AppKey): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    if (key !in folder.apps) return@editGrid null
    val rest = folder.apps.filterNot { it == key }
    val shrunk = grid.replacing(folder, folder.collapsed(rest) ?: return@editGrid null)
    val cell = firstFreeCell(shrunk) ?: return@editGrid null
    shrunk.copy(items = shrunk.items + AppItem(ItemIds.new(), cell, key, label = folder.labelOf(key)))
}

/** Gives tile [itemId] (an app) its own name, trimmed and capped like folder names; blank or null clears it. */
fun RewindConfig.renameApp(pageId: String, itemId: String, label: String?): RewindConfig = editGrid(pageId) { grid ->
    val item = grid.items.firstOrNull { it.id == itemId } as? AppItem ?: return@editGrid null
    grid.replacing(item, item.copy(label = label?.let(::folderName)))
}

/** Gives [key] its own name inside folder [folderId]; blank or null clears it. */
fun RewindConfig.renameInFolder(pageId: String, folderId: String, key: AppKey, label: String?): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    if (key !in folder.apps) return@editGrid null
    val rest = folder.labels.filterNot { it.key == key }
    val name = label?.let(::folderName)
    grid.replacing(folder, folder.copy(labels = if (name == null) rest else rest + FolderLabel(key, name)))
}

/** Sets folder [folderId]'s chosen icon, or clears it with null; its other options stay. */
fun RewindConfig.setFolderIcon(pageId: String, folderId: String, icon: FolderIcon?): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    grid.replacing(folder, folder.copy(options = folder.options.copy(icon = icon)))
}

/** The longest folder name; longer names are cut to this. */
const val FOLDER_NAME_MAX = 40

/** A folder name as saved: trimmed and capped at [FOLDER_NAME_MAX], or null when blank. */
private fun folderName(title: String): String? = title.trim().take(FOLDER_NAME_MAX).trim().ifEmpty { null }

/** [keys] placed in order, each as a 2x2 app in the first free cell; stops at the first one with no room. */
fun GridContent.withAppsPlaced(keys: List<AppKey>): GridContent {
    var grid = this
    for (key in keys) {
        val cell = firstFreeCell(grid) ?: break
        grid = grid.copy(items = grid.items + AppItem(ItemIds.new(), cell, key))
    }
    return grid
}

/** Places [keys] in order into free cells of page [pageId]; the ones that don't fit are left out. */
fun RewindConfig.placeApps(pageId: String, keys: List<AppKey>): RewindConfig = editGrid(pageId) { grid ->
    grid.withAppsPlaced(keys).takeIf { it.items.size > grid.items.size }
}

/** A new folder named [title] holding [keys] (2 or more different apps) in the first free cell. */
fun RewindConfig.addFolder(pageId: String, title: String, keys: List<AppKey>): RewindConfig = editGrid(pageId) { grid ->
    val name = folderName(title) ?: return@editGrid null
    val apps = keys.distinct().takeIf { it.size >= 2 } ?: return@editGrid null
    val cell = firstFreeCell(grid) ?: return@editGrid null
    grid.copy(items = grid.items + FolderItem(ItemIds.new(), cell, name, apps))
}

fun RewindConfig.renameFolder(pageId: String, folderId: String, title: String): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    val name = folderName(title) ?: return@editGrid null
    if (name == folder.title) null else grid.replacing(folder, folder.copy(title = name))
}

/** Moves [key] to position [toIndex] (clamped) in the folder's app order. */
fun RewindConfig.moveInFolder(pageId: String, folderId: String, key: AppKey, toIndex: Int): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    if (key !in folder.apps) return@editGrid null
    val rest = folder.apps.filterNot { it == key }
    val apps = rest.toMutableList().apply { add(toIndex.coerceIn(0, rest.size), key) }
    if (apps == folder.apps) null else grid.replacing(folder, folder.copy(apps = apps))
}

/** Replaces the folder's options; the same options change nothing. */
fun RewindConfig.setFolderOptions(pageId: String, folderId: String, options: FolderOptions): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    if (folder.options == options) null else grid.replacing(folder, folder.copy(options = options))
}

/** Saves [apps] as the folder's order and turns A–Z off; [apps] must hold exactly the folder's apps. */
fun RewindConfig.setFolderOrder(pageId: String, folderId: String, apps: List<AppKey>): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    if (apps.size != folder.apps.size || apps.toSet() != folder.apps.toSet()) return@editGrid null
    val updated = folder.copy(apps = apps, options = folder.options.copy(sortAz = false))
    if (updated == folder) null else grid.replacing(folder, updated)
}

/**
 * Sets the Layout grid size (clamped into [GRID_COLUMNS_RANGE] x [GRID_ROWS_RANGE]) and re-lays every Grid page:
 * items keep their spot when it still fits; the rest move, in reading order, to the first free spot; what has
 * no room goes onto new Grid pages added right after. Strip widgets taller than the new rows allow are clamped.
 * Nothing is removed. Unchanged sizes return this.
 */
fun RewindConfig.withGridSize(columns: Int, rows: Int): RewindConfig {
    val c = columns.coerceIn(GRID_COLUMNS_RANGE)
    val r = rows.coerceIn(GRID_ROWS_RANGE)
    val pagesMatch = pages.all { p -> (p.content as? GridContent)?.let { it.columns == c && it.rows == r } ?: true }
    if (c == gridColumns && r == gridRows && pagesMatch) return this
    // Strip widgets are measured in half-cells of the row height: keep them inside the new range, or the config won't load.
    val strip = stripHeightRange(r)
    val out = pages.flatMap { page ->
        val grid = page.content as? GridContent
            ?: return@flatMap listOf(page.copy(widgets = page.widgets.map { it.copy(height = it.height.coerceIn(strip)) }))
        relaid(grid, c, r).mapIndexed { i, content -> if (i == 0) page.copy(content = content) else Page(ItemIds.new(), content) }
    }
    return copy(pages = out, gridColumns = c, gridRows = r)
}

/** [grid] at [columns] x [rows]: the first page, then as many overflow pages as needed. */
private fun relaid(grid: GridContent, columns: Int, rows: Int): List<GridContent> {
    val order = grid.items.withIndex().associate { (i, it) -> it.id to i }
    val ordered = grid.items.sortedWith(compareBy({ it.cell.y }, { it.cell.x }))
        // An item wider or taller than the new grid shrinks to fit it.
        .map { it.withCell(it.cell.copy(w = minOf(it.cell.w, columns * 2), h = minOf(it.cell.h, rows * 2))) }
    var first = GridContent(columns, rows, emptyList())
    val left = mutableListOf<GridItem>()
    for (item in ordered) if (first.fits(item.cell, ignoring = null)) first = first.copy(items = first.items + item) else left += item
    val result = mutableListOf<GridContent>()
    var current = first
    while (true) {
        val stillLeft = mutableListOf<GridItem>()
        for (item in left) {
            val cell = firstFreeCell(current, item.cell.w, item.cell.h)
            if (cell == null) stillLeft += item else current = current.copy(items = current.items + item.withCell(cell))
        }
        result += current
        // Keep the stored order, so a page whose items all stay put is unchanged.
        if (stillLeft.isEmpty()) return result.map { g -> g.copy(items = g.items.sortedBy { order.getValue(it.id) }) }
        left.clear(); left += stillLeft
        current = GridContent(columns, rows, emptyList())
    }
}

/** Applies [edit] to the grid page [pageId]; a null result or a missing / non-grid page leaves the config unchanged. */
internal fun RewindConfig.editGrid(pageId: String, edit: (GridContent) -> GridContent?): RewindConfig {
    val page = pages.firstOrNull { it.id == pageId } ?: return this
    val grid = page.content as? GridContent ?: return this
    val edited = edit(grid) ?: return this
    return copy(pages = pages.map { if (it.id == pageId) it.copy(content = edited) else it })
}

/** A folder holding [apps]: itself when 2 or more, an app item in the same cell for 1, null for none. */
internal fun FolderItem.collapsed(apps: List<AppKey>): GridItem? = when {
    apps.size >= 2 -> copy(apps = apps, labels = labels.filter { it.key in apps })
    apps.size == 1 -> AppItem(id, cell, apps.single(), label = labelOf(apps.single()))
    else -> null
}

/** True when [cell] lies inside the grid and overlaps no item other than [ignoring]: the rule every op uses. */
fun GridContent.fits(cell: Cell, ignoring: String?): Boolean =
    cell.w >= 1 && cell.h >= 1 && cell.x >= 0 && cell.y >= 0 &&
        cell.x + cell.w <= columns * 2 && cell.y + cell.h <= rows * 2 &&
        items.none { it.id != ignoring && it.cell.overlaps(cell) }

internal fun GridContent.replacing(old: GridItem, new: GridItem) = copy(items = items.map { if (it === old) new else it })

internal fun GridItem.withCell(cell: Cell): GridItem = when (this) {
    is AppItem -> copy(cell = cell)
    is FolderItem -> copy(cell = cell)
    is WidgetItem -> copy(cell = cell)
}

private fun Cell.overlaps(o: Cell): Boolean = x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h
