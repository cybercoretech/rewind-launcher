package net.cybercoretech.rewind.pages.modules

import androidx.compose.ui.layout.onGloballyPositioned
import net.cybercoretech.rewind.pages.widgets.rememberWidgetStripBounds
import net.cybercoretech.rewind.model.stripRoom
import net.cybercoretech.rewind.pages.widgets.rememberWidgetStripState
import net.cybercoretech.rewind.pages.widgets.WidgetStripMenus
import net.cybercoretech.rewind.pages.widgets.WidgetStrip
import net.cybercoretech.rewind.pages.widgets.WidgetEvent
import net.cybercoretech.rewind.model.StripWidget
import androidx.compose.foundation.layout.BoxWithConstraints
import android.graphics.Rect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.modules.PageApp
import net.cybercoretech.rewind.modules.modulePageSections
import net.cybercoretech.rewind.modules.selectedOrFirst
import net.cybercoretech.rewind.pages.AppIcon
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.drawer.modules.FirstRun
import net.cybercoretech.rewind.pages.drawer.modules.GlyphTile
import net.cybercoretech.rewind.pages.drawer.modules.ModulesMenu
import net.cybercoretech.rewind.pages.drawer.modules.ModulesOverlay
import net.cybercoretech.rewind.pages.drawer.modules.ModulesOverlayState
import net.cybercoretech.rewind.pages.drawer.modules.ModulesOverlays
import net.cybercoretech.rewind.pages.drawer.modules.modulesActions
import net.cybercoretech.rewind.pages.drawer.modules.rememberModulesOverlayState
import net.cybercoretech.rewind.pages.grid.edit.MenuAction
import net.cybercoretech.rewind.theme.ui.RewindTheme

private val TILE = 52.dp
private val TAB_TILE = 36.dp
private const val LEFT_SHARE = 0.38f

/**
 * The Modules page: module names down the left (the selected one highlighted, then + New), the selected module's apps
 * on the right (its own apps, then each sub-folder's under a heading, then an Add apps tile). It shows the same
 * [modules] as the Modules drawer and changes them through [onEdit]. Other is never shown here. The selection is
 * hoisted ([selected], [onSelect]) so home can keep it across restarts; a selection that is gone falls back to the
 * first module. A long press on empty space calls [onLongPressEmpty]; [onOverlayChange] reports open menus and sheets
 * so the pager holds still meanwhile.
 */
@Composable
fun ModulesPage(
    modules: ModulesConfig,
    visible: List<AppEntry>,
    icons: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onEdit: (ModulesEdit) -> Unit,
    onChangeIcon: (AppKey) -> Unit,
    onLongPressEmpty: () -> Unit,
    onOverlayChange: (Boolean) -> Unit,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    /** Advanced options → Layout lock: every menu offers only [onUnlock]. */
    locked: Boolean = false,
    onUnlock: () -> Unit = {},
    /** This page's id inside the home screen's drag: it never takes a drop. */
    pageId: String = "",
    /** This page's widget strip, above the modules. */
    widgets: List<StripWidget> = emptyList(),
    /** The configured grid rows: a strip widget's height is in half-cells of the page height / (rows * 2). */
    gridRows: Int = 6,
    /** False while the page is out of sight: its widgets get no updates. */
    active: Boolean = true,
    onWidgetEvent: (WidgetEvent) -> Unit = {},
) {
    val homeDrag = net.cybercoretech.rewind.pages.drag.LocalHomeDrag.current
    if (homeDrag != null) {
        val dropCopy = net.cybercoretech.rewind.pages.drag.LocalIsDropCopy.current
        androidx.compose.runtime.DisposableEffect(homeDrag, dropCopy, pageId) {
            val target = net.cybercoretech.rewind.pages.drag.PageDropTarget { _, _ ->
                net.cybercoretech.rewind.pages.drag.Hover.Refuse(net.cybercoretech.rewind.pages.drag.DropRefusal.NOT_HERE)
            }
            if (dropCopy) homeDrag.register(pageId, target)
            onDispose { if (dropCopy) homeDrag.unregister(pageId, target) }
        }
    }
    val state = rememberModulesOverlayState()
    val stripState = rememberWidgetStripState()
    LaunchedEffect(state.isOpen, stripState.open) { onOverlayChange(state.isOpen || stripState.open) }
    val stripBounds = rememberWidgetStripBounds()
    val root = modifier.fillMaxSize().testTag("modules-page").onGloballyPositioned { stripBounds.root = it }
        // The widget strip has its own menu: a hold there is not a hold on the page.
        .pointerInput(Unit) { detectTapGestures(onLongPress = { if (!stripBounds.contains(it)) onLongPressEmpty() }) }
    BoxWithConstraints(root) {
    val stripHalfCell = maxHeight / (gridRows * 2)
    Column(Modifier.fillMaxSize()) {
    WidgetStrip(pageId, widgets, stripHalfCell, visible = active, state = stripState, onEvent = onWidgetEvent, maxHeight = stripHalfCell * stripRoom(gridRows),
        modifier = Modifier.onGloballyPositioned { stripBounds.strip = it })
    if (!modules.setUp) {
        Box(Modifier.weight(1f).fillMaxWidth()) { FirstRun(onChoose = { auto -> onEdit(ModulesEdit.SetUp(auto, visible)) }, Modifier) }
    } else {
    val current = modules.selectedOrFirst(selected)
    val category = modules.categories.firstOrNull { it.id == current }
    Row(Modifier.weight(1f).fillMaxWidth()) {
        val unlock = if (locked) onUnlock else null
        ModuleTabs(modules, current, state, onEdit, onSelect, Modifier.fillMaxWidth(LEFT_SHARE).fillMaxHeight(), unlock)
        Box(Modifier.weight(1f).fillMaxHeight()) {
            if (category == null) {
                Text(
                    stringResource(R.string.modules_page_empty), color = RewindTheme.current.tokens.text,
                    fontFamily = RewindTheme.current.body, fontSize = 16.sp,
                    modifier = Modifier.align(Alignment.Center).testTag("modules-page-empty"),
                )
            } else {
                ModuleApps(modules, category, visible, icons, onLaunch, onChangeIcon, showLabels, state, onEdit, unlock)
            }
        }
    }
    }
    }
    WidgetStripMenus(pageId, widgets, gridRows, locked, stripState, onWidgetEvent, onUnlock)
    }
    ModulesOverlays(state = state, visible = visible, modules = modules, icons = icons, onEdit = onEdit)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ModuleTabs(
    modules: ModulesConfig,
    current: String?,
    state: ModulesOverlayState,
    onEdit: (ModulesEdit) -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier,
    /** Non-null while the layout is locked: every menu offers only this. */
    unlock: (() -> Unit)? = null,
) {
    val theme = RewindTheme.current
    val tokens = theme.tokens
    val drawerActions = modulesActions(state, modules, onEdit)
    val newTitle = stringResource(R.string.modules_page_new_title)
    LazyColumn(modifier.testTag("modules-page-tabs"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(modules.categories, key = { it.id }) { c ->
            val isSelected = c.id == current
            // The page's module menu: the drawer's, without Add sub-folder (sub-folders are made in the drawer).
            val actions = if (unlock != null) listOf(unlockAction(state, unlock))
            else drawerActions(ModulesMenu.Category(c.id)).filter { it.tag != "modules-action-add-folder" }
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 8.dp, end = 4.dp)
                    .then(if (isSelected) Modifier.background(tokens.accent.copy(alpha = 0.22f), shape).border(1.dp, tokens.accent, shape) else Modifier)
                    .testTag("modules-page-tab-${c.id}")
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                        customActions = actions.map { a -> CustomAccessibilityAction(a.label) { a.onClick(); true } }
                    }
                    .combinedClickable(
                        onLongClick = { state.open = ModulesOverlay.Actions(c.name, actions) },
                        onClick = { onSelect(c.id) },
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphTile(c.name, c.glyph, TAB_TILE)
                Spacer(Modifier.width(10.dp))
                Text(
                    c.name, color = if (isSelected) tokens.accent else tokens.text, fontFamily = theme.body, fontSize = 16.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "modules-page-new") {
            Text(
                stringResource(R.string.modules_page_new), color = tokens.accent, fontFamily = theme.body, fontSize = 16.sp,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("modules-page-new")
                    .combinedClickable(role = Role.Button) {
                        state.open = ModulesOverlay.Name(newTitle, "") { ModulesEdit.AddCategory(it) }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ModuleApps(
    modules: ModulesConfig,
    category: ModuleCategory,
    visible: List<AppEntry>,
    icons: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onChangeIcon: (AppKey) -> Unit,
    showLabels: Boolean,
    state: ModulesOverlayState,
    onEdit: (ModulesEdit) -> Unit,
    unlock: (() -> Unit)? = null,
) {
    val theme = RewindTheme.current
    val tokens = theme.tokens
    val sections = remember(modules, visible, category.id) { modulePageSections(modules, visible, category.id) }
    val addAppsTo = stringResource(R.string.modules_page_add_apps_to, category.name)
    val alsoAdd = stringResource(R.string.modules_page_also_add_to)
    val moveTo = stringResource(R.string.modules_move_to)
    val changeIcon = stringResource(R.string.modules_page_change_icon)
    val rename = stringResource(R.string.modules_rename)
    val removeFrom = stringResource(R.string.modules_page_remove_from, category.name)
    val addApps = stringResource(R.string.modules_add_apps)
    fun appActions(app: PageApp): List<MenuAction> {
        fun act(label: String, tag: String, run: () -> Unit) = MenuAction(label, "modules-page-action-$tag") { run() }
        fun edit(e: ModulesEdit) { state.close(); onEdit(e) }
        return listOf(
            act(addAppsTo, "add-apps") { state.open = ModulesOverlay.Picker(category.id) },
            act(alsoAdd, "also-add") { state.open = ModulesOverlay.Target { target -> edit(ModulesEdit.AddApps(target, listOf(app.key))) } },
            act(moveTo, "move-to") { state.open = ModulesOverlay.Target { target -> edit(ModulesEdit.MoveRow(app.rowId, target)) } },
            act(changeIcon, "change-icon") { state.close(); onChangeIcon(app.key) },
            act(rename, "rename") { state.open = ModulesOverlay.Name(rename, app.label) { ModulesEdit.Rename(app.rowId, it) } },
            act(removeFrom, "remove") { edit(ModulesEdit.Delete(app.rowId)) },
        )
    }
    LazyVerticalGrid(
        GridCells.Adaptive(76.dp),
        Modifier.fillMaxSize().testTag("modules-page-apps"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sections.forEach { section ->
            val title = section.title
            if (title != null) {
                item(key = "heading-${section.folderId}", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        title, color = tokens.accent, fontFamily = theme.body, fontSize = 13.sp,
                        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 2.dp)
                            .testTag("modules-page-heading-${section.folderId}").semantics { heading() },
                    )
                }
            }
            items(section.apps.size, key = { section.apps[it].rowId }) { i ->
                val app = section.apps[i]
                val actions = if (unlock != null) listOf(unlockAction(state, unlock)) else appActions(app)
                Box(
                    Modifier.testTag("modules-page-app-${app.rowId}").semantics(mergeDescendants = true) {
                        stateDescription = category.name
                        customActions = actions.map { a -> CustomAccessibilityAction(a.label) { a.onClick(); true } }
                    },
                ) {
                    AppIcon(
                        key = app.key, label = app.label, iconSize = TILE * net.cybercoretech.rewind.pages.LocalHomeScale.current.icon, showLabel = showLabels, available = true, icons = icons,
                        onTap = { onLaunch(app.key, it) },
                        onLongPress = { state.open = ModulesOverlay.Actions(app.label, actions) },
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                    )
                }
            }
        }
        item(key = "modules-page-add-apps") {
            Column(
                Modifier.padding(4.dp).testTag("modules-page-add-apps")
                    .semantics(mergeDescendants = true) { role = Role.Button }
                    .combinedClickable { state.open = ModulesOverlay.Picker(category.id) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val shape = RoundedCornerShape(TILE * 0.22f)
                Box(Modifier.size(TILE).border(1.dp, tokens.accent, shape), contentAlignment = Alignment.Center) {
                    Text("+", color = tokens.accent, fontFamily = theme.display, fontSize = 26.sp)
                }
                if (showLabels) Text(
                    addApps, color = tokens.text, fontFamily = theme.body, fontSize = 11.sp, maxLines = 1,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(2.dp),
                )
            }
        }
    }
}

/** The only menu entry while the layout is locked. */
@Composable
private fun unlockAction(state: ModulesOverlayState, onUnlock: () -> Unit): MenuAction =
    MenuAction(stringResource(R.string.menu_unlock_layout), "modules-page-action-unlock") { state.close(); onUnlock() }
