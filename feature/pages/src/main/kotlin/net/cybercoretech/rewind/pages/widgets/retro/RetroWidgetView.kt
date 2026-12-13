package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.util.Locale
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.theme.ui.PackPanel

/** What tapping a Rewind widget does; the app provides it (a clock opens alarms, the battery opens battery usage). */
val LocalRetroWidgetTap = staticCompositionLocalOf<(RetroWidget) -> Unit> { {} }

/** The time as TalkBack reads it and the clocks label it: "10:42 PM", or "22:42" on a 24-hour phone. */
internal fun ClockReading.spoken(): String =
    time.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault()))

/**
 * One of Rewind's own widgets in the theme's panel. The clocks and the battery listen only while [visible] and
 * Rewind is started. The whole widget is one button for TalkBack, read as its value. Not [interactive] (a preview):
 * no tap and nothing for TalkBack, so the row around it gets both.
 */
@Composable
fun RetroWidgetView(kind: RetroWidget, visible: Boolean, modifier: Modifier = Modifier, interactive: Boolean = true) {
    val active = rememberActive(visible)
    if (kind == RetroWidget.CASSETTE || kind == RetroWidget.PAGER) {
        // These two own their taps and TalkBack nodes: buttons, arrows, and a body that opens the player or the message.
        val host = LocalRetroHost.current
        val context = LocalContext.current
        val media = LocalRetroMedia.current ?: remember(context) { AndroidMediaAccess(context.applicationContext) }
        PackPanel(if (interactive) modifier else modifier.clearAndSetSemantics { }) {
            Box(Modifier.fillMaxSize().padding(8.dp)) {
                when {
                    kind == RetroWidget.CASSETTE && !host.notificationAccess && interactive -> AccessNotice(interactive, host.openAccessSettings)
                    kind == RetroWidget.CASSETTE -> {
                        val reading = rememberCassette(media, watch = active && interactive && host.notificationAccess)
                        if (reading == CassetteReading.NoAccess && interactive) AccessNotice(interactive, host.openAccessSettings)
                        else CassetteWidget(reading, media, active, interactive, preview = !interactive)
                    }
                    !host.notificationAccess -> AccessNotice(interactive, host.openAccessSettings)
                    else -> PagerWidget(rememberPagerEntries(active, host), host, interactive)
                }
            }
        }
        return
    }
    val tap = LocalRetroWidgetTap.current
    val description: String
    val content: @Composable () -> Unit
    when (kind) {
        RetroWidget.BATTERY -> {
            val battery by rememberBattery(active)
            val b = battery
            description = when {
                b == null -> stringResource(R.string.retro_battery)
                b.charging -> stringResource(R.string.widget_battery_charging_cd, b.level)
                else -> stringResource(R.string.widget_battery_cd, b.level)
            }
            content = { BatteryWidget(b) }
        }
        else -> {
            val clock by rememberClock(active)
            val c = clock
            description = c.spoken()
            content = when (kind) {
                RetroWidget.FLIP_CLOCK -> { { FlipClock(c) } }
                RetroWidget.LCD_CLOCK -> { { LcdClock(c) } }
                else -> { { AnalogClock(c) } }
            }
        }
    }
    PackPanel(
        if (interactive) modifier.clickable { tap(kind) }.semantics { contentDescription = description; role = Role.Button }
        else modifier.clearAndSetSemantics { },
    ) {
        Box(Modifier.fillMaxSize().padding(8.dp).clearAndSetSemantics { }) { content() }
    }
}
