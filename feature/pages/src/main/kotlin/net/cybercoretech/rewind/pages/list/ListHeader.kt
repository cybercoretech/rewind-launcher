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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import net.cybercoretech.rewind.pages.HomeSecondaryTextAlpha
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
 */
@Composable
fun ListHeader(
    clock: () -> ZonedDateTime,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
    is24Hour: Boolean? = null,
) {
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
    Column(modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(now.format(timeFormat), color = Color.White, fontSize = 48.sp, style = homeShadow(), modifier = Modifier.testTag("header-time"))
        Text(now.format(dateFormat), color = Color.White.copy(alpha = HomeSecondaryTextAlpha), fontSize = 16.sp, style = homeShadow(), modifier = Modifier.testTag("header-date"))
    }
}
