package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import net.cybercoretech.rewind.model.isHexColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.BADGE_COLORS
import net.cybercoretech.rewind.model.FOLDER_COLOR_THEME
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.FolderOptions
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.grid.FolderOptionsPreview
import net.cybercoretech.rewind.theme.ui.RewindTheme

private val OPTION_SHAPES = listOf(
    FolderShape.ROUNDED to R.string.folders_shape_rounded, FolderShape.CIRCLE to R.string.folders_shape_circle,
    FolderShape.SQUIRCLE to R.string.folders_shape_squircle, FolderShape.SQUARE to R.string.folders_shape_square,
    FolderShape.PENTAGON to R.string.folders_shape_pentagon, FolderShape.HEXAGON to R.string.folders_shape_hexagon,
    FolderShape.OCTAGON to R.string.folders_shape_octagon, FolderShape.DIAMOND to R.string.folders_shape_diamond,
    FolderShape.STAR to R.string.folders_shape_star, FolderShape.SHIELD to R.string.folders_shape_shield,
    FolderShape.CLOUD to R.string.folders_shape_cloud, FolderShape.MATCH_ICONS to R.string.folders_shape_match_icons,
)

/**
 * Long-press a folder → Folder options: one folder's own shape and colour (or the same as all folders), cover mode,
 * A–Z and a hidden label, with a live preview of that folder on top. Stateless: each change goes to [onChange] at once;
 * [onClose] (or Back) leaves.
 */
@Composable
fun FolderOptionsSheet(
    folder: FolderItem,
    apps: List<AppEntry>,
    icons: IconLoader,
    onChange: (FolderOptions) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val o = folder.options
    val text = RewindTheme.current.tokens.surfaceText
    var choosing by rememberSaveable { mutableStateOf(false) }
    Box(modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().testTag("folder-options").background(RewindTheme.current.tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.folder_options_title),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("folder-options-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.Center) {
            FolderOptionsPreview(folder, apps, icons)
        }

        Section(R.string.folders_shape)
        Column(Modifier.selectableGroup()) {
            Choice(R.string.folder_options_same, "fo-shape-global", o.shape == null) { onChange(o.copy(shape = null)) }
            OPTION_SHAPES.forEach { (v, label) -> Choice(label, "fo-shape-${v.name.lowercase()}", o.shape == v) { onChange(o.copy(shape = v)) } }
        }
        Section(R.string.folders_color)
        Column(Modifier.selectableGroup()) {
            Choice(R.string.folder_options_same, "fo-color-global", o.color == null) { onChange(o.copy(color = null)) }
            Choice(R.string.folders_color_theme, "fo-color-theme", o.color == FOLDER_COLOR_THEME) { onChange(o.copy(color = FOLDER_COLOR_THEME)) }
            BADGE_COLORS.forEachIndexed { i, hex ->
                Swatch(COLOR_NAMES[i], hex, o.color.equals(hex, ignoreCase = true), tag = "fo-swatch-$i") { onChange(o.copy(color = hex)) }
            }
            val other = o.color != null && o.color != FOLDER_COLOR_THEME && BADGE_COLORS.none { it.equals(o.color, ignoreCase = true) }
            MoreSwatch(o.color.takeIf { other }, other, "fo-swatch-more") { choosing = true }
        }
        Section(R.string.folder_options_behaviour)
        Toggle(R.string.folder_options_cover, R.string.folder_options_cover_hint, "fo-cover", o.cover) { onChange(o.copy(cover = it)) }
        Toggle(R.string.folder_options_sort, R.string.folder_options_sort_hint, "fo-sort", o.sortAz) { onChange(o.copy(sortAz = it)) }
        Toggle(R.string.folder_options_hide_label, null, "fo-hide-label", o.hideLabel) { onChange(o.copy(hideLabel = it)) }
    }
    if (choosing) {
        ColourChooserSheet(
            initial = o.color?.takeIf { isHexColor(it) } ?: BADGE_COLORS[1],
            preview = { hex -> FolderOptionsPreview(folder.copy(options = o.copy(color = hex)), apps, icons) },
            onUse = { hex -> onChange(o.copy(color = hex)); choosing = false },
            onClose = { choosing = false },
        )
    }
    }
}

/** A switch row: the whole row toggles; the switch only shows the state. */
@Composable
private fun Toggle(label: Int, hint: Int?, tag: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    val text = RewindTheme.current.tokens.surfaceText
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)
            .toggleable(value = on, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(label), color = text, fontSize = 16.sp)
            if (hint != null) Text(stringResource(hint), color = text.copy(alpha = 0.75f), fontSize = 14.sp)
        }
        Switch(checked = on, onCheckedChange = null)
    }
}
