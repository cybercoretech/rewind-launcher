package net.cybercoretech.rewind.pages.list

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.delay

/** Milliseconds from [now] to the start of the next minute (at least 1, so a loop never spins). */
internal fun millisToNextMinute(now: ZonedDateTime): Long =
    ChronoUnit.MILLIS.between(now, now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)).coerceAtLeast(1)

/**
 * Time and date at the top of the list page, in the device locale. Reads [clock] again at every minute change;
 * tests pass a fixed clock so they never depend on the real time.
 */
@Composable
fun ListHeader(clock: () -> ZonedDateTime, modifier: Modifier = Modifier, locale: Locale = Locale.getDefault()) {
    var now by remember { mutableStateOf(clock()) }
    LaunchedEffect(clock) {
        while (true) {
            now = clock()
            delay(millisToNextMinute(now))
        }
    }
    val timeFormat = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd"), locale)
    }
    Column(modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(now.format(timeFormat), color = Color.White, fontSize = 48.sp, modifier = Modifier.testTag("header-time"))
        Text(now.format(dateFormat), color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp, modifier = Modifier.testTag("header-date"))
    }
}
