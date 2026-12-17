package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.GestureAction
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.ui.RewindTheme

/* The rows every Settings screen is built from: sections, choices, switches, steppers, value rows, kickers and Reset. */

/** Text on the settings surface: the pack's sheet text colour. */
internal val surfaceText: Color @Composable get() = RewindTheme.current.tokens.surfaceText

/** A muted heading over a group of rows. */
@Composable
internal fun Section(title: Int) {
    Text(
        stringResource(title),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp).semantics { heading() },
        color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp,
    )
}

/** A `// kicker` over a group: the accent colour, in the theme's display font. */
@Composable
internal fun Kicker(text: Int) {
    Text(
        stringResource(text),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 6.dp).semantics { heading() },
        color = RewindTheme.current.tokens.accent, fontFamily = RewindTheme.current.display, fontSize = 13.sp,
        letterSpacing = 1.sp,
    )
}

/**
 * One searchable setting: its rows inside a block tagged `setting-<id>` (see [SETTINGS_INDEX]). [highlight] is the
 * id search opened this screen at, or null.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingBlock(id: String, highlight: String?, content: @Composable ColumnScope.() -> Unit) {
    val on = id == highlight
    val requester = remember { BringIntoViewRequester() }
    val reduced = RewindTheme.current.reducedMotion
    val accent = RewindTheme.current.tokens.accent
    val flash = remember { Animatable(0f) }
    val said = stringResource(R.string.settings_highlighted)
    // Only once the row has been laid out is there anything to scroll to (a screen opened at it has no layout yet).
    var placed by remember { mutableStateOf(false) }
    // Search opened the screen at this setting: bring it into view, then flash it once (not with Reduce motion).
    LaunchedEffect(on, placed) {
        if (!on || !placed) return@LaunchedEffect
        requester.bringIntoView()
        if (!reduced) {
            flash.snapTo(0.3f)
            flash.animateTo(0f, tween(durationMillis = 1000))
        }
    }
    Column(
        Modifier.fillMaxWidth().testTag("setting-$id").bringIntoViewRequester(requester)
            .then(if (on && !placed) Modifier.onPlaced { placed = true } else Modifier)
            .drawBehind { if (flash.value > 0f) drawRect(accent.copy(alpha = flash.value)) }
            .then(if (on) Modifier.semantics { stateDescription = said } else Modifier),
        content = content,
    )
}

/** `rw_glyph_<name>` by name, as the icon loader does (glyphs are kept from shrinking by `rewind_keep.xml`); 0 if absent. */
@SuppressLint("DiscouragedApi")
internal fun glyphResource(context: Context, name: String): Int =
    context.resources.getIdentifier("rw_glyph_$name", "drawable", context.packageName)

@Composable
internal fun Choice(label: Int, tag: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(tag)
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

/** A switch with a line of explanation under its label. */
@Composable
internal fun HintSwitch(label: Int, hint: Int, tag: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 8.dp).testTag(tag)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(label), color = surfaceText, fontSize = 16.sp)
            Text(stringResource(hint), color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
        }
        // The row is the control; the switch only shows its state.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A row that opens something, with its current [value] on the right (tagged `<tag>-value`). */
@Composable
internal fun ValueRow(label: String, tag: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
        Text(value, Modifier.testTag("$tag-value"), color = surfaceText.copy(alpha = 0.75f), fontSize = 16.sp)
        Text("  ›", color = surfaceText.copy(alpha = 0.75f), fontSize = 20.sp)
    }
}

/** A labelled − value + row; each step applies [onSet] with the new value, and each end disables its button. */
@Composable
internal fun StepperRow(label: Int, tag: String, value: Int, range: IntRange, less: Int, more: Int, onSet: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f), color = surfaceText, fontSize = 16.sp)
        Stepper("$tag-minus", "−", stringResource(less), value > range.first) { onSet(value - 1) }
        Text(
            value.toString(),
            Modifier.widthIn(min = 40.dp).testTag("$tag-value"),
            color = surfaceText, fontSize = 20.sp, textAlign = TextAlign.Center,
        )
        Stepper("$tag-plus", "+", stringResource(more), value < range.last) { onSet(value + 1) }
    }
}

@Composable
internal fun Stepper(tag: String, glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        glyph,
        Modifier.testTag(tag).heightIn(min = comfortTarget).widthIn(min = comfortTarget).alpha(if (enabled) 1f else 0.4f)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        color = surfaceText, fontSize = 24.sp, textAlign = TextAlign.Center,
    )
}

/** A row of chips, one of which is selected. */
@Composable
internal fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** The Icons row's value: the chosen pack's label, or Rewind when that pack is not installed; empty while packs load. */
@Composable
internal fun iconsLabel(encoded: String, installed: List<IconPack>?): String = if (installed == null) "" else when (val choice = IconChoice.parse(encoded)) {
    IconChoice.System -> stringResource(R.string.icons_system)
    is IconChoice.External -> installed.firstOrNull { it.packageName == choice.packageName }?.label ?: stringResource(R.string.icons_rewind)
    IconChoice.Retro80 -> stringResource(R.string.icons_retro80)
    IconChoice.Retro90 -> stringResource(R.string.icons_retro90)
    IconChoice.Rewind, null -> stringResource(R.string.icons_rewind)
}

internal fun gestureLabel(a: GestureAction): Int = when (a) {
    GestureAction.DRAWER -> R.string.gesture_drawer
    GestureAction.SEARCH -> R.string.gesture_search
    GestureAction.NOTIFICATIONS -> R.string.gesture_notifications
    GestureAction.NOTHING -> R.string.gesture_nothing
}

/**
 * Reset this section to defaults: a dashed button with its note under it. Tapping asks first in a dialog that names
 * [section], lists [changes] (and [note], when something is kept), and only [onReset] on confirm.
 */
@Composable
internal fun ResetSectionButton(section: String, changes: List<String>, note: String? = null, onReset: () -> Unit) {
    val tokens = RewindTheme.current.tokens
    var asking by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp)) {
        Text(
            stringResource(R.string.settings_reset),
            Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag("settings-reset")
                .dashedBorder(tokens.accentAlt)
                .clickable(role = Role.Button) { asking = true }
                .padding(vertical = 14.dp),
            color = tokens.accentAlt, fontSize = 16.sp, textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.settings_reset_note),
            Modifier.padding(top = 6.dp), color = surfaceText.copy(alpha = 0.75f), fontSize = 13.sp,
        )
    }
    if (asking) Dialog(onDismissRequest = { asking = false }) {
        Column(
            Modifier.fillMaxWidth().testTag("settings-reset-confirm")
                .background(tokens.surface, RoundedCornerShape(12.dp))
                .border(1.dp, tokens.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(20.dp),
        ) {
            Text(
                stringResource(R.string.settings_reset_title, section), Modifier.semantics { heading() },
                color = surfaceText, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
            )
            Text(stringResource(R.string.settings_reset_list), Modifier.padding(top = 12.dp), color = surfaceText, fontSize = 15.sp)
            changes.forEach { Text("•  $it", Modifier.padding(start = 8.dp, top = 2.dp), color = surfaceText, fontSize = 15.sp) }
            if (note != null) Text(note, Modifier.padding(top = 10.dp), color = tokens.accent, fontSize = 14.sp)
            Text(stringResource(R.string.settings_reset_keeps), Modifier.padding(top = 10.dp), color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) {
                Text(
                    stringResource(R.string.settings_reset_cancel),
                    Modifier.heightIn(min = comfortTarget).testTag("settings-reset-no").clickable(role = Role.Button) { asking = false }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    color = surfaceText, fontSize = 16.sp,
                )
                Text(
                    stringResource(R.string.settings_reset_confirm),
                    Modifier.heightIn(min = comfortTarget).testTag("settings-reset-yes")
                        .clickable(role = Role.Button) { asking = false; onReset() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    color = tokens.accentAlt, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                )
            }
        }
    }
}

/** A thin dashed outline with rounded corners. */
private fun Modifier.dashedBorder(color: Color): Modifier = drawBehind {
    val stroke = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
    drawRoundRect(color, style = stroke, cornerRadius = CornerRadius(8.dp.toPx()))
}
