package net.cybercoretech.rewind.pages.widgets.retro

import android.content.Intent
import android.os.BatteryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BatteryStateOfTest {
    private fun intent(level: Int, scale: Int, status: Int) = Intent(Intent.ACTION_BATTERY_CHANGED)
        .putExtra(BatteryManager.EXTRA_LEVEL, level).putExtra(BatteryManager.EXTRA_SCALE, scale).putExtra(BatteryManager.EXTRA_STATUS, status)

    @Test fun fullCountsAsChargingAndLevelIsCapped() {
        assertEquals(BatteryState(50, true), batteryStateOf(intent(50, 100, BatteryManager.BATTERY_STATUS_FULL)))
        assertEquals(BatteryState(100, false), batteryStateOf(intent(120, 100, BatteryManager.BATTERY_STATUS_DISCHARGING)))
        assertNull(batteryStateOf(intent(-1, 100, BatteryManager.BATTERY_STATUS_CHARGING)))
    }
}
