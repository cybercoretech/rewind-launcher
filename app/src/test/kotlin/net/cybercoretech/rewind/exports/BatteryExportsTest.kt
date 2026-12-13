package net.cybercoretech.rewind.exports

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BatteryExportsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))

    @Test fun sameBatteryStateDoesNotRedraw() {
        val s = BatteryShown(76, low = false, charging = false)
        assertFalse(shouldRedraw(s, s))
    }

    @Test fun percentWarningOrChargingRedraws() {
        assertTrue(shouldRedraw(BatteryShown(76, false, false), BatteryShown(75, false, false)))
        assertTrue(shouldRedraw(BatteryShown(16, false, false), BatteryShown.of(15, false)))
        assertTrue(shouldRedraw(BatteryShown(76, false, false), BatteryShown(76, false, true)))
        assertTrue(shouldRedraw(null, BatteryShown(76, false, false)))
        assertTrue(BatteryShown.of(15, false).low)
        assertFalse(BatteryShown.of(16, false).low)
    }

    @Test fun tickRedrawsOnlyWhenWhatItShowsChanged() {
        val last = LastBattery(context)
        var redraws = 0
        batteryTick(last, BatteryShown.of(76, false)) { redraws++ }
        batteryTick(last, BatteryShown.of(76, false)) { redraws++ }
        batteryTick(last, BatteryShown.of(76, true)) { redraws++ }
        batteryTick(last, null) { redraws++ }
        assertEquals(2, redraws)
    }

    @Test fun refreshIsNonWakingEveryFifteenMinutes() {
        scheduleBatteryRefresh(context)
        val a = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC, a.type)
        assertEquals(AlarmManager.INTERVAL_FIFTEEN_MINUTES, a.interval)
        scheduleBatteryRefresh(context)
        assertEquals(1, alarms.scheduledAlarms.size)
        cancelBatteryRefresh(context)
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }
}
