package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import android.os.Build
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
import androidx.compose.runtime.CompositionLocalProvider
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
import net.cybercoretech.rewind.model.FOLDER_OPACITIES
import net.cybercoretech.rewind.model.FolderColor
import net.cybercoretech.rewind.model.FolderEffect
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderOpen
import net.cybercoretech.rewind.model.FolderOutline
import net.cybercoretech.rewind.model.FolderPreview
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.grid.FolderLookPreview
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.folders.LocalFolderLook

private val SHAPES = listOf(
    FolderShape.ROUNDED to R.string.folders_shape_rounded, FolderShape.CIRCLE to R.string.folders_shape_circle,
    FolderShape.SQUIRCLE to R.string.folders_shape_squircle, FolderShape.SQUARE to R.string.folders_shape_square,
    FolderShape.PENTAGON to R.string.folders_shape_pentagon, FolderShape.HEXAGON to R.string.folders_shape_hexagon,
    FolderShape.OCTAGON to R.string.folders_shape_octagon, FolderShape.DIAMOND to R.string.folders_shape_diamond,
    FolderShape.STAR to R.string.folders_shape_star, FolderShape.SHIELD to R.string.folders_shape_shield,
    FolderShape.CLOUD to R.string.folders_shape_cloud, FolderShape.MATCH_ICONS to R.string.folders_shape_match_icons,
)
private val OPACITY_LABELS = mapOf(
    12 to R.string.folders_opacity_12, 0 to R.string.folders_opacity_0, 30 to R.string.folders_opacity_30,
    60 to R.string.folders_opacity_60, 100 to R.string.folders_opacity_100,
)

/**
 * Settings → Folders: how every folder looks, with a live preview folder on top. Stateless: each change is a transform
 * handed to [onApply]; [onClose] (or Back) leaves. The swatches show only for a custom colour; the blur switch is
 * disabled (with a note) when [blurSupported] is false, i.e. below Android 12.
 */
@Composable
fun FolderSettingsScreen(
    look: FolderLook,
    onApply: ((FolderLook) -> FolderLook) -> Unit,
    onClose: () -> Unit,
    apps: List<AppEntry>,
    icons: IconLoader,
    modifier: Modifier = Modifier,
    blurSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    /** The setting search opened this screen at (`folder-shape` …), or null. */
    highlight: String? = null,
) {
    BackHandler(onBack = onClose)
    val text = RewindTheme.current.tokens.surfaceText
    var choosing by rememberSaveable { mutableStateOf(false) }
    Box(modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().testTag("folder-settings").background(RewindTheme.current.tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_folders),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("folders-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        CompositionLocalProvider(LocalFolderLook provides look) {
            Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.Center) {
                FolderLookPreview(apps.take(9), icons)
            }
        }

        Group(R.string.folders_shape, "folder-shape", highlight) {
            SHAPES.forEach { (v, label) -> Choice(label, "folders-shape-${v.name.lowercase()}", look.shape == v) { onApply { it.copy(shape = v) } } }
        }
        Group(R.string.folders_color, "folder-colour", highlight) {
            Choice(R.string.folders_color_theme, "folders-color-theme", look.color == FolderColor.THEME) { onApply { it.copy(color = FolderColor.THEME) } }
            Choice(R.string.folders_color_custom, "folders-color-custom", look.color == FolderColor.CUSTOM) { onApply { it.copy(color = FolderColor.CUSTOM) } }
            if (look.color == FolderColor.CUSTOM) {
                BADGE_COLORS.forEachIndexed { i, hex ->
                    Swatch(COLOR_NAMES[i], hex, look.customColor.equals(hex, ignoreCase = true), tag = "folders-swatch-$i") { onApply { it.copy(customColor = hex) } }
                }
                val other = BADGE_COLORS.none { it.equals(look.customColor, ignoreCase = true) }
                MoreSwatch(look.customColor.takeIf { other }, other, "folders-swatch-more") { choosing = true }
            }
        }
        Group(R.string.folders_opacity, "folder-opacity", highlight) {
            FOLDER_OPACITIES.forEach { v -> Choice(OPACITY_LABELS.getValue(v), "folders-opacity-$v", look.opacity == v) { onApply { it.copy(opacity = v) } } }
        }
        Group(R.string.folders_outline, "folder-outline", highlight) {
            listOf(FolderOutline.NONE to R.string.folders_none, FolderOutline.THIN to R.string.folders_outline_thin, FolderOutline.THICK to R.string.folders_outline_thick)
                .forEach { (v, label) -> Choice(label, "folders-outline-${v.name.lowercase()}", look.outline == v) { onApply { it.copy(outline = v) } } }
        }
        Group(R.string.folders_effect, "folder-effect", highlight) {
            listOf(
                FolderEffect.NONE to R.string.folders_none, FolderEffect.GLOW to R.string.folders_effect_glow,
                FolderEffect.SCANLINES to R.string.folders_effect_scanlines, FolderEffect.SHADOW to R.string.folders_effect_shadow,
                FolderEffect.BEVEL to R.string.folders_effect_bevel,
            ).forEach { (v, label) -> Choice(label, "folders-effect-${v.name.lowercase()}", look.effect == v) { onApply { it.copy(effect = v) } } }
        }
        Group(R.string.folders_preview, "folder-preview", highlight) {
            listOf(
                FolderPreview.GRID_2 to (R.string.folders_preview_grid2 to "grid2"), FolderPreview.GRID_3 to (R.string.folders_preview_grid3 to "grid3"),
                FolderPreview.STACK to (R.string.folders_preview_stack to "stack"), FolderPreview.FIRST to (R.string.folders_preview_first to "first"),
                FolderPreview.FAN to (R.string.folders_preview_fan to "fan"), FolderPreview.LINE to (R.string.folders_preview_line to "line"),
                FolderPreview.RING to (R.string.folders_preview_ring to "ring"), FolderPreview.CASCADE to (R.string.folders_preview_cascade to "cascade"),
            ).forEach { (v, p) -> Choice(p.first, "folders-preview-${p.second}", look.preview == v) { onApply { it.copy(preview = v) } } }
        }
        Group(R.string.folders_open, "folder-open", highlight) {
            Choice(R.string.folders_open_popup, "folders-open-popup", look.open == FolderOpen.POPUP) { onApply { it.copy(open = FolderOpen.POPUP) } }
            Choice(R.string.folders_open_full, "folders-open-full", look.open == FolderOpen.FULL_SCREEN) { onApply { it.copy(open = FolderOpen.FULL_SCREEN) } }
        }
        SettingBlock("folder-blur", highlight) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 16.dp).testTag("folders-blur")
                    .toggleable(value = look.blur && blurSupported, enabled = blurSupported, role = Role.Switch) { on -> onApply { it.copy(blur = on) } }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.folders_blur), color = text.copy(alpha = if (blurSupported) 1f else 0.5f), fontSize = 16.sp)
                    if (!blurSupported) Text(stringResource(R.string.settings_folders_blur_needs_12), color = text.copy(alpha = 0.75f), fontSize = 14.sp)
                }
                // The row is the control; the switch only shows its state.
                Switch(checked = look.blur && blurSupported, onCheckedChange = null, enabled = blurSupported)
            }
        }
        ResetSectionButton(
            section = stringResource(R.string.settings_folders),
            changes = listOf(
                stringResource(R.string.folders_shape), stringResource(R.string.folders_color), stringResource(R.string.folders_opacity),
                stringResource(R.string.folders_outline), stringResource(R.string.folders_effect), stringResource(R.string.folders_preview),
                stringResource(R.string.folders_open), stringResource(R.string.folders_blur),
            ),
        ) { onApply { FolderLook() } }
    }
    if (choosing) {
        ColourChooserSheet(
            initial = look.customColor,
            preview = { hex ->
                CompositionLocalProvider(LocalFolderLook provides look.copy(color = FolderColor.CUSTOM, customColor = hex)) { FolderLookPreview(apps.take(9), icons) }
            },
            onUse = { hex -> onApply { it.copy(color = FolderColor.CUSTOM, customColor = hex) }; choosing = false },
            onClose = { choosing = false },
        )
    }
    }
}

/** A titled set of radio choices, grouped so TalkBack reads "1 of n". */
@Composable
private fun Group(title: Int, id: String, highlight: String?, content: @Composable () -> Unit) {
    SettingBlock(id, highlight) {
        Section(title)
        Column(Modifier.selectableGroup()) { content() }
    }
}

/** The Settings row's value, e.g. "Rounded · Theme · 12%". */
@Composable
internal fun foldersSummary(look: FolderLook): String = stringResource(
    R.string.settings_folders_summary,
    stringResource(SHAPES.first { it.first == look.shape }.second),
    stringResource(if (look.color == FolderColor.CUSTOM) R.string.folders_color_custom else R.string.folders_color_theme_short),
    look.opacity,
)
