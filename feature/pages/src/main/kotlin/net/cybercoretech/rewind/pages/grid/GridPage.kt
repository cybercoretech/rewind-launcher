// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/PageGrid.kt
// Adapted: whole-cell placement became half-cell Cell(x, y, w, h); Spectral/purpose styling, tile environment,
// geometry registry and cell-outline debug aid removed. Folder state is owned here. Editing (Task 11) is adapted
// from Ghostdeck's home/edit/*, see pages/grid/edit/.
package net.cybercoretech.rewind.pages.grid

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.findRootCoordinates
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.DropTarget
import net.cybercoretech.rewind.pages.drag.DropRefusal
import net.cybercoretech.rewind.pages.drag.Hover
import net.cybercoretech.rewind.pages.drag.LocalHomeDrag
import net.cybercoretech.rewind.pages.drag.LocalIsDropCopy
import net.cybercoretech.rewind.pages.drag.PageDropTarget
import net.cybercoretech.rewind.pages.grid.edit.resolveForeignDrop
import android.graphics.Rect
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import net.cybercoretech.rewind.theme.ui.RewindTheme
import kotlin.math.roundToInt
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.withAppsPlaced
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.pages.AppIcon
import net.cybercoretech.rewind.model.GridItem
import net.cybercoretech.rewind.model.WidgetItem
import net.cybercoretech.rewind.model.fits
import net.cybercoretech.rewind.pages.widgets.WidgetEvent
import net.cybercoretech.rewind.pages.widgets.WidgetFrame
import net.cybercoretech.rewind.pages.widgets.WidgetGhost
import net.cybercoretech.rewind.pages.widgets.WidgetResizeSheet
import net.cybercoretech.rewind.model.firstFreeCell
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.grid.edit.AppPickerSheet
import net.cybercoretech.rewind.pages.grid.edit.DragLayer
import net.cybercoretech.rewind.pages.grid.edit.DropResult
import net.cybercoretech.rewind.pages.grid.edit.EditCallbacks
import net.cybercoretech.rewind.pages.grid.edit.ItemMenu
import net.cybercoretech.rewind.pages.grid.edit.FolderNameSheet
import net.cybercoretech.rewind.pages.grid.edit.MenuAction
import net.cybercoretech.rewind.pages.grid.edit.atLeast
import net.cybercoretech.rewind.pages.grid.edit.editGestures
import net.cybercoretech.rewind.pages.grid.edit.resolveDrop
import kotlinx.coroutines.launch

private val MaxIcon = 56.dp
private const val IconFraction = 0.6f

/** A grid tile's icon: today's share of the cell times [scale], never above 0.8 of the cell nor [MaxIcon] × [scale]. */
internal fun gridIconSize(w: Dp, h: Dp, scale: Float): Dp {
    val share = minOf(IconFraction * scale, 0.8f)
    return minOf(w * share, h * share, MaxIcon * scale)
}

/** Compose's default minimum touch target, which a tile's tap area is widened to. */
private val MinTouchTarget = 48.dp

/**
 * The grid page: free-placed icons and folders on a half-cell grid (a [GridContent.columns] x [GridContent.rows]
 * grid has twice that many half-cells). A tap launches an app with its bounds or opens a folder.
 *
 * An [AppItem] whose key is not in [apps] (paused or locked profile) draws nothing but keeps its cell, so
 * neighbours never reflow. [editing] is accepted but ignored: every long press edits. The page owns which folder is
 * open; opening one also reports it through [onOpenFolder].
 *
 * Editing: long-press an item, then drag it ([GridEditEvent.Move], or [GridEditEvent.MakeFolder] when an app is
 * dropped on another item; a drop that would overlap snaps back and emits nothing), or lift without moving for its
 * menu. Long-press on empty space only emits [GridEditEvent.LongPressEmpty]; the caller decides what to do (the home
 * screen opens the page edit sheet) and shows the app picker over [pickerApps] by setting [pickerOpen].
 * A full page shows "This page is full" on [snackbarHost] instead of placing. The folder closes when [active] turns false (the page was left) or when
 * [closeFolderSignal] changes (Home pressed). Tiles keep Compose's 48 dp minimum touch target, and a long press
 * in that widened area targets the item. Touches are consumed only once a long press on an item has started, so
 * an ordinary swipe over icons still pages the surrounding pager; a long press and drag does not.
 */
@Composable
fun GridPage(
    content: GridContent,
    apps: Map<AppKey, AppEntry>,
    editing: Boolean,
    onLaunch: (AppKey, Rect?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onEditEvent: (GridEditEvent) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    icons: IconLoader = IconLoader.None,
    active: Boolean = true,
    closeFolderSignal: Int = 0,
    /** The apps the picker offers (the visible ones); the picker sorts them by label. */
    pickerApps: List<AppEntry> = emptyList(),
    /** Whether the app picker is showing. Owned by the caller; the page asks to close it through [onPickerOpenChange]. */
    pickerOpen: Boolean = false,
    onPickerOpenChange: (Boolean) -> Unit = {},
    /** Whether "Add folder" (name box, then the app picker) is showing. Owned by the caller, like [pickerOpen]. */
    folderAddOpen: Boolean = false,
    onFolderAddOpenChange: (Boolean) -> Unit = {},
    /** True while this page shows an overlay of its own (open folder, item menu, app picker); the caller then pauses the drawer swipes. */
    onOverlayChange: (Boolean) -> Unit = {},
    snackbarHost: SnackbarHostState = remember { SnackbarHostState() },
    /** Apps with a custom icon: their menu also offers Reset icon. */
    customIcons: Set<AppKey> = emptySet(),
    /** Advanced options → Layout lock: nothing moves or changes; menus offer only App info / Open and [onUnlock]. */
    locked: Boolean = false,
    onUnlock: () -> Unit = {},
    /** This page's id: names it as a drag source and drop target inside the home screen's drag ([LocalHomeDrag]). */
    pageId: String = "",
    /** The item a drag from anywhere carries (its size, app or folder); null when it no longer exists. */
    draggedItem: (DragSource) -> GridItem? = { null },
    /** The other pages items can be moved to with TalkBack ([GridEditEvent.MoveToPage]): (page id, 1-based number). */
    otherPages: List<Pair<String, Int>> = emptyList(),
    /** What the person did to a widget on this page (set up again, remove, resize). */
    onWidgetEvent: (WidgetEvent) -> Unit = {},
) {
    val currentOnWidgetEvent by rememberUpdatedState(onWidgetEvent)
    val widgetEditLabel = stringResource(R.string.widget_edit)
    var resizeWidgetId by remember { mutableStateOf<String?>(null) }
    val moveToPageLabel = stringResource(R.string.grid_move_to_page)
    val homeDrag = LocalHomeDrag.current
    val homeScale = net.cybercoretech.rewind.pages.LocalHomeScale.current
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    val openFolder = content.items.filterIsInstance<FolderItem>().firstOrNull { it.id == openFolderId }
    // A folder that left the content must not pop open again if its id comes back.
    LaunchedEffect(openFolder == null) { if (openFolder == null) openFolderId = null }
    // An app being dragged out of the open folder: the sheet stays (hidden) until the drag ends, even if the
    // pager flips away, because its tile's gesture feeds the drag; it closes once the drag is over.
    val draggingOut = (homeDrag?.source as? DragSource.Folder)?.let { it.pageId == pageId && it.folderId == openFolderId } == true
    var wasDraggingOut by remember { mutableStateOf(false) }
    LaunchedEffect(draggingOut) {
        if (draggingOut) wasDraggingOut = true
        else if (wasDraggingOut) { wasDraggingOut = false; openFolderId = null }
    }
    // Leaving the page closes the folder.
    LaunchedEffect(active, draggingOut) { if (!active && !draggingOut) openFolderId = null }
    // Any change of the signal (Home pressed) closes it; the first value is just the starting point.
    var renameInFolderKey by remember { mutableStateOf<AppKey?>(null) }
    var seenSignal by remember { mutableIntStateOf(closeFolderSignal) }
    LaunchedEffect(closeFolderSignal) {
        if (closeFolderSignal != seenSignal) {
            seenSignal = closeFolderSignal
            openFolderId = null
            renameInFolderKey = null
        }
    }
    val currentOnEditEvent by rememberUpdatedState(onEditEvent)
    val currentOnPickerOpenChange by rememberUpdatedState(onPickerOpenChange)
    val currentOnFolderAddOpenChange by rememberUpdatedState(onFolderAddOpenChange)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val fullMessage = stringResource(R.string.grid_page_full)
    val editLabel = stringResource(R.string.grid_menu_edit)
    val openFolderLabel = stringResource(R.string.grid_menu_open_folder)
    // Which sheet is open lives here, not in the view model.
    var menuItemId by remember { mutableStateOf<String?>(null) }
    var folderMenuKey by remember { mutableStateOf<AppKey?>(null) }
    var renameFolderId by remember { mutableStateOf<String?>(null) }
    var renameAppId by remember { mutableStateOf<String?>(null) }
    var heldId by remember { mutableStateOf<String?>(null) }
    var dragId by remember { mutableStateOf<String?>(null) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    val menuItem = content.items.firstOrNull { it.id == menuItemId }
    // An item removed from outside (e.g. its app was uninstalled) takes its menu with it.
    LaunchedEffect(menuItem == null) { if (menuItem == null) menuItemId = null }
    LaunchedEffect(openFolder == null) { if (openFolder == null) folderMenuKey = null }
    val resizeWidget = content.items.firstOrNull { it.id == resizeWidgetId } as? WidgetItem
    LaunchedEffect(resizeWidget == null) { if (resizeWidget == null) resizeWidgetId = null }
    val overlayOpen = openFolder != null || menuItem != null || pickerOpen || folderAddOpen || renameFolderId != null || resizeWidget != null
    val currentOnOverlayChange by rememberUpdatedState(onOverlayChange)
    DisposableEffect(overlayOpen) {
        currentOnOverlayChange(overlayOpen)
        onDispose { currentOnOverlayChange(false) }
    }
    fun showMessage(text: String) { scope.launch { snackbarHost.showSnackbar(text) } }
    fun showFull() = showMessage(fullMessage)
    val resources = LocalContext.current.resources
    fun notFitting(n: Int) = resources.getQuantityString(R.plurals.grid_some_did_not_fit, n, n)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val pageSize = IntSize(constraints.maxWidth, constraints.maxHeight)
        // One half-cell in px; a Cell(x, y, w, h) covers x*subW, y*subH, w*subW, h*subH.
        val subW = constraints.maxWidth.toFloat() / (content.columns * 2)
        val subH = constraints.maxHeight.toFloat() / (content.rows * 2)
        val rects = content.items.map { it.id to it.cell.rect(subW, subH) }
        val minTouchPx = with(density) { MinTouchTarget.toPx() }
        // What counts as "on an item" for long-press: the drawn tile widened to Compose's minimum tap target.
        val currentRects by rememberUpdatedState(rects.map { (id, r) -> id to r.atLeast(minTouchPx, minTouchPx) })
        // A placeholder (app of a paused profile) draws nothing, so it cannot be held or dragged.
        fun drawn(item: GridItem) = item is FolderItem || item is WidgetItem || (item is AppItem && item.key in apps)
        // Inside the home screen's drag, positions travel in window coordinates; this page's box converts them.
        var pageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        fun toRoot(local: Offset): Offset = pageCoords?.takeIf { it.isAttached }?.localToRoot(local) ?: local
        fun toLocal(root: Offset): Offset = pageCoords?.takeIf { it.isAttached }?.let { c -> c.localPositionOf(c.findRootCoordinates(), root) } ?: root
        /** What letting go of [source] at [local] does on this page, as the grid's own drop result. */
        fun resolve(source: DragSource, local: Offset): DropResult? {
            if (local.x < 0f || local.y < 0f || local.x >= pageSize.width || local.y >= pageSize.height) return null
            if (source is DragSource.Grid && source.pageId == pageId) return content.resolveDrop(source.itemId, local, pageSize, ::drawn)
            val item = draggedItem(source) ?: return null
            val r = content.resolveForeignDrop(item.cell.w, item.cell.h, item is AppItem, local, pageSize, ::drawn)
            // A folder app dropped back on its own folder goes nowhere.
            return if (source is DragSource.Folder && source.pageId == pageId && r is DropResult.MakeFolder && r.targetId == source.folderId) {
                DropResult.SnapBack(content.items.first { it.id == source.folderId }.cell)
            } else r
        }
        // Lambdas, not function references: Compose may keep a function reference from an earlier composition, and
        // then a drop would resolve against an old page (an app added since could not be dropped anywhere).
        val resolveNow by rememberUpdatedState<(DragSource, Offset) -> DropResult?> { source, local -> resolve(source, local) }
        val toLocalNow by rememberUpdatedState<(Offset) -> Offset> { root -> toLocal(root) }
        val dropCopy = LocalIsDropCopy.current
        if (homeDrag != null) {
            DisposableEffect(homeDrag, active, dropCopy, pageId) {
                val registers = active && dropCopy
                val target = PageDropTarget { root, source ->
                    when (val r = resolveNow(source, toLocalNow(root))) {
                        is DropResult.Move -> Hover.Accept(DropTarget.GridCell(pageId, r.cell))
                        is DropResult.MakeFolder -> Hover.Accept(DropTarget.GridMerge(pageId, r.targetId))
                        is DropResult.SnapBack -> Hover.Refuse(DropRefusal.NOT_HERE)
                        null -> null
                    }
                }
                if (registers) homeDrag.register(pageId, target)
                onDispose { if (registers) homeDrag.unregister(pageId, target) }
            }
        }
        fun ghostFor(item: GridItem): @Composable (Dp) -> Unit = { size ->
            when (item) {
                is AppItem -> AppImage(item.key, size, icons)
                is FolderItem -> FolderFace(item.apps.mapNotNull { apps[it] }.inFolderOrder(item.options.sortAz), size, icons, item.options)
                is WidgetItem -> WidgetGhost(size)
            }
        }
        val callbacks = rememberUpdatedState(
            EditCallbacks(
                hit = { at ->
                    // Same area as the tile's tap target; the nearest centre wins where two overlap.
                    content.items.filter { drawn(it) && it.cell.rect(subW, subH).atLeast(minTouchPx, minTouchPx).contains(at) }
                        .minByOrNull { (it.cell.rect(subW, subH).center - at).getDistance() }?.id
                },
                onHold = { heldId = it },
                onDragStart = { id, at ->
                    heldId = null
                    if (!locked) {
                        val item = content.items.firstOrNull { it.id == id }
                        // Widgets move only within their page, so they never join the home screen's drag.
                        if (homeDrag != null && item != null && item !is WidgetItem) homeDrag.start(DragSource.Grid(pageId, id), toRoot(at), ghostFor(item))
                        else { dragId = id; pointer = at }
                    }
                },
                onDragMove = { if (homeDrag?.active == true) homeDrag.move(toRoot(it)) else pointer = it },
                onDragEnd = { at ->
                    if (homeDrag?.active == true) { homeDrag.end(); return@EditCallbacks }
                    val id = dragId
                    dragId = null
                    when (val result = id?.let { content.resolveDrop(it, at, pageSize, ::drawn) }) {
                        is DropResult.Move -> currentOnEditEvent(GridEditEvent.Move(id, result.cell))
                        is DropResult.MakeFolder -> currentOnEditEvent(GridEditEvent.MakeFolder(id, result.targetId))
                        is DropResult.SnapBack, null -> Unit // the item stays in its cell
                    }
                },
                onHoldRelease = { heldId = null; menuItemId = it },
                onCancel = { heldId = null; dragId = null; if (homeDrag?.active == true) homeDrag.cancel() },
            ),
        )
        Box(
            Modifier.fillMaxSize().testTag("page-grid")
                // Blur the grid behind an open folder (Android 12+, when the folder look asks for it).
                .then(if (openFolder != null && folderBlurOn() && !draggingOut) Modifier.blur(16.dp).semantics { gridBlurred = true } else Modifier)
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { at ->
                        if (currentRects.none { (_, r) -> r.contains(at) }) {
                            currentOnEditEvent(GridEditEvent.LongPressEmpty)
                        }
                    })
                }
                .onGloballyPositioned { pageCoords = it }
                .editGestures(callbacks),
        ) {
            content.items.forEach { item ->
                // Keyed by item id: a tile's state moves with the item, not with the slot.
                key(item.id) {
                    val r = rects.first { it.first == item.id }.second
                    val w = with(density) { r.width.toDp() }
                    val h = with(density) { r.height.toDp() }
                    // Compose's pointer hit test already widens a clickable to a 48 dp minimum touch target
                    // (touchBoundsInRoot) without changing its drawn bounds, so no extra padding is needed.
                    // A cover folder (one with an app on show) also offers "Open folder", since its tap opens the first app.
                    val coverOpen = (item as? FolderItem)?.takeIf { f -> f.options.cover && f.apps.any { it in apps } }?.let {
                        CustomAccessibilityAction(openFolderLabel) { openFolderId = it.id; onOpenFolder(it.id); true }
                    }
                    val tile = Modifier
                        .offset { IntOffset(r.left.roundToInt(), r.top.roundToInt()) }
                        .size(w, h)
                        .alpha(if (item.id == dragId || item.id == heldId || homeDrag?.source == DragSource.Grid(pageId, item.id)) 0.4f else 1f)
                        .semantics {
                            // Picked up (held or dragged) reads as selected to accessibility and to tests.
                            selected = item.id == dragId || item.id == heldId
                            customActions = if (item is WidgetItem) listOf(CustomAccessibilityAction(widgetEditLabel) { menuItemId = item.id; true })
                            else listOfNotNull(CustomAccessibilityAction(editLabel) { menuItemId = item.id; true }, coverOpen) +
                                if (locked) emptyList() else otherPages.map { (id, n) ->
                                    CustomAccessibilityAction(moveToPageLabel.format(n)) {
                                        currentOnEditEvent(GridEditEvent.MoveToPage(DragSource.Grid(pageId, item.id), id)); true
                                    }
                                }
                        }
                    val iconSize = gridIconSize(w, h, homeScale.icon)
                    when (item) {
                        is AppItem -> apps[item.key]?.let { app ->
                            val name = item.label ?: app.label
                            AppIcon(
                                key = app.key, label = name, iconSize = iconSize, showLabel = showLabels,
                                available = true, icons = icons, onTap = { onLaunch(app.key, it) },
                                modifier = tile.semantics {
                                    role = Role.Button
                                    if (showLabels) contentDescription = name
                                },
                            )
                        }
                        is FolderItem -> {
                            val visible = item.apps.mapNotNull { apps[it] }.inFolderOrder(item.options.sortAz)
                            FolderTile(
                                folder = item, visible = visible, iconSize = iconSize, showLabel = showLabels,
                                icons = icons, modifier = tile,
                                onTap = {
                                    openFolderId = item.id
                                    onOpenFolder(item.id)
                                },
                                onLaunchFirst = { onLaunch(it, null) },
                            )
                        }
                        is WidgetItem -> WidgetFrame(
                            ref = item.widget, visible = active,
                            onSetUp = { currentOnWidgetEvent(WidgetEvent.SetUp(pageId, item.id)) },
                            onRemove = { currentOnWidgetEvent(WidgetEvent.Remove(pageId, item.id)) },
                            modifier = tile.testTag("widget-${item.id}"),
                        )
                    }
                }
            }
            // Inside the home drag: the outline for what a drop on this page would do (the ghost is drawn by PageHost).
            val homeSource = homeDrag?.source
            if (homeSource != null && homeDrag.hoverPageId == pageId) {
                val local = toLocal(homeDrag.pointer)
                val own = (homeSource as? DragSource.Grid)?.takeIf { it.pageId == pageId }?.let { s -> content.items.firstOrNull { it.id == s.itemId }?.cell }
                DragLayer(
                    pointer = local,
                    result = resolve(homeSource, local),
                    subW = subW, subH = subH,
                    targetRect = { id -> rects.firstOrNull { it.first == id }?.second },
                    ghost = {},
                    ownCell = own ?: Cell(-1, -1),
                    showGhost = false,
                )
            }
            val dragged = content.items.firstOrNull { it.id == dragId }
            if (dragged != null) {
                DragLayer(
                    pointer = pointer,
                    result = content.resolveDrop(dragged.id, pointer, pageSize, ::drawn),
                    subW = subW, subH = subH,
                    targetRect = { id -> rects.firstOrNull { it.first == id }?.second },
                    ghost = { size ->
                        when (dragged) {
                            is AppItem -> AppImage(dragged.key, size, icons)
                            is FolderItem -> FolderFace(dragged.apps.mapNotNull { apps[it] }.inFolderOrder(dragged.options.sortAz), size, icons, dragged.options)
                            is WidgetItem -> WidgetGhost(size)
                        }
                    },
                    ownCell = dragged.cell,
                )
            }
        }
        openFolder?.let { folder ->
            // Apps show their name in this folder, where one was given; the order (A–Z included) follows what's shown.
            val shown = folder.apps.mapNotNull { k -> apps[k]?.let { e -> folder.labelOf(k)?.let { e.copy(label = it) } ?: e } }
                .inFolderOrder(folder.options.sortAz)
            // Moves are between the apps on show; the position is in the folder's full order, hidden apps included.
            fun move(key: AppKey, target: AppKey) {
                if (key == target) return
                if (folder.options.sortAz) {
                    // The order on show becomes the saved order, with this move applied and hidden apps kept at the end.
                    val keys = shown.map { it.key }
                    val moved = (keys - key).toMutableList().apply { add(keys.indexOf(target).coerceIn(0, size), key) }
                    currentOnEditEvent(GridEditEvent.ReorderFolder(folder.id, moved + folder.apps.filterNot { it in keys }))
                } else {
                    currentOnEditEvent(GridEditEvent.MoveInFolder(folder.id, key, folder.apps.indexOf(target)))
                }
            }
            fun removeOut(key: AppKey) {
                // removeFromFolder does nothing on a full grid, so say so instead of staying silent.
                if (firstFreeCell(content) == null) showFull()
                else currentOnEditEvent(GridEditEvent.RemoveFromFolder(folder.id, key))
            }
            FolderSheet(
                title = folder.title,
                apps = shown,
                icons = icons,
                onLaunch = { key, bounds ->
                    openFolderId = null
                    onLaunch(key, bounds)
                },
                onDismiss = { openFolderId = null },
                onAppLongPress = { folderMenuKey = it },
                onMove = { k, t -> if (!locked) move(k, t) },
                onRemove = { k -> if (!locked) removeOut(k) },
                onDragOut = { key, at ->
                    val d = homeDrag
                    if (d == null || locked) false
                    else { d.start(DragSource.Folder(pageId, folder.id, key), at) { size -> AppImage(key, size, icons) }; true }
                },
                otherPages = if (locked) emptyList() else otherPages,
                onMoveToPage = { key, id -> currentOnEditEvent(GridEditEvent.MoveToPage(DragSource.Folder(pageId, folder.id, key), id)) },
            )
            folderMenuKey?.let { key ->
                ItemMenu(
                    title = shown.firstOrNull { it.key == key }?.label ?: apps[key]?.label ?: "",
                    actions = if (locked) listOf(MenuAction(stringResource(R.string.menu_unlock_layout), "menu-unlock") {
                        folderMenuKey = null
                        onUnlock()
                    }) else buildList {
                        val i = shown.indexOfFirst { it.key == key }
                        if (i > 0) add(MenuAction(stringResource(R.string.grid_menu_move_left), "menu-move-left") {
                            folderMenuKey = null
                            move(key, shown[i - 1].key)
                        })
                        if (i in 0 until shown.lastIndex) add(MenuAction(stringResource(R.string.grid_menu_move_right), "menu-move-right") {
                            folderMenuKey = null
                            move(key, shown[i + 1].key)
                        })
                        add(MenuAction(stringResource(R.string.grid_menu_remove_from_folder), "menu-remove-from-folder") {
                            folderMenuKey = null
                            removeOut(key)
                        })
                        add(MenuAction(stringResource(R.string.grid_menu_rename), "menu-rename-app") {
                            folderMenuKey = null
                            renameInFolderKey = key
                        })
                        if (folder.labelOf(key) != null) add(MenuAction(stringResource(R.string.grid_menu_reset_name), "menu-reset-name") {
                            folderMenuKey = null
                            currentOnEditEvent(GridEditEvent.RenameInFolder(folder.id, key, null))
                        })
                        add(MenuAction(stringResource(R.string.grid_menu_change_icon), "menu-change-icon") {
                            folderMenuKey = null
                            currentOnEditEvent(GridEditEvent.ChangeIcon(key))
                        })
                        if (key in customIcons) add(MenuAction(stringResource(R.string.grid_menu_reset_icon), "menu-reset-icon") {
                            folderMenuKey = null
                            currentOnEditEvent(GridEditEvent.ResetIcon(key))
                        })
                    },
                    onDismiss = { folderMenuKey = null },
                )
            }
            renameInFolderKey?.takeIf { it in folder.apps }?.let { key ->
                val real = apps[key]?.label.orEmpty()
                FolderNameSheet(
                    title = stringResource(R.string.grid_rename_app_title),
                    initial = folder.labelOf(key) ?: real,
                    onSave = { name ->
                        renameInFolderKey = null
                        currentOnEditEvent(GridEditEvent.RenameInFolder(folder.id, key, name.takeUnless { it == real }))
                    },
                    onDismiss = { renameInFolderKey = null },
                )
            }
        }
        resizeWidget?.let { item ->
            WidgetResizeSheet(
                width = item.cell.w, height = item.cell.h,
                allowed = { w, h -> w != null && w >= 2 && h >= 2 && content.fits(item.cell.copy(w = w, h = h), ignoring = item.id) },
                onDone = { w, h ->
                    resizeWidgetId = null
                    if (w != null && (w != item.cell.w || h != item.cell.h)) currentOnWidgetEvent(WidgetEvent.ResizeGrid(pageId, item.id, w, h))
                },
                onDismiss = { resizeWidgetId = null },
            )
        }
        menuItem?.let { item ->
            val unlock = MenuAction(stringResource(R.string.menu_unlock_layout), "menu-unlock") {
                menuItemId = null
                onUnlock()
            }
            val actions = if (locked) when (item) {
                is AppItem -> listOf(
                    MenuAction(stringResource(R.string.grid_menu_app_info), "menu-app-info") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.AppInfo(item.key))
                    },
                    unlock,
                )
                is FolderItem -> listOf(
                    MenuAction(openFolderLabel, "menu-open-folder") {
                        menuItemId = null
                        openFolderId = item.id
                        onOpenFolder(item.id)
                    },
                    unlock,
                )
                is WidgetItem -> listOf(unlock)
            } else when (item) {
                is AppItem -> listOfNotNull(
                    MenuAction(stringResource(R.string.grid_menu_remove), "menu-remove") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.Remove(item.id))
                    },
                    MenuAction(stringResource(R.string.grid_menu_rename), "menu-rename-app") {
                        menuItemId = null
                        renameAppId = item.id
                    },
                    if (item.label != null) MenuAction(stringResource(R.string.grid_menu_reset_name), "menu-reset-name") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.RenameApp(item.id, null))
                    } else null,
                    MenuAction(stringResource(R.string.grid_menu_change_icon), "menu-change-icon") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.ChangeIcon(item.key))
                    },
                    if (item.key in customIcons) MenuAction(stringResource(R.string.grid_menu_reset_icon), "menu-reset-icon") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.ResetIcon(item.key))
                    } else null,
                    MenuAction(stringResource(R.string.grid_menu_app_info), "menu-app-info") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.AppInfo(item.key))
                    },
                )
                is FolderItem -> listOfNotNull(
                    // A cover folder's tap opens its first app, so the menu offers the folder itself first.
                    if (item.options.cover && item.apps.any { it in apps }) {
                        MenuAction(openFolderLabel, "menu-open-folder") {
                            menuItemId = null
                            openFolderId = item.id
                            onOpenFolder(item.id)
                        }
                    } else null,
                    MenuAction(stringResource(R.string.grid_menu_rename), "menu-rename") {
                        menuItemId = null
                        renameFolderId = item.id
                    },
                    MenuAction(stringResource(R.string.grid_menu_change_icon), "menu-folder-change-icon") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.ChangeFolderIcon(item.id))
                    },
                    if (item.options.icon != null) MenuAction(stringResource(R.string.grid_menu_reset_icon), "menu-folder-reset-icon") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.ResetFolderIcon(item.id))
                    } else null,
                    MenuAction(stringResource(R.string.grid_menu_folder_options), "menu-folder-options") {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.OpenFolderOptions(item.id))
                    },
                    MenuAction(
                        stringResource(R.string.grid_menu_remove_folder), "menu-remove",
                        hint = stringResource(R.string.grid_menu_remove_folder_hint),
                    ) {
                        menuItemId = null
                        currentOnEditEvent(GridEditEvent.Remove(item.id))
                    },
                )
                is WidgetItem -> listOf(
                    MenuAction(stringResource(R.string.widget_menu_resize), "menu-widget-resize") {
                        menuItemId = null
                        resizeWidgetId = item.id
                    },
                    MenuAction(stringResource(R.string.widget_remove), "menu-remove") {
                        menuItemId = null
                        currentOnWidgetEvent(WidgetEvent.Remove(pageId, item.id))
                    },
                )
            }
            ItemMenu(
                title = when (item) { is AppItem -> item.label ?: apps[item.key]?.label ?: ""; is FolderItem -> item.title; is WidgetItem -> stringResource(R.string.widget_menu_title) },
                actions = actions,
                onDismiss = { menuItemId = null },
            )
        }
        if (pickerOpen) {
            AppPickerSheet(
                apps = pickerApps,
                icons = icons,
                title = stringResource(R.string.picker_title),
                doneLabel = { resources.getString(R.string.picker_add_n, it) },
                minimum = 1,
                onDone = { keys ->
                    currentOnPickerOpenChange(false)
                    // The op stops at the first app with no room; say how many were left out.
                    val fits = content.withAppsPlaced(keys).items.size - content.items.size
                    if (fits == 0) showFull()
                    else {
                        currentOnEditEvent(GridEditEvent.AddApps(keys))
                        if (fits < keys.size) showMessage(notFitting(keys.size - fits))
                    }
                },
                onDismiss = { currentOnPickerOpenChange(false) },
            )
        }
        content.items.filterIsInstance<AppItem>().firstOrNull { it.id == renameAppId }?.let { item ->
            val real = apps[item.key]?.label.orEmpty()
            FolderNameSheet(
                title = stringResource(R.string.grid_rename_app_title),
                initial = item.label ?: real,
                onSave = { name ->
                    renameAppId = null
                    // Saving the app's own name clears the tile's name instead of storing a copy of it.
                    currentOnEditEvent(GridEditEvent.RenameApp(item.id, name.takeUnless { it == real }))
                },
                onDismiss = { renameAppId = null },
            )
        }
        content.items.filterIsInstance<FolderItem>().firstOrNull { it.id == renameFolderId }?.let { folder ->
            FolderNameSheet(
                title = stringResource(R.string.grid_rename_title),
                initial = folder.title,
                onSave = { name ->
                    renameFolderId = null
                    currentOnEditEvent(GridEditEvent.RenameFolder(folder.id, name))
                },
                onDismiss = { renameFolderId = null },
            )
        }
        if (folderAddOpen) {
            // Whether there was room when Add folder opened; with none, say so instead of asking for a name.
            val roomAtOpen = remember { firstFreeCell(content) != null }
            var folderName by remember { mutableStateOf<String?>(null) }
            fun close() = currentOnFolderAddOpenChange(false)
            LaunchedEffect(Unit) { if (!roomAtOpen) { showFull(); close() } }
            val name = folderName
            if (roomAtOpen && name == null) {
                FolderNameSheet(
                    title = stringResource(R.string.grid_new_folder_title),
                    initial = stringResource(R.string.grid_folder_default_name),
                    onSave = { folderName = it },
                    onDismiss = ::close,
                )
            } else if (roomAtOpen && name != null) {
                AppPickerSheet(
                    apps = pickerApps,
                    icons = icons,
                    title = stringResource(R.string.picker_folder_title, name),
                    doneLabel = { resources.getString(R.string.picker_done_n, it) },
                    minimum = 2,
                    onDone = { keys ->
                        close()
                        // The page may have filled while the picker was open.
                        if (firstFreeCell(content) == null) showFull()
                        else currentOnEditEvent(GridEditEvent.AddFolder(name, keys))
                    },
                    onDismiss = ::close,
                )
            }
        }
        SnackbarHost(snackbarHost, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

internal fun net.cybercoretech.rewind.model.Cell.rect(subW: Float, subH: Float) =
    androidx.compose.ui.geometry.Rect(x * subW, y * subH, (x + w) * subW, (y + h) * subH)

private fun androidx.compose.ui.geometry.Rect.contains(p: Offset) = p.x in left..right && p.y in top..bottom
