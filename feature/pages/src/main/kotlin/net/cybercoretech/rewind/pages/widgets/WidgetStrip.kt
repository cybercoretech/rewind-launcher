package net.cybercoretech.rewind.pages.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.stripHeightRange
import net.cybercoretech.rewind.model.stripRoom
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.grid.edit.ItemMenu
import net.cybercoretech.rewind.pages.grid.edit.MenuAction
import net.cybercoretech.rewind.pages.grid.edit.consumingLongPress

/** Which strip widget has its menu or resize sheet open; shared by [WidgetStrip] and [WidgetStripMenus]. */
@Stable
class WidgetStripState {
    var menuId by mutableStateOf<String?>(null)
    var resizeId by mutableStateOf<String?>(null)
    val open: Boolean get() = menuId != null || resizeId != null
}

@Composable
fun rememberWidgetStripState(): WidgetStripState = remember { WidgetStripState() }

/**
 * Where the strip sits inside the page, so the page's empty-space long-press can skip it: a widget view that
 * ignores touches would otherwise let both the widget menu and the page sheet open. Set [root] on the node that
 * takes the long-press and [strip] on the strip.
 */
class WidgetStripBounds {
    var root: LayoutCoordinates? = null
    var strip: LayoutCoordinates? = null

    /** Whether [offset], in [root]'s space, falls on the strip. */
    fun contains(offset: Offset): Boolean {
        val r = root ?: return false
        val s = strip ?: return false
        if (!r.isAttached || !s.isAttached) return false
        return r.localBoundingBoxOf(s).contains(offset)
    }
}

@Composable
fun rememberWidgetStripBounds(): WidgetStripBounds = remember { WidgetStripBounds() }

/**
 * A List or Modules page's widgets, stacked full width; each is [StripWidget.height] half-cells of [halfCellHeight].
 * Long-press (or TalkBack's "Edit widget") opens its menu through [state]; draw [WidgetStripMenus] over the page.
 * An empty strip draws nothing.
 */
@Composable
fun WidgetStrip(
    pageId: String,
    widgets: List<StripWidget>,
    halfCellHeight: Dp,
    visible: Boolean,
    state: WidgetStripState,
    onEvent: (WidgetEvent) -> Unit,
    modifier: Modifier = Modifier,
    /** The most the strip may take; past it (a strip over its room after a conversion) it scrolls. */
    maxHeight: Dp = Dp.Infinity,
) {
    if (widgets.isEmpty()) return
    val editLabel = stringResource(R.string.widget_edit)
    Column(modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState()).testTag("widget-strip")) {
        widgets.forEach { w ->
            androidx.compose.runtime.key(w.id) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().height(halfCellHeight * w.height).testTag("strip-widget-${w.id}")
                        .semantics { customActions = listOf(CustomAccessibilityAction(editLabel) { state.menuId = w.id; true }) }
                        .consumingLongPress { state.menuId = w.id }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    WidgetFrame(
                        ref = w.widget, visible = visible,
                        onSetUp = { onEvent(WidgetEvent.SetUp(pageId, w.id)) },
                        onRemove = { onEvent(WidgetEvent.Remove(pageId, w.id)) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

/** The strip's menu and resize sheet, drawn over the whole page. */
@Composable
fun WidgetStripMenus(
    pageId: String,
    widgets: List<StripWidget>,
    gridRows: Int,
    locked: Boolean,
    state: WidgetStripState,
    onEvent: (WidgetEvent) -> Unit,
    onUnlock: () -> Unit,
) {
    val menuIndex = widgets.indexOfFirst { it.id == state.menuId }
    if (state.menuId != null && menuIndex < 0) state.menuId = null
    fun others(id: String) = widgets.filter { it.id != id }.sumOf { it.height }
    val resize = widgets.firstOrNull { it.id == state.resizeId }
    if (state.resizeId != null && resize == null) state.resizeId = null
    if (menuIndex >= 0) {
        val w = widgets[menuIndex]
        fun close() { state.menuId = null }
        val actions = if (locked) listOf(
            MenuAction(stringResource(R.string.menu_unlock_layout), "menu-unlock") { close(); onUnlock() },
        ) else listOfNotNull(
            MenuAction(stringResource(R.string.widget_menu_resize), "menu-strip-resize") { close(); state.resizeId = w.id },
            if (menuIndex > 0) MenuAction(stringResource(R.string.widget_menu_move_up), "menu-strip-up") { close(); onEvent(WidgetEvent.Move(pageId, w.id, -1)) } else null,
            if (menuIndex < widgets.lastIndex) MenuAction(stringResource(R.string.widget_menu_move_down), "menu-strip-down") { close(); onEvent(WidgetEvent.Move(pageId, w.id, 1)) } else null,
            MenuAction(stringResource(R.string.widget_remove), "menu-remove") { close(); onEvent(WidgetEvent.Remove(pageId, w.id)) },
        )
        ItemMenu(stringResource(R.string.widget_menu_title), actions, onDismiss = ::close)
    }
    resize?.let { w ->
        WidgetResizeSheet(
            width = null, height = w.height,
            // The whole strip stays within its room, so the page keeps space for its own rows.
            allowed = { _, h -> h >= 2 && h in stripHeightRange(gridRows) && others(w.id) + h <= stripRoom(gridRows) },
            onDone = { _, h ->
                state.resizeId = null
                if (h != w.height) onEvent(WidgetEvent.ResizeStrip(pageId, w.id, h))
            },
            onDismiss = { state.resizeId = null },
        )
    }
}
