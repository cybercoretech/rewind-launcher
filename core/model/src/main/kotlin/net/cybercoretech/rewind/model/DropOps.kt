package net.cybercoretech.rewind.model

/** What is being dragged: a tile on a grid page, or one app inside a folder. */
sealed interface DragSource {
    val pageId: String

    data class Grid(override val pageId: String, val itemId: String) : DragSource

    data class Folder(override val pageId: String, val folderId: String, val key: AppKey) : DragSource
}

/** Where a drag lands. */
sealed interface DropTarget {
    val pageId: String

    /** A grid spot; only [cell]'s x and y count, the size comes from the dragged item. */
    data class GridCell(override val pageId: String, val cell: Cell) : DropTarget

    /** Onto the app or folder [targetItemId]. */
    data class GridMerge(override val pageId: String, val targetItemId: String) : DropTarget

    /** Into a list page's favourites before position [index] (clamped to the list). */
    data class ListFavourite(override val pageId: String, val index: Int) : DropTarget
}

/** Why an app can't join a list page's favourites. */
enum class FavouriteRefusal { FULL, DUPLICATE }

/** Why [key] can't join list page [pageId]'s favourites, or null when it can (or the page isn't a list). */
fun RewindConfig.favouriteRefusal(pageId: String, key: AppKey): FavouriteRefusal? {
    val favs = (pages.firstOrNull { it.id == pageId }?.content as? ListContent)?.favourites ?: return null
    return when {
        key in favs -> FavouriteRefusal.DUPLICATE
        favs.size >= favouritesLimit -> FavouriteRefusal.FULL
        else -> null
    }
}

/**
 * The item [source] would carry: the grid tile itself, or for a folder app a new app item (a fresh id, a 2x2 cell
 * at 0,0, the folder's name for it as its label). Null when the source no longer exists.
 */
fun RewindConfig.dragged(source: DragSource): GridItem? {
    val grid = pages.firstOrNull { it.id == source.pageId }?.content as? GridContent ?: return null
    return when (source) {
        is DragSource.Grid -> grid.items.firstOrNull { it.id == source.itemId }
        is DragSource.Folder -> {
            val folder = grid.items.firstOrNull { it.id == source.folderId } as? FolderItem ?: return null
            if (source.key !in folder.apps) null
            else AppItem(ItemIds.new(), Cell(0, 0), source.key, label = folder.labelOf(source.key))
        }
    }
}

/**
 * Moves [source] to [target] in one change: the item leaves its tile or folder (a folder left with one app becomes
 * that app) and lands on a grid spot, merges into an app or folder, or joins a list's favourites. Null when nothing
 * would change or the drop isn't allowed (gone source, spot taken, folder onto an item or a list, list full or
 * already holding the app, Modules page, a folder app onto its own folder).
 */
fun RewindConfig.dropItem(source: DragSource, target: DropTarget): RewindConfig? {
    val item = dragged(source) ?: return null
    when {
        source is DragSource.Grid && target is DropTarget.GridMerge && target.targetItemId == source.itemId -> return null
        source is DragSource.Folder && target is DropTarget.GridMerge && target.targetItemId == source.folderId -> return null
        // Back onto its own spot: nothing moves.
        source is DragSource.Grid && target is DropTarget.GridCell && target.pageId == source.pageId &&
            target.cell.x == item.cell.x && target.cell.y == item.cell.y -> return null
    }
    val removed = withoutSource(source) ?: return null
    val out = when (target) {
        is DropTarget.GridCell -> {
            val placed = item.withCell(Cell(target.cell.x, target.cell.y, item.cell.w, item.cell.h))
            removed.editGridOrNull(target.pageId) { g -> if (g.fits(placed.cell, ignoring = null)) g.copy(items = g.items + placed) else null }
        }
        is DropTarget.GridMerge -> {
            val app = item as? AppItem ?: return null
            removed.editGridOrNull(target.pageId) { g -> g.mergeApp(app, target.targetItemId) }
        }
        is DropTarget.ListFavourite -> {
            val app = item as? AppItem ?: return null
            if (favouriteRefusal(target.pageId, app.key) != null) return null
            removed.editListOrNull(target.pageId) { favs -> favs.toMutableList().apply { add(target.index.coerceIn(0, size), app.key) } }
        }
    } ?: return null
    return out.takeIf { it.pages != pages }
}

/** Where [source] would go on page [pageId] without a finger: the first free spot of its size, or the end of a list. */
fun RewindConfig.firstFreeTarget(pageId: String, source: DragSource): DropTarget? {
    val item = dragged(source) ?: return null
    return when (val content = pages.firstOrNull { it.id == pageId }?.content) {
        is GridContent -> {
            val rest = if (source.pageId == pageId) (withoutSource(source)?.pages?.first { it.id == pageId }?.content as? GridContent ?: return null) else content
            firstFreeCell(rest, item.cell.w, item.cell.h)?.let { DropTarget.GridCell(pageId, it) }
        }
        is ListContent -> {
            val app = item as? AppItem ?: return null
            if (favouriteRefusal(pageId, app.key) != null) null else DropTarget.ListFavourite(pageId, content.favourites.size)
        }
        else -> null
    }
}

/** This config with [source] taken off its page; null when it isn't there. */
private fun RewindConfig.withoutSource(source: DragSource): RewindConfig? = editGridOrNull(source.pageId) { g ->
    when (source) {
        is DragSource.Grid -> if (g.items.none { it.id == source.itemId }) null else g.copy(items = g.items.filterNot { it.id == source.itemId })
        is DragSource.Folder -> {
            val folder = g.items.firstOrNull { it.id == source.folderId } as? FolderItem ?: return@editGridOrNull null
            if (source.key !in folder.apps) return@editGridOrNull null
            val rest = folder.collapsed(folder.apps.filterNot { it == source.key }) ?: return@editGridOrNull null
            g.replacing(folder, rest)
        }
    }
}

/** Like [editGrid], but null (instead of this config) when the page is missing, not a grid, or [edit] refuses. */
private fun RewindConfig.editGridOrNull(pageId: String, edit: (GridContent) -> GridContent?): RewindConfig? {
    val page = pages.firstOrNull { it.id == pageId } ?: return null
    val grid = page.content as? GridContent ?: return null
    val edited = edit(grid) ?: return null
    return copy(pages = pages.map { if (it.id == pageId) it.copy(content = edited) else it })
}

private fun RewindConfig.editListOrNull(pageId: String, edit: (List<AppKey>) -> List<AppKey>): RewindConfig? {
    val page = pages.firstOrNull { it.id == pageId } ?: return null
    val list = page.content as? ListContent ?: return null
    return copy(pages = pages.map { if (it.id == pageId) it.copy(content = ListContent(edit(list.favourites))) else it })
}

