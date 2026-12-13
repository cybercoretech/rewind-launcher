package net.cybercoretech.rewind.exports

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.pages.widgets.retro.BatteryState

/** What the exported battery shows; it is redrawn only when this changes. */
data class BatteryShown(val level: Int, val low: Boolean, val charging: Boolean) {
    companion object {
        /** [low] is the 15 % warning, as Rewind's own battery widget. */
        fun of(level: Int, charging: Boolean) = BatteryShown(level, level <= 15, charging)
    }
}

fun shouldRedraw(before: BatteryShown?, now: BatteryShown): Boolean = before != now

internal fun BatteryState.shown() = BatteryShown.of(level, charging)

/** The last battery state drawn on other launchers (the same for every placed battery). */
internal class LastBattery(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("export-battery", Context.MODE_PRIVATE)

    fun get(): BatteryShown? =
        if (!prefs.contains("level")) null
        else BatteryShown(prefs.getInt("level", 0), prefs.getBoolean("low", false), prefs.getBoolean("charging", false))

    fun set(s: BatteryShown) = prefs.edit { putInt("level", s.level).putBoolean("low", s.low).putBoolean("charging", s.charging) }
}

/** One refresh: redraws (and remembers) only when what the battery shows changed; an unknown battery changes nothing. */
internal fun batteryTick(last: LastBattery, now: BatteryShown?, redraw: () -> Unit) {
    if (now == null || !shouldRedraw(last.get(), now)) return
    redraw()
    last.set(now)
}

private fun refreshIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
    context, 0, Intent(context, BatteryRefreshReceiver::class.java),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

/**
 * Every 15 minutes, inexact and non-waking (RTC): Android batches it, and one that falls due while the phone sleeps
 * runs when it wakes. No permission. Replaces any earlier schedule.
 */
fun scheduleBatteryRefresh(context: Context) {
    val alarms = context.getSystemService(AlarmManager::class.java) ?: return
    alarms.setInexactRepeating(
        AlarmManager.RTC, System.currentTimeMillis() + AlarmManager.INTERVAL_FIFTEEN_MINUTES,
        AlarmManager.INTERVAL_FIFTEEN_MINUTES, refreshIntent(context),
    )
}

fun cancelBatteryRefresh(context: Context) {
    context.getSystemService(AlarmManager::class.java)?.cancel(refreshIntent(context))
}

/** The 15-minute refresh's target: redraws every placed battery when its percentage, warning or charging changed. */
class BatteryRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        batteryTick(LastBattery(context), readBattery(context)?.shown()) {
            val manager = AppWidgetManager.getInstance(context) ?: return@batteryTick
            for (id in manager.getAppWidgetIds(ComponentName(context, BatteryExportReceiver::class.java))) {
                updateExport(context, manager, id, RetroWidget.BATTERY)
            }
        }
    }
}
