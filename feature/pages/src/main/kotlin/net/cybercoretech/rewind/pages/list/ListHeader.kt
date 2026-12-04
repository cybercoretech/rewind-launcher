package net.cybercoretech.rewind.pages.list

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.cursorBlinks
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import net.cybercoretech.rewind.pages.homeShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Time and date at the top of the list page, in the device locale and 12/24-hour setting ([is24Hour] null =
 * follow the system). The time is re-read from [clock] on every minute tick, time or zone change, and when the
 * page resumes; tests pass a fixed clock so they never depend on the real time.
 *
 * Under a pack with a cursor a block cursor follows the time. It blinks 3 times (500 ms on, 500 ms off) each time
 * [active] turns true, then stays solid; with reduced motion it never blinks.
 */
@Composable
fun ListHeader(
    clock: () -> ZonedDateTime,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
    is24Hour: Boolean? = null,
    /** True while this page is the current one; the cursor blink restarts each time it turns true. */
    active: Boolean = true,
) {
    val theme = RewindTheme.current
    val tokens = theme.tokens
    val context = LocalContext.current
    var now by remember { mutableStateOf(clock()) }
    DisposableEffect(context, clock) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { now = clock() }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK) // runtime-only: cannot be declared in the manifest
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        now = clock()
        onDispose { context.unregisterReceiver(receiver) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = clock() }
    val is24 = is24Hour ?: DateFormat.is24HourFormat(context)
    val timeFormat = remember(locale, is24) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (is24) "Hm" else "hm"), locale)
    }
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd"), locale)
    }
    val density = LocalDensity.current.density
    // Packs with a visible glow colour make the clock glow; Plain's black glow keeps the plain dark halo.
    val clockStyle = if (tokens.glow == Color.Black) homeShadow()
    else TextStyle(shadow = Shadow(tokens.glow.copy(alpha = 0.8f), Offset.Zero, blurRadius = 12f * density))
    val blinks = theme.cursorBlinks()
    var cursorOn by remember { mutableStateOf(true) }
    LaunchedEffect(active, blinks) {
        cursorOn = true
        if (active && blinks) {
            repeat(3) {
                cursorOn = true
                delay(BLINK_HALF_PERIOD_MS)
                cursorOn = false
                delay(BLINK_HALF_PERIOD_MS)
            }
            cursorOn = true
        }
    }
    Column(modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row {
            Text(
                now.format(timeFormat), color = tokens.text, fontFamily = theme.display, fontSize = 48.sp,
                style = clockStyle, modifier = Modifier.alignByBaseline().testTag("header-time"),
            )
            if (theme.pack.motion.cursor && cursorOn) {
                // A block as wide as 0.55 em and as tall as the digits (0.6 em), standing on the clock's baseline.
                val width = with(LocalDensity.current) { (CLOCK_SP * CURSOR_WIDTH_EM).sp.toDp() }
                val height = with(LocalDensity.current) { (CLOCK_SP * CURSOR_HEIGHT_EM).sp.toDp() }
                Box(
                    Modifier.padding(start = 4.dp).alignBy { it.measuredHeight }.size(width, height)
                        .drawBehind { drawRect(tokens.glow.copy(alpha = 0.3f), Offset(-4f * density, -4f * density), Size(size.width + 8f * density, size.height + 8f * density)) }
                        .background(tokens.accent)
                        .testTag("header-cursor"),
                )
            }
        }
        Text(now.format(dateFormat), color = tokens.textMuted, fontFamily = theme.body, fontSize = 16.sp, style = homeShadow(), modifier = Modifier.testTag("header-date"))
    }
}

private const val BLINK_HALF_PERIOD_MS = 500L
private const val CLOCK_SP = 48f
private const val CURSOR_WIDTH_EM = 0.55f
private const val CURSOR_HEIGHT_EM = 0.6f
