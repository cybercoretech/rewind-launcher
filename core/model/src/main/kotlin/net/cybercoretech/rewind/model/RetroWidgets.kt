package net.cybercoretech.rewind.model

/** The provider prefix of Rewind's own widgets: `rewind:<kind>`. */
const val BUILTIN_PROVIDER_PREFIX = "rewind:"

/**
 * Rewind's own widgets, drawn by Rewind in the active theme. Sizes are in half-cells: [gridW] x [gridH] on a Grid
 * page, [stripH] tall in a List or Modules strip. Each shrinks to fit a smaller page.
 */
enum class RetroWidget(val id: String, val gridW: Int, val gridH: Int, val stripH: Int) {
    FLIP_CLOCK("flip-clock", 8, 4, 4),
    LCD_CLOCK("lcd-clock", 8, 2, 2),
    ANALOG_CLOCK("analog-clock", 4, 4, 4),
    BATTERY("battery", 4, 2, 2),
    CASSETTE("cassette", 8, 4, 4),
    PAGER("pager", 8, 2, 2),
}

/**
 * Whether this is one of Rewind's own widgets, whatever its kind (a newer build's kind included). Its id is not an
 * Android host id: every one is unique and at most -2, so older builds, which treat any id but -1 as bound and
 * reject a layout with a repeated id, still load the layout and show it as unavailable.
 */
val WidgetRef.isBuiltin: Boolean get() = provider.startsWith(BUILTIN_PROVIDER_PREFIX)

/** The kind of a built-in widget this build knows, or null (another app's widget, or a newer build's kind). */
val WidgetRef.builtin: RetroWidget?
    get() = if (!isBuiltin) null else RetroWidget.entries.firstOrNull { it.id == provider.removePrefix(BUILTIN_PROVIDER_PREFIX) }

/** A ref for a new [kind]: one id below the lowest built-in id in the config, or -2 when there is none. */
fun RewindConfig.newBuiltinRef(kind: RetroWidget): WidgetRef {
    val lowest = pages.flatMap { it.allWidgetRefs() }.filter { it.isBuiltin }.minOfOrNull { it.appWidgetId }
    val id = if (lowest == null) -2 else minOf(lowest - 1, -2)
    return WidgetRef(id, BUILTIN_PROVIDER_PREFIX + kind.id, 0)
}

/**
 * Places a new [kind] on page [pageId]: on a Grid page at the first free spot of its default size, shrunk to the
 * page's columns and rows; in a List or Modules strip at its default height, shrunk to the room left (at least a
 * whole cell). Null when it does not fit.
 */
fun RewindConfig.addBuiltinWidget(pageId: String, kind: RetroWidget): RewindConfig? {
    val page = pages.firstOrNull { it.id == pageId } ?: return null
    val ref = newBuiltinRef(kind)
    return when (val c = page.content) {
        is GridContent -> addGridWidget(pageId, ref, minOf(kind.gridW, c.columns * 2), minOf(kind.gridH, c.rows * 2))
        else -> {
            val left = stripRoom(gridRows) - page.widgets.sumOf { it.height }
            val height = minOf(kind.stripH, left, stripHeightRange(gridRows).last)
            if (height < 2) null else addStripWidget(pageId, ref, height)
        }
    }
}

internal fun Page.allWidgetRefs(): List<WidgetRef> =
    (content as? GridContent)?.items.orEmpty().filterIsInstance<WidgetItem>().map { it.widget } + widgets.map { it.widget }
