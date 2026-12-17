package net.cybercoretech.rewind.model

/** How many dock apps show by default. */
const val DOCK_SIZE = 5
/** The most apps the dock remembers (some may be hidden by a smaller [RewindConfig.dockSize]). */
const val DOCK_MAX = 7
private const val OVERFLOW_FOLDER = "More"

enum class PageType { LIST, GRID, MODULES }

/** The id the upgrade gives the Modules page when it is free. */
const val MODULES_PAGE_ID = "modules"

val RewindConfig.hasModulesPage: Boolean get() = pages.any { it.content is ModulesContent }

/** What kind of page this is, from its content. */
val Page.type: PageType get() = when (content) {
    is ListContent -> PageType.LIST
    is GridContent -> PageType.GRID
    ModulesContent -> PageType.MODULES
}

/**
 * Page [id]'s place (from 1, in page order) among the pages of its own type, for names like "Grid 2"; null when that
 * type has only one page, or no page has [id].
 */
fun RewindConfig.pageNumber(id: String): Int? {
    val page = pages.firstOrNull { it.id == id } ?: return null
    val same = pages.filter { it.type == page.type }
    return if (same.size < 2) null else same.indexOfFirst { it.id == id } + 1
}

/**
 * Adds the Modules page once: after the first List page (at index 1 when there is none), then marks it added so a
 * page the owner removed is never put back. Unchanged once [RewindConfig.modulesPageAdded].
 */
fun RewindConfig.withModulesPage(): RewindConfig {
    if (modulesPageAdded) return this
    if (hasModulesPage) return copy(modulesPageAdded = true)
    val list = pages.indexOfFirst { it.content is ListContent }
    val at = if (list >= 0) list + 1 else minOf(1, pages.size)
    val id = if (pages.none { it.id == MODULES_PAGE_ID }) MODULES_PAGE_ID else ItemIds.new()
    return copy(pages = pages.take(at) + Page(id, ModulesContent) + pages.drop(at), modulesPageAdded = true)
}

/** Adds an empty page after page [after] (at the end when null). An unknown [after] changes nothing. */
fun RewindConfig.addPage(type: PageType, after: String?): RewindConfig {
    val at = if (after == null) pages.size else pages.indexOfFirst { it.id == after }.let { if (it < 0) return this else it + 1 }
    val content = when (type) {
        PageType.LIST -> ListContent(emptyList())
        PageType.GRID -> GridContent(gridColumns, gridRows, emptyList())
        PageType.MODULES -> if (hasModulesPage) return this else ModulesContent
    }
    return copy(pages = pages.take(at) + Page(ItemIds.new(), content) + pages.drop(at))
}

/** The last page cannot be removed; removing the home page makes the first remaining page home. */
fun RewindConfig.removePage(id: String): RewindConfig {
    if (pages.size <= 1 || pages.none { it.id == id }) return this
    val rest = pages.filterNot { it.id == id }
    return copy(pages = rest, homePageId = if (homePageId == id) rest.first().id else homePageId)
}

/** Moves page [id] to [toIndex] (clamped to the page range); home follows by id. */
fun RewindConfig.movePage(id: String, toIndex: Int): RewindConfig {
    val page = pages.firstOrNull { it.id == id } ?: return this
    val rest = pages.filterNot { it.id == id }
    val at = toIndex.coerceIn(0, rest.size)
    return copy(pages = rest.take(at) + page + rest.drop(at))
}

fun RewindConfig.setHome(id: String): RewindConfig = if (pages.any { it.id == id }) copy(homePageId = id) else this

fun RewindConfig.setShowDock(id: String, show: Boolean): RewindConfig =
    editPage(id) { it.copy(showDock = show) }

/**
 * List to grid fills 2x2 cells in reading order; apps beyond the grid go into a final "More" folder
 * that takes the last cell. Grid to list orders by (y, x), flattens folders in place and drops repeats.
 */
fun RewindConfig.convertPage(id: String, to: PageType): RewindConfig = editPage(id) { page ->
    when (val content = page.content) {
        is ListContent -> if (to == PageType.GRID) page.copy(content = content.toGrid(gridColumns, gridRows, page.widgets), widgets = emptyList()) else page
        is GridContent -> if (to == PageType.LIST) page.copy(content = content.toList(), widgets = content.stripWidgets(stripHeightRange(gridRows))) else page
        ModulesContent -> page
    }
}

fun RewindConfig.addFavourite(pageId: String, key: AppKey): RewindConfig = editList(pageId) { favs ->
    if (key in favs || favs.size >= favouritesLimit) favs else favs + key
}

fun RewindConfig.removeFavourite(pageId: String, key: AppKey): RewindConfig = editList(pageId) { favs -> favs - key }

fun RewindConfig.moveFavourite(pageId: String, from: Int, to: Int): RewindConfig = editList(pageId) { favs ->
    if (from !in favs.indices) return@editList favs
    val rest = favs.filterIndexed { i, _ -> i != from }
    rest.take(to.coerceIn(0, rest.size)) + favs[from] + rest.drop(to.coerceIn(0, rest.size))
}

/** Keeps the first [DOCK_MAX] distinct keys. */
fun RewindConfig.setDock(keys: List<AppKey>): RewindConfig = copy(dock = keys.distinct().take(DOCK_MAX))

/** The dock apps on show: the first [RewindConfig.dockSize]. */
val RewindConfig.shownDock: List<AppKey> get() = dock.take(dockSize)

fun RewindConfig.withDockSize(n: Int): RewindConfig = copy(dockSize = n.coerceIn(DOCK_SIZE_RANGE))

fun RewindConfig.withDrawerColumns(n: Int): RewindConfig = copy(drawerColumns = n.coerceIn(DRAWER_COLUMNS_RANGE))

/** True when the dock already shows [RewindConfig.dockSize] apps. */
val RewindConfig.dockFull: Boolean get() = dock.size >= dockSize

/** Appends [key] to the dock; nothing changes when it is already there or the dock already shows [RewindConfig.dockSize] apps. */
fun RewindConfig.addToDock(key: AppKey): RewindConfig =
    if (key in dock || dockFull) this else copy(dock = dock + key)

fun RewindConfig.removeFromDock(key: AppKey): RewindConfig =
    if (key in dock) copy(dock = dock - key) else this

/** Moves the dock app at [from] to [to]; both indices are clamped into the dock. */
fun RewindConfig.moveInDock(from: Int, to: Int): RewindConfig {
    if (dock.isEmpty()) return this
    val source = from.coerceIn(0, dock.lastIndex)
    val target = to.coerceIn(0, dock.lastIndex)
    if (source == target) return this
    val moved = dock.toMutableList()
    moved.add(target, moved.removeAt(source))
    return copy(dock = moved)
}

private fun RewindConfig.editPage(id: String, edit: (Page) -> Page): RewindConfig {
    if (pages.none { it.id == id }) return this
    val edited = pages.map { if (it.id == id) edit(it) else it }
    return if (edited == pages) this else copy(pages = edited)
}

private fun RewindConfig.editList(pageId: String, edit: (List<AppKey>) -> List<AppKey>): RewindConfig =
    editPage(pageId) { page ->
        val list = page.content as? ListContent ?: return@editPage page
        val out = edit(list.favourites)
        if (out == list.favourites) page else page.copy(content = ListContent(out))
    }

/**
 * Strip [widgets] go first, full width and stacked from the top; a widget that doesn't fit (or would leave the apps
 * no row) is dropped, and orphan cleanup releases its id. The apps then fill 2x2 cells below them.
 */
private fun ListContent.toGrid(columns: Int, rows: Int, widgets: List<StripWidget> = emptyList()): GridContent {
    val base = GridContent(columns, rows, emptyList())
    val keys = favourites.distinct()
    val limit = base.rows * 2 - if (keys.isEmpty()) 0 else 2
    var top = 0
    val placed = widgets.mapNotNull { w ->
        if (top + w.height > limit) null else WidgetItem(w.id, Cell(0, top, base.columns * 2, w.height), w.widget).also { top += w.height }
    }
    val capacity = base.columns * ((base.rows * 2 - top) / 2)
    fun cellAt(i: Int) = Cell(i % base.columns * 2, top + i / base.columns * 2)
    val apps: List<GridItem> = if (keys.size <= capacity) {
        keys.mapIndexed { i, k -> AppItem(ItemIds.new(), cellAt(i), k) }
    } else {
        keys.take(capacity - 1).mapIndexed { i, k -> AppItem(ItemIds.new(), cellAt(i), k) } +
            FolderItem(ItemIds.new(), cellAt(capacity - 1), OVERFLOW_FOLDER, keys.drop(capacity - 1))
    }
    return base.copy(items = placed + apps)
}

/** A grid's widgets as strip widgets, in reading order, each as tall as its cell (kept in [heights]). */
private fun GridContent.stripWidgets(heights: IntRange): List<StripWidget> =
    items.filterIsInstance<WidgetItem>().sortedWith(compareBy({ it.cell.y }, { it.cell.x })).map { StripWidget(it.id, it.widget, it.cell.h.coerceIn(heights)) }

private fun GridContent.toList(): ListContent = ListContent(
    items.sortedWith(compareBy({ it.cell.y }, { it.cell.x }))
        .flatMap {
            when (it) {
                is AppItem -> listOf(it.key)
                is FolderItem -> it.apps
                is WidgetItem -> emptyList()
            }
        }
        .distinct(),
)
