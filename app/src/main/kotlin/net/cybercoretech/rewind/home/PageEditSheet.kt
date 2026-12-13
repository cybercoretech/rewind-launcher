package net.cybercoretech.rewind.home

import net.cybercoretech.rewind.model.drawerReachable
import net.cybercoretech.rewind.model.hasModulesPage
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.PageType
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.addPage
import net.cybercoretech.rewind.model.convertPage
import net.cybercoretech.rewind.model.movePage
import net.cybercoretech.rewind.model.removePage
import net.cybercoretech.rewind.model.setHome
import net.cybercoretech.rewind.model.setShowDock

/** A change the home screen offers to undo. */
enum class PageChange { REMOVED, CONVERTED }

/**
 * What a long press on empty space on a page opens: the page's own actions. Stateless: it reads [config] and
 * reports each change as an op through [onApply] (the home screen runs it through the view model), then [onDismiss].
 * [onAddApp] opens that page's app picker (grid pages only), [onWallpaper] the system wallpaper chooser,
 * [onSettings] the settings screen. Back or the scrim dismiss it.
 */
@Composable
fun PageEditSheet(
    config: RewindConfig,
    pageId: String,
    onApply: ((RewindConfig) -> RewindConfig) -> Unit,
    onAddApp: () -> Unit,
    onWallpaper: () -> Unit,
    onSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** Called just before [onApply] for the changes that can be undone (remove page, change type). */
    onUndoable: (PageChange) -> Unit = {},
    /** Opens the theme picker. */
    onTheme: () -> Unit = {},
    /** Starts "Add folder" on that page (grid pages only). */
    onAddFolder: () -> Unit = {},
    /** Opens Advanced options. */
    onAdvanced: () -> Unit = {},
    /** Opens the drawer; offered only while neither swipe does. */
    onOpenDrawer: () -> Unit = {},
    /** Called after Unlock layout turns the lock off (the caller says so). */
    onUnlocked: () -> Unit = {},
    /** Opens the widget picker for that page (every page type). */
    onAddWidget: () -> Unit = {},
    /** Opens About (version, links, licences). */
    onAbout: () -> Unit = {},
) {
    BackHandler(onBack = onDismiss)
    val page = config.pages.firstOrNull { it.id == pageId } ?: return
    val isGrid = page.content is GridContent
    val isModules = page.content is ModulesContent
    val closeLabel = stringResource(R.string.sheet_close)
    fun apply(op: (RewindConfig) -> RewindConfig) { onApply(op); onDismiss() }
    val title = stringResource(R.string.sheet_title)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier.fillMaxSize().testTag("page-edit-scrim").background(RewindTheme.current.tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        PackPanel(Modifier.testTag("page-edit-sheet").navigationBarsPadding().padding(12.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(vertical = 12.dp).verticalScroll(rememberScrollState())) {
                PanelTitle(title)
                // A locked layout offers only what doesn't change the home screen, Unlock layout first.
                if (config.layoutLocked) SheetRow(stringResource(R.string.sheet_unlock), "sheet-unlock") {
                    apply { it.copy(layoutLocked = false) }
                    onUnlocked()
                }
                if (!config.layoutLocked) {
                if (isGrid) SheetRow(stringResource(R.string.sheet_add_app), "sheet-add-app") { onAddApp(); onDismiss() }
                if (isGrid) SheetRow(stringResource(R.string.sheet_add_folder), "sheet-add-folder") { onAddFolder(); onDismiss() }
                SheetRow(stringResource(R.string.sheet_add_widget), "sheet-add-widget") { onAddWidget(); onDismiss() }
                // The Modules page has no other form to change into.
                if (!isModules) SheetRow(
                    stringResource(if (isGrid) R.string.sheet_to_list else R.string.sheet_to_grid), "sheet-convert",
                ) { onUndoable(PageChange.CONVERTED); apply { it.convertPage(pageId, if (isGrid) PageType.LIST else PageType.GRID) } }
                SheetRow(stringResource(R.string.sheet_add_page), "sheet-add-page") {
                    apply { it.addPage(if (isGrid || isModules) PageType.GRID else PageType.LIST, after = pageId) }
                }
                if (!config.hasModulesPage) SheetRow(stringResource(R.string.sheet_add_modules), "sheet-add-modules") {
                    apply { it.addPage(PageType.MODULES, after = pageId) }
                }
                SheetRow(stringResource(R.string.sheet_remove_page), "sheet-remove", enabled = config.pages.size > 1) {
                    onUndoable(PageChange.REMOVED)
                    apply { it.removePage(pageId) }
                }
                SheetRow(stringResource(R.string.sheet_make_home), "sheet-home", enabled = config.homePageId != pageId) {
                    apply { it.setHome(pageId) }
                }
                val index = config.pages.indexOfFirst { it.id == pageId }
                SheetRow(stringResource(R.string.sheet_move_left), "sheet-move-left", enabled = index > 0) {
                    apply { it.movePage(pageId, index - 1) }
                }
                SheetRow(stringResource(R.string.sheet_move_right), "sheet-move-right", enabled = index < config.pages.lastIndex) {
                    apply { it.movePage(pageId, index + 1) }
                }
                SheetRow(
                    stringResource(if (page.showDock) R.string.sheet_hide_dock else R.string.sheet_show_dock), "sheet-dock",
                ) { apply { it.setShowDock(pageId, !page.showDock) } }
                }
                SheetRow(stringResource(R.string.sheet_wallpaper), "sheet-wallpaper") { onWallpaper(); onDismiss() }
                SheetRow(stringResource(R.string.sheet_theme), "sheet-theme") { onTheme(); onDismiss() }
                SheetRow(stringResource(R.string.sheet_advanced), "sheet-advanced") { onAdvanced(); onDismiss() }
                SheetRow(stringResource(R.string.sheet_settings), "sheet-settings") { onSettings(); onDismiss() }
                SheetRow(stringResource(R.string.sheet_about), "sheet-about") { onAbout(); onDismiss() }
                if (!config.drawerReachable) SheetRow(stringResource(R.string.sheet_drawer), "sheet-drawer") { onOpenDrawer(); onDismiss() }
            }
        }
    }
}

@Composable
private fun SheetRow(label: String, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        label,
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag).alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        color = RewindTheme.current.tokens.surfaceText, fontSize = 16.sp,
    )
}
