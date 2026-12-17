package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import kotlinx.serialization.KSerializer
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.RewindJson
import net.cybercoretech.rewind.theme.FrameShape
import net.cybercoretech.rewind.theme.IndicatorStyle
import net.cybercoretech.rewind.theme.PackFont
import net.cybercoretech.rewind.theme.PageTransition
import net.cybercoretech.rewind.theme.PanelStyle
import net.cybercoretech.rewind.theme.ReadabilityProblem
import net.cybercoretech.rewind.theme.ScrollerStyle
import net.cybercoretech.rewind.theme.SurfaceEffect
import net.cybercoretech.rewind.theme.THEME_NAME_MAX
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.readabilityProblem
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.family

/** Keeps the draft across configuration changes; it is a plain data class, saved as its JSON. */
private val DraftSaver = Saver<ThemePack, String>(
    save = { RewindJson.encodeToString(ThemePack.serializer(), it) },
    restore = { RewindJson.decodeFromString(ThemePack.serializer(), it) },
)

/** One editable colour: its tag key, label, and how to read and write it on a pack. */
private class ColourField(val key: String, val label: String, val get: (ThemePack) -> String, val set: (ThemePack, String) -> ThemePack)

/**
 * Edits [initial] (one of the owner's themes, or a fresh copy when [isNew]) with a live preview pinned above the
 * sections. Nothing is written until Save, which hands the draft to [onSave]; Save is disabled while the draft fails
 * the readability rules, and one line says what to fix. Back (or Close) with changes asks "Discard changes?".
 */
@Composable
fun ThemeEditor(
    initial: ThemePack,
    isNew: Boolean,
    plainFont: Boolean,
    reducedMotion: Boolean,
    onSave: (ThemePack) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable(initial, stateSaver = DraftSaver) { mutableStateOf(initial) }
    var choosing by rememberSaveable { mutableStateOf<String?>(null) }
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    val problem = draft.readabilityProblem()
    val nameOk = draft.name.isNotBlank()
    // Reads the draft when it runs: a captured "changed" value would be memoized by the compiler and go stale.
    val leave: () -> Unit = { if (draft != initial) askDiscard = true else onClose() }
    BackHandler(onBack = leave)

    val tokens = RewindTheme.current.tokens
    val text = tokens.surfaceText
    val fields = colourFields(draft)
    Box(modifier.fillMaxSize().testTag("theme-editor").pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().background(tokens.surface).statusBarsPadding().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.editor_title), Modifier.weight(1f).semantics { heading() },
                    color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp,
                )
                Text(
                    stringResource(R.string.overlay_close),
                    Modifier.heightIn(min = comfortTarget).clickable(role = Role.Button, onClick = leave).padding(12.dp),
                    color = text, fontSize = 16.sp,
                )
                val canSave = problem == null && nameOk
                Text(
                    stringResource(R.string.editor_save),
                    Modifier.testTag("editor-save").heightIn(min = comfortTarget)
                        .clickable(enabled = canSave, role = Role.Button) { onSave(draft.copy(name = draft.name.trim())) }
                        .padding(12.dp),
                    color = if (canSave) tokens.accent else text.copy(alpha = 0.4f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            ThemeEditorPreview(draft, plainFont, reducedMotion)
            if (problem != null) {
                Text(
                    problemText(problem),
                    Modifier.fillMaxWidth().background(tokens.surface).padding(horizontal = 16.dp, vertical = 8.dp).testTag("editor-problem"),
                    color = tokens.accent, fontSize = 15.sp,
                )
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().background(tokens.surface).verticalScroll(rememberScrollState())
                    .navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    draft.name, { draft = draft.copy(name = it.take(THEME_NAME_MAX)) },
                    Modifier.fillMaxWidth().testTag("editor-name"),
                    label = { Text(stringResource(R.string.editor_name)) }, singleLine = true,
                )

                Section(stringResource(R.string.editor_colours))
                for (f in fields) ColourRow(f.label, f.get(draft), "colour-${f.key}") { choosing = f.key }
                SwitchRow(stringResource(R.string.editor_border), draft.icons.border != null, "border-switch") { on ->
                    draft = draft.copy(icons = draft.icons.copy(border = if (on) draft.palette.accent else null))
                }
                SwitchRow(stringResource(R.string.editor_three_stops), draft.icons.glyph.size == 3, "glyph-stops-3") { on ->
                    val g = draft.icons.glyph
                    draft = draft.copy(icons = draft.icons.copy(glyph = if (on) g.take(2) + draft.palette.accentAlt else g.take(2)))
                }

                Section(stringResource(R.string.editor_fonts))
                Choices(stringResource(R.string.editor_display_font), PackFont.entries, draft.fonts.display, "font-display", PackFont.serializer(), { fontLabel(it) }, fontOf = { it.family() }) {
                    draft = draft.copy(fonts = draft.fonts.copy(display = it))
                }
                Choices(stringResource(R.string.editor_body_font), PackFont.entries, draft.fonts.body, "font-body", PackFont.serializer(), { fontLabel(it) }, fontOf = { it.family() }) {
                    draft = draft.copy(fonts = draft.fonts.copy(body = it))
                }

                Section(stringResource(R.string.editor_icons))
                Choices(stringResource(R.string.editor_frame), FrameShape.entries, draft.icons.frame, "frame", FrameShape.serializer(), { optLabel(it.name) }) {
                    draft = draft.copy(icons = draft.icons.copy(frame = it))
                }
                val tileAlphaLabel = stringResource(R.string.editor_tile_alpha)
                Text(tileAlphaLabel, color = text, fontSize = 15.sp)
                Slider(
                    draft.icons.tileAlpha, { draft = draft.copy(icons = draft.icons.copy(tileAlpha = (it * 100).toInt() / 100f)) },
                    Modifier.fillMaxWidth().testTag("tile-alpha").semantics { contentDescription = tileAlphaLabel },
                )
                SwitchRow(stringResource(R.string.editor_scanlines), draft.icons.scanlines, "scanlines-switch") {
                    draft = draft.copy(icons = draft.icons.copy(scanlines = it))
                }

                Section(stringResource(R.string.editor_surface))
                Choices(stringResource(R.string.editor_effect), SurfaceEffect.entries, draft.surface.effect, "effect", SurfaceEffect.serializer(), { optLabel(it.name) }) {
                    draft = draft.copy(surface = draft.surface.copy(effect = it))
                }
                Choices(stringResource(R.string.editor_panel), PanelStyle.entries, draft.surface.panel, "panel", PanelStyle.serializer(), { optLabel(it.name) }) {
                    draft = draft.copy(surface = draft.surface.copy(panel = it))
                }

                Section(stringResource(R.string.editor_motion))
                Choices(stringResource(R.string.editor_page), PageTransition.entries, draft.motion.page, "page", PageTransition.serializer(), { optLabel(it.name) }) {
                    draft = draft.copy(motion = draft.motion.copy(page = it))
                }
                Choices(stringResource(R.string.editor_scroller), ScrollerStyle.entries, draft.motion.scroller, "scroller", ScrollerStyle.serializer(), { optLabel(it.name) }) {
                    draft = draft.copy(motion = draft.motion.copy(scroller = it))
                }
                SwitchRow(stringResource(R.string.editor_cursor), draft.motion.cursor, "cursor-switch") {
                    draft = draft.copy(motion = draft.motion.copy(cursor = it))
                }

                Section(stringResource(R.string.editor_indicator))
                Choices(stringResource(R.string.editor_indicator), IndicatorStyle.entries, draft.indicator, "indicator", IndicatorStyle.serializer(), { optLabel(it.name) }) {
                    draft = draft.copy(indicator = it)
                }
            }
        }

        val field = fields.firstOrNull { it.key == choosing }
        if (field != null) {
            ColourChooserSheet(
                initial = field.get(draft),
                // The whole preview in the colour being picked.
                preview = { hex -> ThemeEditorPreview(field.set(draft, hex), plainFont, reducedMotion) },
                onUse = { hex -> draft = field.set(draft, hex); choosing = null },
                onClose = { choosing = null },
            )
        }
        if (askDiscard) DiscardSheet(onDiscard = { askDiscard = false; onClose() }, onKeep = { askDiscard = false })
    }
}

@Composable
private fun colourFields(draft: ThemePack): List<ColourField> {
    fun palette(key: String, label: String, get: (ThemePack) -> String, set: (ThemePack, String) -> ThemePack) = ColourField(key, label, get, set)
    val list = mutableListOf(
        palette("background", stringResource(R.string.editor_c_background), { it.palette.background }) { p, c -> p.copy(palette = p.palette.copy(background = c)) },
        palette("surface", stringResource(R.string.editor_c_surface), { it.palette.surface }) { p, c -> p.copy(palette = p.palette.copy(surface = c)) },
        palette("surfaceText", stringResource(R.string.editor_c_surface_text), { it.palette.surfaceText }) { p, c -> p.copy(palette = p.palette.copy(surfaceText = c)) },
        palette("text", stringResource(R.string.editor_c_text), { it.palette.text }) { p, c -> p.copy(palette = p.palette.copy(text = c)) },
        palette("textMuted", stringResource(R.string.editor_c_text_muted), { it.palette.textMuted }) { p, c -> p.copy(palette = p.palette.copy(textMuted = c)) },
        palette("accent", stringResource(R.string.editor_c_accent), { it.palette.accent }) { p, c -> p.copy(palette = p.palette.copy(accent = c)) },
        palette("accentAlt", stringResource(R.string.editor_c_accent_alt), { it.palette.accentAlt }) { p, c -> p.copy(palette = p.palette.copy(accentAlt = c)) },
        palette("glow", stringResource(R.string.editor_c_glow), { it.palette.glow }) { p, c -> p.copy(palette = p.palette.copy(glow = c)) },
        palette("tile", stringResource(R.string.editor_c_tile), { it.icons.tile }) { p, c -> p.copy(icons = p.icons.copy(tile = c)) },
    )
    if (draft.icons.border != null) {
        list += palette("border", stringResource(R.string.editor_c_border), { it.icons.border ?: it.palette.accent }) { p, c -> p.copy(icons = p.icons.copy(border = c)) }
    }
    draft.icons.glyph.indices.forEach { i ->
        list += palette("glyph$i", stringResource(R.string.editor_c_glyph, i + 1), { it.icons.glyph.getOrElse(i) { "#ffffff" } }) { p, c ->
            p.copy(icons = p.icons.copy(glyph = p.icons.glyph.toMutableList().also { g -> if (i < g.size) g[i] = c }))
        }
    }
    return list
}

@Composable
private fun problemText(problem: ReadabilityProblem): String = stringResource(
    when (problem) {
        ReadabilityProblem.TEXT, ReadabilityProblem.MUTED_TEXT, ReadabilityProblem.ACCENT -> R.string.editor_problem_text
        ReadabilityProblem.PANEL_TEXT -> R.string.editor_problem_panel
        ReadabilityProblem.BEVEL_TITLE -> R.string.editor_problem_title
        ReadabilityProblem.OTHER -> R.string.editor_problem_other
    },
)

private fun fontLabel(font: PackFont): String = when (font) {
    PackFont.SYSTEM -> "System"
    PackFont.VT323 -> "VT323"
    PackFont.IBM_PLEX_MONO -> "IBM Plex Mono"
    PackFont.ORBITRON -> "Orbitron"
    PackFont.EXO2 -> "Exo 2"
    PackFont.SILKSCREEN -> "Silkscreen"
}

@Composable
private fun optLabel(name: String): String = stringResource(
    when (name) {
        "SQUIRCLE" -> R.string.opt_squircle
        "SQUARE" -> R.string.opt_square
        "CIRCLE" -> R.string.opt_circle
        "BEVEL" -> R.string.opt_bevel
        "NONE" -> R.string.opt_none
        "SCANLINES" -> R.string.opt_scanlines
        "HORIZON_GRID" -> R.string.opt_horizon_grid
        "MEMPHIS" -> R.string.opt_memphis
        "CONFETTI" -> R.string.opt_confetti
        "TRACKING" -> R.string.opt_tracking
        "LCD" -> R.string.opt_lcd
        "STARFIELD" -> R.string.opt_starfield
        "BUBBLES" -> R.string.opt_bubbles
        "FLAT" -> R.string.opt_flat
        "GLOW" -> R.string.opt_glow
        "SLIDE" -> R.string.opt_slide
        "FADE" -> R.string.opt_fade
        "FLICKER" -> R.string.opt_flicker
        "WAVE" -> R.string.opt_wave
        "BLOCK" -> R.string.opt_block
        "DOTS" -> R.string.opt_dots
        "LED" -> R.string.opt_led
        else -> R.string.opt_counter
    },
)

@Composable
private fun Section(title: String) {
    Text(
        title, Modifier.padding(top = 12.dp).semantics { heading() },
        color = RewindTheme.current.tokens.surfaceText, fontFamily = RewindTheme.current.display,
        fontWeight = FontWeight.SemiBold, fontSize = 19.sp,
    )
}

@Composable
private fun ColourRow(label: String, hex: String, tag: String, onClick: () -> Unit) {
    val t = RewindTheme.current.tokens
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(tag).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$label, $hex" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), color = t.surfaceText, fontSize = 15.sp)
        Text(hex, Modifier.padding(end = 12.dp), color = t.surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
        Box(
            Modifier.size(28.dp).background(colourOrClear(hex), RoundedCornerShape(6.dp))
                .border(1.dp, t.surfaceText.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
        )
    }
}

private fun colourOrClear(hex: String): Color =
    runCatching { Color(0xFF000000L or hex.removePrefix("#").toLong(16)) }.getOrDefault(Color.Transparent)

@Composable
private fun SwitchRow(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(tag).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), color = RewindTheme.current.tokens.surfaceText, fontSize = 15.sp)
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A labelled group of chips, one per value; each chip's tag is `<prefix>-<serial name>`. */
@Composable
private fun <T : Enum<T>> Choices(
    label: String,
    values: List<T>,
    selected: T,
    prefix: String,
    serializer: KSerializer<T>,
    name: @Composable (T) -> String,
    fontOf: ((T) -> androidx.compose.ui.text.font.FontFamily)? = null,
    onPick: (T) -> Unit,
) {
    val t = RewindTheme.current.tokens
    Text(label, color = t.surfaceText, fontSize = 15.sp)
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (v in values) {
            val on = v == selected
            val shape = RoundedCornerShape(8.dp)
            Box(
                Modifier.heightIn(min = comfortTarget).testTag("$prefix-${serializer.descriptor.getElementName(v.ordinal)}")
                    .border(if (on) 2.dp else 1.dp, if (on) t.accent else t.surfaceText.copy(alpha = 0.4f), shape)
                    .selectable(on, role = Role.RadioButton) { onPick(v) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(name(v), color = t.surfaceText, fontSize = 15.sp, fontFamily = fontOf?.invoke(v))
            }
        }
    }
}

/** "Discard changes?" over a scrim, in the app's own panel style. */
@Composable
private fun DiscardSheet(onDiscard: () -> Unit, onKeep: () -> Unit) {
    BackHandler(onBack = onKeep)
    val t = RewindTheme.current.tokens
    val title = stringResource(R.string.editor_discard_title)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().background(t.background.copy(alpha = 0.55f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onKeep),
        )
        PackPanel(Modifier.padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(16.dp)) {
                Text(title, Modifier.semantics { heading() }, color = t.surfaceText, fontFamily = RewindTheme.current.display, fontSize = 20.sp)
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onKeep, Modifier.testTag("discard-keep").heightIn(min = comfortTarget)) { Text(stringResource(R.string.editor_keep)) }
                    TextButton(onClick = onDiscard, Modifier.testTag("discard-confirm").heightIn(min = comfortTarget)) { Text(stringResource(R.string.editor_discard)) }
                }
            }
        }
    }
}
