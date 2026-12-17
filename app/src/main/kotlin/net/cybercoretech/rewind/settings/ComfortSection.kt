package net.cybercoretech.rewind.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.HoldTime
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.Wobble
import net.cybercoretech.rewind.model.resetComfortSection
import net.cybercoretech.rewind.theme.ui.comfortTarget

/** Comfort: hold time, wobble allowance, larger touch areas, the Try it pad, reduce motion and plain font. */
@Composable
internal fun ComfortSection(config: RewindConfig, onApply: ((RewindConfig) -> RewindConfig) -> Unit, highlight: String?) {
    val comfort = config.comfort
    SettingBlock("hold-time", highlight) {
        Section(R.string.comfort_hold_time)
        // The phone's own hold time (Android's "Touch and hold delay"), shown so Normal means something.
        val system = remember { android.view.ViewConfiguration.getLongPressTimeout() }
        val normal = stringResource(R.string.comfort_hold_normal, String.format(Locale.getDefault(), "%.1f", system / 1000f))
        Column(Modifier.selectableGroup()) {
            for (h in HoldTime.entries) {
                val label = when (h) {
                    HoldTime.SHORT -> stringResource(R.string.comfort_hold_short)
                    HoldTime.NORMAL -> normal
                    HoldTime.LONG -> stringResource(R.string.comfort_hold_long)
                }
                TextChoice(label, "comfort-hold-${h.name.lowercase()}", comfort.holdTime == h) {
                    onApply { it.copy(comfort = it.comfort.copy(holdTime = h)) }
                }
            }
        }
    }
    SettingBlock("wobble", highlight) {
        Section(R.string.comfort_wobble)
        Text(
            stringResource(R.string.comfort_wobble_hint), Modifier.padding(horizontal = 16.dp),
            color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp,
        )
        Column(Modifier.selectableGroup()) {
            for (w in Wobble.entries) {
                val label = when (w) {
                    Wobble.SMALL -> R.string.comfort_wobble_small
                    Wobble.NORMAL -> R.string.comfort_wobble_normal
                    Wobble.BIG -> R.string.comfort_wobble_big
                }
                Choice(label, "comfort-wobble-${w.name.lowercase()}", comfort.wobble == w) {
                    onApply { it.copy(comfort = it.comfort.copy(wobble = w)) }
                }
            }
        }
    }
    SettingBlock("large-touch", highlight) {
        HintSwitch(R.string.comfort_large_touch, R.string.comfort_large_touch_hint, "comfort-large-touch", comfort.largeTouch) { on ->
            onApply { it.copy(comfort = it.comfort.copy(largeTouch = on)) }
        }
    }
    SettingBlock("reduce-motion", highlight) {
        SwitchRow(R.string.settings_reduce_motion, "settings-reduce-motion", config.reducedMotion) { on -> onApply { it.copy(reducedMotion = on) } }
    }
    SettingBlock("plain-font", highlight) {
        SwitchRow(R.string.settings_plain_font, "settings-plain-font", config.plainFont) { on -> onApply { it.copy(plainFont = on) } }
    }
    ResetSectionButton(
        section = stringResource(R.string.settings_section_comfort),
        changes = listOf(
            stringResource(R.string.comfort_hold_time),
            stringResource(R.string.comfort_wobble),
            stringResource(R.string.comfort_large_touch),
            stringResource(R.string.settings_reduce_motion),
            stringResource(R.string.settings_plain_font),
        ),
    ) { onApply { it.resetComfortSection() } }
}

/** A radio row whose label is already text (Choice takes a string resource). */
@Composable
private fun TextChoice(label: String, tag: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(tag)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, color = surfaceText, fontSize = 16.sp)
    }
}

/** Comfort's one-line summary: `Hold: normal · Wobble: normal · Big touch off`. */
@Composable
internal fun comfortSummary(config: RewindConfig): String {
    val c = config.comfort
    return stringResource(
        R.string.comfort_summary,
        stringResource(holdWord(c.holdTime)),
        stringResource(wobbleWord(c.wobble)),
        stringResource(if (c.largeTouch) R.string.settings_state_on else R.string.settings_state_off),
    )
}

internal fun holdWord(h: HoldTime): Int = when (h) {
    HoldTime.SHORT -> R.string.comfort_sum_short
    HoldTime.NORMAL -> R.string.comfort_sum_normal
    HoldTime.LONG -> R.string.comfort_sum_long
}

internal fun wobbleWord(w: Wobble): Int = when (w) {
    Wobble.SMALL -> R.string.comfort_sum_small
    Wobble.NORMAL -> R.string.comfort_sum_normal
    Wobble.BIG -> R.string.comfort_sum_big
}
