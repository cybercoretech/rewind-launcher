package net.cybercoretech.rewind.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.cybercoretech.rewind.home.PageChange
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.addPage
import net.cybercoretech.rewind.model.convertPage
import net.cybercoretech.rewind.model.hasModulesPage
import net.cybercoretech.rewind.model.removePage
import net.cybercoretech.rewind.model.setHome
import net.cybercoretech.rewind.pages.grid.edit.ItemMenu
import net.cybercoretech.rewind.pages.grid.edit.MenuAction
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import net.cybercoretech.rewind.model.movePage
import net.cybercoretech.rewind.pages.reorder.ReorderAutoScroll
import net.cybercoretech.rewind.pages.reorder.ReorderState
import net.cybercoretech.rewind.pages.reorder.reorderable
import net.cybercoretech.rewind.pages.reorder.rememberReorderState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.PageType
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.pageNumber
import net.cybercoretech.rewind.model.setShowDock
import net.cybercoretech.rewind.model.type
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.comfortTarget

/** The Rewind glyph for each page type (Rewind has no list, grid or modules glyph: the closest of its own). */
private val PageType.glyph: String get() = when (this) {
    PageType.LIST -> "tasks"
    PageType.GRID -> "launcher"
    PageType.MODULES -> "books"
}

/** "List", "Grid 2", "Modules": the type, numbered only when more than one page has it. */
@Composable
internal fun pageName(config: RewindConfig, page: Page): String {
    val type = stringResource(
        when (page.type) {
            PageType.LIST -> R.string.pages_list
            PageType.GRID -> R.string.pages_grid
            PageType.MODULES -> R.string.pages_modules
        },
    )
    val n = config.pageNumber(page.id)
    return if (n == null) type else stringResource(R.string.pages_numbered, type, n)
}

/**
 * Settings → Home screen → Pages: every page in order with its type glyph and name, a home marker on the home page,
 * and its Dock switch. Every change is an existing op from `PageOps.kt` handed to [onApply].
 */
@Composable
internal fun PagesManager(config: RewindConfig, onApply: ((RewindConfig) -> RewindConfig) -> Unit, access: SettingsAccess, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    val locked = config.layoutLocked
    var menuFor by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    // A menu for a page that is gone (removed elsewhere, or Undo) closes rather than act on another page.
    val menuPage = menuFor?.let { id -> config.pages.firstOrNull { it.id == id } }
    if (menuFor != null && (menuPage == null || locked)) menuFor = null
    if (locked) adding = false
    val reorder = rememberReorderState()
    val viewport = remember { floatArrayOf(0f, 0f) }
    ReorderAutoScroll(reorder, scroll) { if (viewport[1] > viewport[0]) viewport[0]..viewport[1] else null }
    Box(modifier) {
        Column(
            Modifier.fillMaxSize()
                .onPlaced { c -> val y = c.positionInWindow().y; viewport[0] = y; viewport[1] = y + c.size.height }
                .verticalScroll(scroll).padding(bottom = 16.dp),
        ) {
            if (locked) {
                Text(
                    stringResource(R.string.pages_locked_note),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag("pages-locked-note"),
                    color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp,
                )
                ValueRow(stringResource(R.string.sheet_unlock), "pages-unlock", "") { onApply { it.copy(layoutLocked = false) } }
            }
            config.pages.forEachIndexed { index, page ->
                // Keyed by page, so a moved row (and TalkBack's focus) goes with its page.
                key(page.id) { PageRow(config, page, index, locked, reorder, onApply) { menuFor = page.id } }
            }
            if (!locked) ValueRow(stringResource(R.string.sheet_add_page), "pages-add", "") { adding = true }
        }
        if (menuPage != null) {
            val id = menuPage.id
            val isGrid = menuPage.content is GridContent
            ItemMenu(
                title = pageName(config, menuPage),
                actions = buildList {
                    if (config.homePageId != id) add(MenuAction(stringResource(R.string.sheet_make_home), "pages-menu-home") {
                        menuFor = null
                        onApply { it.setHome(id) }
                    })
                    // The Modules page has no other form to change into.
                    if (menuPage.content !is ModulesContent) add(
                        MenuAction(stringResource(if (isGrid) R.string.sheet_to_list else R.string.sheet_to_grid), "pages-menu-convert") {
                            menuFor = null
                            access.offerPageUndo(PageChange.CONVERTED)
                            onApply { it.convertPage(id, if (isGrid) PageType.LIST else PageType.GRID) }
                        },
                    )
                    if (config.pages.size > 1) add(MenuAction(stringResource(R.string.sheet_remove_page), "pages-menu-remove") {
                        menuFor = null
                        access.offerPageUndo(PageChange.REMOVED)
                        onApply { it.removePage(id) }
                    })
                },
                onDismiss = { menuFor = null },
            )
        }
        if (adding) {
            fun add(type: PageType) { adding = false; onApply { it.addPage(type, after = null) } }
            ItemMenu(
                title = stringResource(R.string.sheet_add_page),
                actions = buildList {
                    add(MenuAction(stringResource(R.string.pages_list), "pages-add-list") { add(PageType.LIST) })
                    add(MenuAction(stringResource(R.string.pages_grid), "pages-add-grid") { add(PageType.GRID) })
                    if (!config.hasModulesPage) add(MenuAction(stringResource(R.string.pages_modules), "pages-add-modules") { add(PageType.MODULES) })
                },
                onDismiss = { adding = false },
            )
        }
    }
}

@Composable
private fun PageRow(
    config: RewindConfig,
    page: Page,
    index: Int,
    locked: Boolean,
    reorder: ReorderState,
    onApply: ((RewindConfig) -> RewindConfig) -> Unit,
    onMenu: () -> Unit,
) {
    val tokens = RewindTheme.current.tokens
    val context = LocalContext.current
    val glyph = remember(page.type) { glyphResource(context, page.type.glyph) }
    val name = pageName(config, page)
    val isHome = config.homePageId == page.id
    val homeWord = stringResource(R.string.pages_home)
    val count = config.pages.size
    var extentPx by remember { mutableFloatStateOf(0f) }
    val moveUp = stringResource(R.string.pages_move_up)
    val moveDown = stringResource(R.string.pages_move_down)
    fun move(to: Int) = onApply { it.movePage(page.id, to) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget + 8.dp).testTag("pages-row-${page.id}")
            .onSizeChanged { extentPx = it.height.toFloat() }
            .clickable(enabled = !locked, role = Role.Button, onClick = onMenu)
            // Hold and drag to move the page; hold without moving opens its menu, as a tap does.
            .then(
                if (locked) Modifier else Modifier.reorderable(
                    index, count, Orientation.Vertical, extentPx, reorder,
                    onMove = { from, to -> onApply { c -> c.pages.getOrNull(from)?.let { c.movePage(it.id, to) } ?: c } },
                    onLongPressNoMove = onMenu,
                ),
            )
            .semantics {
                if (!locked) customActions = buildList {
                    if (index > 0) add(CustomAccessibilityAction(moveUp) { move(index - 1); true })
                    if (index < count - 1) add(CustomAccessibilityAction(moveDown) { move(index + 1); true })
                }
            }
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Read as part of the row (one TalkBack stop with its Move actions): its name, then Home on the home page.
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                if (glyph != 0) Icon(painterResource(glyph), contentDescription = null, tint = tokens.accent, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(name, color = surfaceText, fontSize = 16.sp)
                if (isHome) Text(homeWord, Modifier.testTag("pages-home-${page.id}"), color = tokens.accent, fontSize = 13.sp)
            }
        }
        val dock = stringResource(R.string.pages_dock)
        Row(
            Modifier.heightIn(min = comfortTarget).testTag("pages-dock-${page.id}")
                .semantics { contentDescription = "$dock, $name" }
                .toggleable(value = page.showDock, enabled = !locked, role = Role.Switch) { on -> onApply { it.setShowDock(page.id, on) } }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(dock, color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
            Switch(checked = page.showDock, onCheckedChange = null, enabled = !locked)
        }
    }
}
