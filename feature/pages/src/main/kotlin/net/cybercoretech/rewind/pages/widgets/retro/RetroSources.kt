package net.cybercoretech.rewind.pages.widgets.retro

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import java.time.LocalDateTime

/** The current local time. Tests provide a fixed one; read again on every tick, so a time zone change is picked up. */
val LocalRetroNow = staticCompositionLocalOf<() -> LocalDateTime> { { LocalDateTime.now() } }

/** What a clock shows: the time to the minute and whether the phone uses 24-hour time. */
data class ClockReading(val time: LocalDateTime, val is24Hour: Boolean)

/** The battery as Rewind's widget shows it: [level] in percent (0–100) and whether it is charging. */
data class BatteryState(val level: Int, val charging: Boolean)

/** Whether a widget may work: its page is in sight ([visible]) and Rewind is started. */
@Composable
internal fun rememberActive(visible: Boolean): Boolean {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return visible && state.isAtLeast(Lifecycle.State.STARTED)
}

/**
 * The clock reading, kept current only while [active]: it is read when the widget comes into sight and on every
 * minute tick, time change, time zone change and 12/24-hour change (the system sends a time change for that). No
 * receiver is registered while inactive.
 */
@Composable
internal fun rememberClock(active: Boolean): State<ClockReading> {
    val context = LocalContext.current
    val now = LocalRetroNow.current
    val state = remember { mutableStateOf(ClockReading(now(), DateFormat.is24HourFormat(context))) }
    DisposableEffect(active, context, now) {
        if (!active) return@DisposableEffect onDispose { }
        val read = { state.value = ClockReading(now().withSecond(0).withNano(0), DateFormat.is24HourFormat(context)) }
        read()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) = read()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context.applicationContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.applicationContext.unregisterReceiver(receiver) }
    }
    return state
}

/**
 * The battery, kept current only while [active] (the sticky battery broadcast: no permission). Out of sight it is
 * read once, without registering anything, so a preview shows the level. Null until known.
 */
@Composable
internal fun rememberBattery(active: Boolean): State<BatteryState?> {
    val context = LocalContext.current
    val state = remember {
        val last = runCatching {
            ContextCompat.registerReceiver(context.applicationContext, null, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        }.getOrNull()
        mutableStateOf(last?.let(::batteryStateOf))
    }
    DisposableEffect(active, context) {
        if (!active) return@DisposableEffect onDispose { }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { batteryStateOf(i)?.let { state.value = it } }
        }
        val sticky = ContextCompat.registerReceiver(
            context.applicationContext, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        sticky?.let(::batteryStateOf)?.let { state.value = it }
        onDispose { context.applicationContext.unregisterReceiver(receiver) }
    }
    return state
}

/** The battery from an ACTION_BATTERY_CHANGED intent (a full battery on the charger counts as charging); null when unknown. */
fun batteryStateOf(i: Intent): BatteryState? {
    val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryState((level * 100 / scale).coerceIn(0, 100), charging)
}
