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
    val target = grid.items.firstOrNull { it.id == targetItemId } ?: return@editGrid null
    if (target is AppItem && target.key == drag.key) {
        return@editGrid grid.copy(items = grid.items.filterNot { it.id == dragItemId })
    }
    val merged: GridItem = when (target) {
        is AppItem -> FolderItem(ItemIds.new(), target.cell, FOLDER_TITLE, listOf(target.key, drag.key))
        is FolderItem -> target.copy(apps = if (drag.key in target.apps) target.apps else target.apps + drag.key)
    }
    grid.copy(items = grid.items.filterNot { it.id == dragItemId }.map { if (it.id == targetItemId) merged else it })
}

/** Takes [key] out of the folder into the first free cell; a folder left with one app becomes that app. */
fun RewindConfig.removeFromFolder(pageId: String, folderId: String, key: AppKey): RewindConfig = editGrid(pageId) { grid ->
    val folder = grid.items.firstOrNull { it.id == folderId } as? FolderItem ?: return@editGrid null
    if (key !in folder.apps) return@editGrid null
    val rest = folder.apps.filterNot { it == key }
    val shrunk = grid.replacing(folder, folder.collapsed(rest) ?: return@editGrid null)
    val cell = firstFreeCell(shrunk) ?: return@editGrid null
    shrunk.copy(items = shrunk.items + AppItem(ItemIds.new(), cell, key))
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
    apps.size >= 2 -> copy(apps = apps)
    apps.size == 1 -> AppItem(id, cell, apps.single())
    else -> null
}

/** True when [cell] lies inside the grid and overlaps no item other than [ignoring]: the rule every op uses. */
fun GridContent.fits(cell: Cell, ignoring: String?): Boolean =
    cell.w >= 1 && cell.h >= 1 && cell.x >= 0 && cell.y >= 0 &&
        cell.x + cell.w <= columns * 2 && cell.y + cell.h <= rows * 2 &&
        items.none { it.id != ignoring && it.cell.overlaps(cell) }

private fun GridContent.replacing(old: GridItem, new: GridItem) = copy(items = items.map { if (it === old) new else it })

private fun GridItem.withCell(cell: Cell): GridItem = when (this) {
    is AppItem -> copy(cell = cell)
    is FolderItem -> copy(cell = cell)
}

private fun Cell.overlaps(o: Cell): Boolean = x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h
