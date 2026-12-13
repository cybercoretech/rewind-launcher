package net.cybercoretech.rewind.widgets

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings
import net.cybercoretech.rewind.model.RetroWidget

/**
 * Opens what a Rewind widget stands for: a clock opens the alarms, the battery opens battery usage (or, where a
 * phone has no such screen, battery saver settings). A phone with neither does nothing.
 */
fun openForRetroWidget(context: Context, kind: RetroWidget) {
    fun start(action: String) = context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    when (kind) {
        RetroWidget.BATTERY -> runCatching { start(Intent.ACTION_POWER_USAGE_SUMMARY) }
            .recoverCatching { start(Settings.ACTION_BATTERY_SAVER_SETTINGS) }
        RetroWidget.FLIP_CLOCK, RetroWidget.LCD_CLOCK, RetroWidget.ANALOG_CLOCK -> runCatching { start(AlarmClock.ACTION_SHOW_ALARMS) }
        // These two handle their own taps (buttons, the player, the message); nothing to open for the widget as a whole.
        RetroWidget.CASSETTE, RetroWidget.PAGER -> Unit
    }
}
