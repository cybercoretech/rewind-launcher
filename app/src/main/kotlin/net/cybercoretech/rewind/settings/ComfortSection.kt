package net.cybercoretech.rewind.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.cybercoretech.rewind.pages.grid.edit.holdOrDrag
import net.cybercoretech.rewind.theme.ui.RewindTheme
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
import net.cybercoretech.rewind.model.timeoutMillis
import net.cybercoretech.rewind.theme.ui.comfortTarget

/** Comfort: hold time, wobble allowance, larger touch areas, the Try it pad, reduce motion and plain font. */
@Composable
internal fun ComfortSection(config: RewindConfig, onApply: ((RewindConfig) -> RewindConfig) -> Unit, highlight: String?) {
    val comfort = config.comfort
    SettingBlock("hold-time", highlight) {
        Section(R.string.comfort_hold_time)
        // The phone's own hold time (Android's "Touch and hold delay"), shown so Normal means something.
        val system = remember { android.view.ViewConfiguration.getLongPressTimeout().toLong() }
        Column(Modifier.selectableGroup()) {
            for (h in HoldTime.entries) {
                // Each label shows the time it really gives on this phone.
                val secs = seconds(h.timeoutMillis(system))
                val label = when (h) {
                    HoldTime.SHORT -> stringResource(R.string.comfort_hold_short, secs)
                    HoldTime.NORMAL -> stringResource(R.string.comfort_hold_normal, secs)
                    HoldTime.LONG -> stringResource(R.string.comfort_hold_long, secs)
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
    SettingBlock("try-it", highlight) {
        Section(R.string.comfort_try_it)
        Text(stringResource(R.string.comfort_try_hint), Modifier.padding(horizontal = 16.dp), color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
        TryItPad(Modifier.padding(16.dp))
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

/** 350 ms → "0.35", 800 ms → "0.8", in the phone's own number format. */
private fun seconds(ms: Long): String =
    String.format(Locale.getDefault(), if (ms % 100 == 0L) "%.1f" else "%.2f", ms / 1000f)

private enum class TryResult(val text: Int) {
    HOLD(R.string.comfort_try_hold), DRAG(R.string.comfort_try_drag), SHORT(R.string.comfort_try_short), MOVED(R.string.comfort_try_moved),
}

/**
 * Hold it and a ring fills over the hold time; afterwards it says Hold, Drag, or Too short. The hold and the drag come
 * from the launcher's own hold-or-drag gesture, so the pad feels exactly like holding an app.
 */
@Composable
internal fun TryItPad(modifier: Modifier = Modifier) {
    val tokens = RewindTheme.current.tokens
    val reduced = RewindTheme.current.reducedMotion
    val timeout = LocalViewConfiguration.current.longPressTimeoutMillis
    val ring = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<TryResult?>(null) }
    val label = stringResource(R.string.comfort_try_pad)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(
            Modifier.size(120.dp).testTag("comfort-try-pad")
                .semantics { contentDescription = label; role = Role.Button }
                .background(tokens.surface, RoundedCornerShape(16.dp))
                .border(1.dp, tokens.accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                // Watches the finger without taking it: starts the ring on the way down, and on the way up says
                // Too short if the hold-or-drag gesture below didn't answer.
                .pointerInput(timeout, reduced) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        result = null
                        var moved = false
                        val fill = scope.launch {
                            ring.snapTo(0f)
                            if (reduced) { delay(timeout); ring.snapTo(1f) } else ring.animateTo(1f, tween(timeout.toInt(), easing = LinearEasing))
                        }
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            // Drifting past the allowance before the hold time ends the try: the ring empties.
                            if (!moved && change != null && change.uptimeMillis - down.uptimeMillis < timeout &&
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                            ) {
                                moved = true
                                fill.cancel()
                                scope.launch { ring.snapTo(0f) }
                            }
                        } while (event.changes.any { it.pressed })
                        fill.cancel()
                        scope.launch {
                            ring.snapTo(0f)
                            if (result == null) result = if (moved) TryResult.MOVED else TryResult.SHORT
                        }
                    }
                }
                .holdOrDrag(onHold = { result = TryResult.HOLD }, onDragStart = {}, onDrag = {}, onDrop = { result = TryResult.DRAG })
                .drawBehind {
                    val stroke = 6.dp.toPx()
                    drawArc(
                        tokens.accent, startAngle = -90f, sweepAngle = 360f * ring.value, useCenter = false,
                        topLeft = Offset(stroke * 2, stroke * 2), size = Size(size.width - stroke * 4, size.height - stroke * 4),
                        style = Stroke(stroke),
                    )
                },
        )
        Text(
            result?.let { stringResource(it.text) } ?: "",
            Modifier.weight(1f).testTag("comfort-try-result").semantics { liveRegion = LiveRegionMode.Polite },
            color = tokens.accent, fontSize = 20.sp,
        )
    }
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
