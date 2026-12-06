package net.cybercoretech.rewind.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import net.cybercoretech.rewind.theme.ui.RewindTheme
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.DOCK_SIZE_RANGE
import net.cybercoretech.rewind.model.DRAWER_COLUMNS_RANGE
import net.cybercoretech.rewind.model.FAVOURITES_RANGE
import net.cybercoretech.rewind.model.GRID_COLUMNS_RANGE
import net.cybercoretech.rewind.model.GRID_ROWS_RANGE
import net.cybercoretech.rewind.model.withDockSize
import net.cybercoretech.rewind.model.withDrawerColumns
import net.cybercoretech.rewind.model.withGridSize
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.Side
import net.cybercoretech.rewind.onboarding.rememberOnResume

/**
 * The settings: drawer style, scroller side, grid labels and the favourites limit. Stateless: every change is an
 * op handed to [onApply] (the home screen runs it through the view model, so it is saved). Back or Close call [onClose].
 * When [isListenerEnabled] and [onOpenListenerSettings] are given, a row shows whether notification previews are on
 * and opens the system page where that is changed.
 */
@Composable
fun SettingsScreen(
    config: RewindConfig,
    onApply: ((RewindConfig) -> RewindConfig) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isListenerEnabled: (() -> Boolean)? = null,
    onOpenListenerSettings: (() -> Unit)? = null,
    /** The installed icon packs, to name the chosen one; null until they have been read (the Icons row shows no value then). */
    installedIconPacks: List<IconPack>? = null,
    onOpenTheme: () -> Unit = {},
    onOpenIcons: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenAdvanced: () -> Unit = {},
) {
    BackHandler(onBack = onClose)
    Column(
        modifier.fillMaxSize().testTag("settings-screen").background(RewindTheme.current.tokens.surface)
            // Settle touches here so nothing underneath reacts.
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_title),
                Modifier.weight(1f).semantics { heading() },
                color = surfaceText, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.settings_close),
                Modifier.testTag("settings-close").heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = surfaceText, fontSize = 16.sp,
            )
        }
        Section(R.string.settings_drawer_style)
        Choice(R.string.settings_style_list, "settings-drawer-list", config.drawerStyle == DrawerStyle.LIST) { onApply { it.copy(drawerStyle = DrawerStyle.LIST) } }
        Choice(R.string.settings_style_grid, "settings-drawer-grid", config.drawerStyle == DrawerStyle.GRID) { onApply { it.copy(drawerStyle = DrawerStyle.GRID) } }
        Choice(R.string.settings_style_modules, "settings-drawer-modules", config.drawerStyle == DrawerStyle.MODULES) { onApply { it.copy(drawerStyle = DrawerStyle.MODULES) } }
        Section(R.string.settings_scroller_side)
        Choice(R.string.settings_side_left, "settings-side-left", config.scrollerSide == Side.LEFT) { onApply { it.copy(scrollerSide = Side.LEFT) } }
        Choice(R.string.settings_side_right, "settings-side-right", config.scrollerSide == Side.RIGHT) { onApply { it.copy(scrollerSide = Side.RIGHT) } }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("settings-labels")
                .toggleable(value = config.showGridLabels, role = Role.Switch) { on -> onApply { it.copy(showGridLabels = on) } }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.settings_grid_labels), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
            // The row is the control; the switch only shows its state.
            Switch(checked = config.showGridLabels, onCheckedChange = null)
        }
        ValueRow(R.string.settings_theme, "settings-theme", RewindTheme.current.pack.name, onOpenTheme)
        ValueRow(R.string.settings_icons, "settings-icons", iconsLabel(config.iconChoice, installedIconPacks), onOpenIcons)
        ValueRow(R.string.settings_badges, "settings-badges", badgesSummary(config.badges), onOpenBadges)
        ValueRow(R.string.settings_folders, "settings-folders", foldersSummary(config.folders), onOpenFolders)
        ValueRow(R.string.settings_advanced, "settings-advanced", "", onOpenAdvanced)
        ValueRow(R.string.settings_backup, "settings-backup", "", onOpenBackup)
        SwitchRow(R.string.settings_reduce_motion, "settings-reduce-motion", config.reducedMotion) { on -> onApply { it.copy(reducedMotion = on) } }
        SwitchRow(R.string.settings_plain_font, "settings-plain-font", config.plainFont) { on -> onApply { it.copy(plainFont = on) } }
        if (isListenerEnabled != null && onOpenListenerSettings != null) {
            val on by rememberOnResume(isListenerEnabled)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("settings-previews")
                    .clickable(role = Role.Button, onClick = onOpenListenerSettings)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.settings_previews), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
                Text(
                    stringResource(if (on) R.string.settings_previews_on else R.string.settings_previews_off),
                    Modifier.testTag("settings-previews-state"), color = surfaceText.copy(alpha = 0.75f), fontSize = 16.sp,
                )
            }
        }
        Section(R.string.settings_favourites_limit)
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Stepper("settings-limit-minus", "−", stringResource(R.string.settings_limit_less), config.favouritesLimit > FAVOURITES_RANGE.first) {
                onApply { it.copy(favouritesLimit = (it.favouritesLimit - 1).coerceIn(FAVOURITES_RANGE)) }
            }
            Text(
                config.favouritesLimit.toString(),
                Modifier.widthIn(min = 56.dp).testTag("settings-limit-value"),
                color = surfaceText, fontSize = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Stepper("settings-limit-plus", "+", stringResource(R.string.settings_limit_more), config.favouritesLimit < FAVOURITES_RANGE.last) {
                onApply { it.copy(favouritesLimit = (it.favouritesLimit + 1).coerceIn(FAVOURITES_RANGE)) }
            }
        }
        LayoutSection(config, onApply)
    }
}

/** The Layout quick picks, columns x rows, in two rows of three. */
private val GRID_PICKS = listOf(4 to 4, 4 to 5, 5 to 5, 5 to 6, 6 to 6, 6 to 7)

/** Settings → Layout: the desktop grid (every Grid page), the Grid drawer's columns and the dock's app count. */
@Composable
private fun LayoutSection(config: RewindConfig, onApply: ((RewindConfig) -> RewindConfig) -> Unit) {
    val cols = config.gridColumns
    val rows = config.gridRows
    Section(R.string.settings_layout)
    SwitchRow(R.string.settings_list_icons, "settings-list-icons", config.listIcons) { on -> onApply { it.copy(listIcons = on) } }
    val size = "$cols × $rows"
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings-grid-${c}x$r")
                        .border(if (selected) 2.dp else 1.dp, surfaceText.copy(alpha = if (selected) 1f else 0.4f), RoundedCornerShape(8.dp))
                        .selectable(selected = selected, role = Role.RadioButton) { onApply { it.withGridSize(c, r) } }
                        .padding(vertical = 12.dp),
                    color = surfaceText, fontSize = 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
    StepperRow(
        R.string.settings_drawer_columns, "settings-drawer-cols", config.drawerColumns, DRAWER_COLUMNS_RANGE,
        R.string.settings_fewer_drawer, R.string.settings_more_drawer,
    ) { n -> onApply { it.withDrawerColumns(n) } }
    StepperRow(
        R.string.settings_dock_apps, "settings-dock", config.dockSize, DOCK_SIZE_RANGE,
        R.string.settings_fewer_dock, R.string.settings_more_dock,
    ) { n -> onApply { it.withDockSize(n) } }
}

/** A labelled − value + row; each step applies [onSet] with the new value, and each end disables its button. */
@Composable
private fun StepperRow(label: Int, tag: String, value: Int, range: IntRange, less: Int, more: Int, onSet: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
        Stepper("$tag-minus", "−", stringResource(less), value > range.first) { onSet(value - 1) }
        Text(
            value.toString(),
            Modifier.widthIn(min = 40.dp).testTag("$tag-value"),
            color = surfaceText, fontSize = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Stepper("$tag-plus", "+", stringResource(more), value < range.last) { onSet(value + 1) }
    }
}

/** The Icons row's value: the chosen pack's label, or Rewind when that pack is not installed. */
@Composable
private fun iconsLabel(encoded: String, installed: List<IconPack>?): String = if (installed == null) "" else when (val choice = IconChoice.parse(encoded)) {
    IconChoice.System -> stringResource(R.string.icons_system)
    is IconChoice.External -> installed.firstOrNull { it.packageName == choice.packageName }?.label ?: stringResource(R.string.icons_rewind)
    IconChoice.Retro80 -> stringResource(R.string.icons_retro80)
    IconChoice.Retro90 -> stringResource(R.string.icons_retro90)
    IconChoice.Rewind, null -> stringResource(R.string.icons_rewind)
}

@Composable
private fun ValueRow(label: Int, tag: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
        Text(value, Modifier.testTag("$tag-value"), color = surfaceText.copy(alpha = 0.75f), fontSize = 16.sp)
    }
}

@Composable
internal fun SwitchRow(label: Int, tag: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
        // The row is the control; the switch only shows its state.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Text on the settings surface: the pack's sheet text colour. */
private val surfaceText: Color @Composable get() = RewindTheme.current.tokens.surfaceText

@Composable
internal fun Section(title: Int) {
    Text(
        stringResource(title),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp).semantics { heading() },
        color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp,
    )
}

@Composable
internal fun Choice(label: Int, tag: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        androidx.compose.material3.RadioButton(selected = selected, onClick = null)
        Text(stringResource(label), color = surfaceText, fontSize = 16.sp)
    }
}

@Composable
private fun Stepper(tag: String, glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        glyph,
        Modifier.testTag(tag).heightIn(min = 48.dp).widthIn(min = 48.dp).alpha(if (enabled) 1f else 0.4f)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        color = surfaceText, fontSize = 24.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}
