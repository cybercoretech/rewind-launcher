package net.cybercoretech.rewind.model

/** Places [ref] on grid page [pageId] at the first free [w] x [h] half-cell spot; null when nothing fits. */
fun RewindConfig.addGridWidget(pageId: String, ref: WidgetRef, w: Int, h: Int): RewindConfig? {
    val grid = pages.firstOrNull { it.id == pageId }?.content as? GridContent ?: return null
    val cell = firstFreeCell(grid, w, h) ?: return null
    return editGrid(pageId) { it.copy(items = it.items + WidgetItem(ItemIds.new(), cell, ref)) }
}

/** Appends [ref] to the strip of List or Modules page [pageId], [height] kept in [stripHeightRange]. */
fun RewindConfig.addStripWidget(pageId: String, ref: WidgetRef, height: Int): RewindConfig = editStrip(pageId) {
    it + StripWidget(ItemIds.new(), ref, height.coerceIn(stripHeightRange(gridRows)))
}

/** Whether page [pageId]'s strip has room for one more widget [height] half-cells tall (see [stripRoom]). */
fun RewindConfig.canAddStripWidget(pageId: String, height: Int): Boolean {
    val page = pages.firstOrNull { it.id == pageId } ?: return false
    return page.widgets.sumOf { it.height } + height <= stripRoom(gridRows)
}

/** Removes widget [itemId] from page [pageId], whether a grid item or a strip widget. */
fun RewindConfig.removeWidget(pageId: String, itemId: String): RewindConfig {
    val grid = editGrid(pageId) { g -> if (g.items.none { it.id == itemId && it is WidgetItem }) null else g.copy(items = g.items.filterNot { it.id == itemId }) }
    if (grid !== this) return grid
    return editStrip(pageId) { strip -> strip.filterNot { it.id == itemId } }
}

/** Whether grid widget [itemId] can take [w] x [h] half-cells at its corner: at least one cell, inside, overlapping nothing. */
fun RewindConfig.canResizeGridWidget(pageId: String, itemId: String, w: Int, h: Int): Boolean {
    val grid = pages.firstOrNull { it.id == pageId }?.content as? GridContent ?: return false
    val item = grid.items.firstOrNull { it.id == itemId } as? WidgetItem ?: return false
    return w >= 2 && h >= 2 && grid.fits(item.cell.copy(w = w, h = h), ignoring = itemId)
}

/** Resizes grid widget [itemId]; unchanged when [canResizeGridWidget] says no. */
fun RewindConfig.resizeGridWidget(pageId: String, itemId: String, w: Int, h: Int): RewindConfig {
    if (!canResizeGridWidget(pageId, itemId, w, h)) return this
    return editGrid(pageId) { g -> g.copy(items = g.items.map { if (it.id == itemId) it.withCell(it.cell.copy(w = w, h = h)) else it }) }
}

/** Sets strip widget [itemId]'s height, kept in [stripHeightRange]. */
fun RewindConfig.resizeStripWidget(pageId: String, itemId: String, height: Int): RewindConfig = editStrip(pageId) { strip ->
    strip.map { if (it.id == itemId) it.copy(height = height.coerceIn(stripHeightRange(gridRows))) else it }
}

/** Moves strip widget [itemId] by [delta] places; unchanged past either end. */
fun RewindConfig.moveStripWidget(pageId: String, itemId: String, delta: Int): RewindConfig = editStrip(pageId) { strip ->
    val from = strip.indexOfFirst { it.id == itemId }
    val to = from + delta
    if (from < 0 || to !in strip.indices) strip else strip.toMutableList().apply { add(to, removeAt(from)) }
}

/** Gives widget [itemId] on [pageId] a new ref (after setting it up again). */
fun RewindConfig.rebindWidget(pageId: String, itemId: String, ref: WidgetRef): RewindConfig {
    val grid = editGrid(pageId) { g ->
        if (g.items.none { it.id == itemId && it is WidgetItem }) null
        else g.copy(items = g.items.map { if (it.id == itemId && it is WidgetItem) it.copy(widget = ref) else it })
    }
    if (grid !== this) return grid
    return editStrip(pageId) { strip -> strip.map { if (it.id == itemId) it.copy(widget = ref) else it } }
}

/** Widget [itemId]'s ref on [pageId], or null. */
fun RewindConfig.widgetRef(pageId: String, itemId: String): WidgetRef? {
    val page = pages.firstOrNull { it.id == pageId } ?: return null
    return (page.content as? GridContent)?.items?.firstOrNull { it.id == itemId }?.let { (it as? WidgetItem)?.widget }
        ?: page.widgets.firstOrNull { it.id == itemId }?.widget
}

/** Every bound host id the config uses, on every page. Rewind's own widgets have no host id and are left out. */
fun RewindConfig.allWidgetIds(): Set<Int> =
    pages.flatMap { it.allWidgetRefs() }.filter { it.bound && !it.isBuiltin }.map { it.appWidgetId }.toSet()

/**
 * Every widget marked to be set up again: host ids don't survive a restore onto another install. Rewind's own
 * widgets have no host id, so they are kept as they are.
 */
fun RewindConfig.forgetWidgetIds(): RewindConfig = copy(
    pages = pages.map { page ->
        val unbound = { r: WidgetRef -> if (r.isBuiltin) r else r.copy(appWidgetId = WIDGET_UNBOUND) }
        val content = (page.content as? GridContent)?.let { g ->
            g.copy(items = g.items.map { if (it is WidgetItem) it.copy(widget = unbound(it.widget)) else it })
        } ?: page.content
        page.copy(content = content, widgets = page.widgets.map { it.copy(widget = unbound(it.widget)) })
    },
)

/** Applies [edit] to the strip of List or Modules page [pageId]; a grid or missing page, or no change, leaves the config as is. */
private fun RewindConfig.editStrip(pageId: String, edit: (List<StripWidget>) -> List<StripWidget>): RewindConfig {
    val page = pages.firstOrNull { it.id == pageId } ?: return this
    if (page.content is GridContent) return this
    val out = edit(page.widgets)
    return if (out == page.widgets) this else copy(pages = pages.map { if (it.id == pageId) it.copy(widgets = out) else it })
}
