package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.DOCK_SIZE_RANGE
import net.cybercoretech.rewind.model.DRAWER_COLUMNS_RANGE
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.FAVOURITES_RANGE
import net.cybercoretech.rewind.model.GRID_COLUMNS_RANGE
import net.cybercoretech.rewind.model.GRID_ROWS_RANGE
import net.cybercoretech.rewind.model.GestureAction
import net.cybercoretech.rewind.model.IconScale
import net.cybercoretech.rewind.model.LabelScale
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.Side
import net.cybercoretech.rewind.model.drawerReachable
import net.cybercoretech.rewind.model.homeResetKeepsGrid
import net.cybercoretech.rewind.model.resetDrawerSection
import net.cybercoretech.rewind.model.resetGesturesSection
import net.cybercoretech.rewind.model.resetHomeSection
import net.cybercoretech.rewind.model.resetLookSection
import net.cybercoretech.rewind.model.withDockSize
import net.cybercoretech.rewind.model.withDrawerColumns
import net.cybercoretech.rewind.model.withGridSize
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.ui.RewindTheme

/* The four section screens Settings draws itself. Every change is an op handed to onApply; each ends with its Reset. */

private typealias Apply = ((RewindConfig) -> RewindConfig) -> Unit

/** The Layout quick picks, columns x rows, in two rows of three. */
private val GRID_PICKS = listOf(4 to 4, 4 to 5, 5 to 5, 5 to 6, 6 to 6, 6 to 7)

private val SWIPE_UP = listOf(GestureAction.DRAWER, GestureAction.SEARCH, GestureAction.NOTIFICATIONS, GestureAction.NOTHING)
private val SWIPE_DOWN = listOf(GestureAction.SEARCH, GestureAction.NOTIFICATIONS, GestureAction.DRAWER, GestureAction.NOTHING)

/** Home screen: grid and dock, icon and label size, labels; then favourites, infinite scroll and layout lock. */
@Composable
internal fun HomeScreenSection(config: RewindConfig, onApply: Apply, highlight: String?, icons: IconLoader) {
    val cols = config.gridColumns
    val rows = config.gridRows
    HomeSettingsPreview(config, icons)
    Kicker(R.string.settings_kicker_grid_dock)
    SettingBlock("grid", highlight) {
        val size = "$cols × $rows"
        Row(Modifier.fillMaxWidth().heightIn(min = comfortTarget).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_desktop_grid), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
            Text(
                if (cols to rows in GRID_PICKS) size else stringResource(R.string.settings_grid_custom, size),
                Modifier.testTag("settings-grid-value"), color = surfaceText.copy(alpha = 0.75f), fontSize = 16.sp,
            )
        }
        for (line in GRID_PICKS.chunked(3)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((c, r) in line) {
                    val selected = c == cols && r == rows
                    Text(
                        "$c × $r",
                        Modifier.weight(1f).heightIn(min = comfortTarget).testTag("settings-grid-${c}x$r")
                            .border(if (selected) 2.dp else 1.dp, surfaceText.copy(alpha = if (selected) 1f else 0.4f), RoundedCornerShape(8.dp))
                            .selectable(selected = selected, role = Role.RadioButton) { onApply { it.withGridSize(c, r) } }
                            .padding(vertical = 12.dp),
                        color = surfaceText, fontSize = 16.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        }
        StepperRow(
            R.string.settings_columns, "settings-grid-cols", cols, GRID_COLUMNS_RANGE,
            R.string.settings_fewer_columns, R.string.settings_more_columns,
        ) { n -> onApply { it.withGridSize(n, it.gridRows) } }
        StepperRow(
            R.string.settings_rows, "settings-grid-rows", rows, GRID_ROWS_RANGE,
            R.string.settings_fewer_rows, R.string.settings_more_rows,
        ) { n -> onApply { it.withGridSize(it.gridColumns, n) } }
        Text(
            stringResource(R.string.settings_grid_hint),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp,
        )
    }
    SettingBlock("dock", highlight) {
        StepperRow(
            R.string.settings_dock_apps, "settings-dock", config.dockSize, DOCK_SIZE_RANGE,
            R.string.settings_fewer_dock, R.string.settings_more_dock,
        ) { n -> onApply { it.withDockSize(n) } }
    }
    SettingBlock("icon-size", highlight) {
        Section(R.string.advanced_icon_size)
        ChipRow {
            IconScale.entries.forEach { s -> SourceChip(s.name, "adv-icon-${s.name}", config.iconScale == s) { onApply { it.copy(iconScale = s) } } }
        }
    }
    SettingBlock("label-size", highlight) {
        Section(R.string.advanced_label_size)
        ChipRow {
            LabelScale.entries.forEach { s -> SourceChip(s.name, "adv-label-${s.name}", config.labelScale == s) { onApply { it.copy(labelScale = s) } } }
        }
    }
    SettingBlock("grid-labels", highlight) {
        SwitchRow(R.string.settings_grid_labels, "settings-labels", config.showGridLabels) { on -> onApply { it.copy(showGridLabels = on) } }
    }

    Kicker(R.string.settings_kicker_pages)
    SettingBlock("favourites-limit", highlight) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_favourites_limit), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
            Stepper("settings-limit-minus", "−", stringResource(R.string.settings_limit_less), config.favouritesLimit > FAVOURITES_RANGE.first) {
                onApply { it.copy(favouritesLimit = (it.favouritesLimit - 1).coerceIn(FAVOURITES_RANGE)) }
            }
            Text(
                config.favouritesLimit.toString(),
                Modifier.widthIn(min = 40.dp).testTag("settings-limit-value"),
                color = surfaceText, fontSize = 20.sp, textAlign = TextAlign.Center,
            )
            Stepper("settings-limit-plus", "+", stringResource(R.string.settings_limit_more), config.favouritesLimit < FAVOURITES_RANGE.last) {
                onApply { it.copy(favouritesLimit = (it.favouritesLimit + 1).coerceIn(FAVOURITES_RANGE)) }
            }
        }
    }
    SettingBlock("favourites-icons", highlight) {
        SwitchRow(R.string.settings_list_icons, "settings-list-icons", config.listIcons) { on -> onApply { it.copy(listIcons = on) } }
    }
    SettingBlock("infinite-scroll", highlight) {
        HintSwitch(R.string.advanced_infinite, R.string.advanced_infinite_hint, "adv-infinite", config.infiniteScroll) { on -> onApply { it.copy(infiniteScroll = on) } }
    }
    SettingBlock("layout-lock", highlight) {
        HintSwitch(R.string.advanced_lock, R.string.advanced_lock_hint, "adv-lock", config.layoutLocked) { on -> onApply { it.copy(layoutLocked = on) } }
    }

    val keepsGrid = config.homeResetKeepsGrid()
    ResetSectionButton(
        section = stringResource(R.string.settings_section_home),
        changes = listOfNotNull(
            if (keepsGrid) null else stringResource(R.string.settings_desktop_grid),
            stringResource(R.string.settings_dock_apps),
            stringResource(R.string.advanced_icon_size),
            stringResource(R.string.advanced_label_size),
            stringResource(R.string.settings_grid_labels),
            stringResource(R.string.settings_favourites_limit),
            stringResource(R.string.settings_list_icons),
            stringResource(R.string.advanced_infinite),
            stringResource(R.string.advanced_lock),
        ),
        note = if (keepsGrid) stringResource(R.string.settings_reset_grid_kept, cols, rows) else null,
    ) { onApply { it.resetHomeSection() } }
}

/** App drawer: style, columns, scroller side and hidden apps. */
@Composable
internal fun DrawerSection(config: RewindConfig, onApply: Apply, highlight: String?, onHiddenApps: () -> Unit) {
    SettingBlock("drawer-style", highlight) {
        Section(R.string.settings_drawer_style)
        Column(Modifier.selectableGroup()) {
            Choice(R.string.settings_style_list, "settings-drawer-list", config.drawerStyle == DrawerStyle.LIST) { onApply { it.copy(drawerStyle = DrawerStyle.LIST) } }
            Choice(R.string.settings_style_grid, "settings-drawer-grid", config.drawerStyle == DrawerStyle.GRID) { onApply { it.copy(drawerStyle = DrawerStyle.GRID) } }
            Choice(R.string.settings_style_modules, "settings-drawer-modules", config.drawerStyle == DrawerStyle.MODULES) { onApply { it.copy(drawerStyle = DrawerStyle.MODULES) } }
        }
    }
    SettingBlock("drawer-columns", highlight) {
        StepperRow(
            R.string.settings_drawer_columns, "settings-drawer-cols", config.drawerColumns, DRAWER_COLUMNS_RANGE,
            R.string.settings_fewer_drawer, R.string.settings_more_drawer,
        ) { n -> onApply { it.withDrawerColumns(n) } }
    }
    SettingBlock("scroller-side", highlight) {
        Section(R.string.settings_scroller_side)
        Column(Modifier.selectableGroup()) {
            Choice(R.string.settings_side_left, "settings-side-left", config.scrollerSide == Side.LEFT) { onApply { it.copy(scrollerSide = Side.LEFT) } }
            Choice(R.string.settings_side_right, "settings-side-right", config.scrollerSide == Side.RIGHT) { onApply { it.copy(scrollerSide = Side.RIGHT) } }
        }
    }
    SettingBlock("hidden-apps", highlight) {
        ValueRow(stringResource(R.string.advanced_hidden, config.hiddenApps.size), "adv-hidden", "", onHiddenApps)
    }
    ResetSectionButton(
        section = stringResource(R.string.settings_section_drawer),
        changes = listOf(
            stringResource(R.string.settings_drawer_style),
            stringResource(R.string.settings_drawer_columns),
            stringResource(R.string.settings_scroller_side),
            stringResource(R.string.hidden_show_row),
        ),
    ) { onApply { it.resetDrawerSection() } }
}

/** Look & feel: theme, icons, wallpaper, reduce motion and plain font. */
@Composable
internal fun LookSection(config: RewindConfig, onApply: Apply, highlight: String?, access: SettingsAccess) {
    SettingBlock("theme", highlight) {
        ValueRow(stringResource(R.string.settings_theme), "settings-theme", RewindTheme.current.pack.name, access.openTheme)
    }
    SettingBlock("icons", highlight) {
        ValueRow(stringResource(R.string.settings_icons), "settings-icons", iconsLabel(config.iconChoice, access.installedIconPacks), access.openIcons)
    }
    SettingBlock("wallpaper", highlight) {
        ValueRow(stringResource(R.string.sheet_wallpaper), "settings-wallpaper", "", access.openWallpaper)
    }
    SettingBlock("reduce-motion", highlight) {
        SwitchRow(R.string.settings_reduce_motion, "settings-reduce-motion", config.reducedMotion) { on -> onApply { it.copy(reducedMotion = on) } }
    }
    SettingBlock("plain-font", highlight) {
        SwitchRow(R.string.settings_plain_font, "settings-plain-font", config.plainFont) { on -> onApply { it.copy(plainFont = on) } }
    }
    ResetSectionButton(
        section = stringResource(R.string.settings_section_look),
        changes = listOf(
            stringResource(R.string.settings_theme),
            stringResource(R.string.settings_icons),
            stringResource(R.string.settings_reduce_motion),
            stringResource(R.string.settings_plain_font),
        ),
    ) { onApply { it.resetLookSection() } }
}

/** Gestures: what a swipe up and a swipe down do. */
@Composable
internal fun GesturesSection(config: RewindConfig, onApply: Apply, highlight: String?) {
    val tokens = RewindTheme.current.tokens
    SettingBlock("swipe-up", highlight) {
        Section(R.string.advanced_swipe_up)
        Column(Modifier.selectableGroup()) {
            SWIPE_UP.forEach { a -> Choice(gestureLabel(a), "adv-swipe-up-${a.name}", config.swipeUp == a) { onApply { it.copy(swipeUp = a) } } }
        }
    }
    SettingBlock("swipe-down", highlight) {
        Section(R.string.advanced_swipe_down)
        Column(Modifier.selectableGroup()) {
            SWIPE_DOWN.forEach { a -> Choice(gestureLabel(a), "adv-swipe-down-${a.name}", config.swipeDown == a) { onApply { it.copy(swipeDown = a) } } }
        }
    }
    if (!config.drawerReachable) {
        Text(stringResource(R.string.advanced_no_drawer_hint), Modifier.padding(16.dp), color = tokens.accent, fontSize = 14.sp)
    }
    ResetSectionButton(
        section = stringResource(R.string.advanced_gestures),
        changes = listOf(stringResource(R.string.advanced_swipe_up), stringResource(R.string.advanced_swipe_down)),
    ) { onApply { it.resetGesturesSection() } }
}
