package net.cybercoretech.rewind.theme.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.ComfortSettings
import net.cybercoretech.rewind.model.HoldTime
import net.cybercoretech.rewind.model.Wobble
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComfortProviderTest {
    @get:Rule val rule = createComposeRule()

    private class Seen(var platformTimeout: Long = 0, var platformSlop: Float = 0f, var timeout: Long = 0, var slop: Float = 0f, var target: Dp = 0.dp, var minimum: Dp = 0.dp)

    @OptIn(ExperimentalMaterial3Api::class)
    private fun read(comfort: ComfortSettings): Seen {
        val seen = Seen()
        rule.setContent {
            seen.platformTimeout = LocalViewConfiguration.current.longPressTimeoutMillis
            seen.platformSlop = LocalViewConfiguration.current.touchSlop
            ComfortProvider(comfort) {
                seen.timeout = LocalViewConfiguration.current.longPressTimeoutMillis
                seen.slop = LocalViewConfiguration.current.touchSlop
                seen.target = comfortTarget
                seen.minimum = LocalMinimumInteractiveComponentSize.current
            }
        }
        rule.waitForIdle()
        return seen
    }

    @Test fun normalComfortKeepsThePlatformValues() {
        val s = read(ComfortSettings())
        assertEquals(s.platformTimeout, s.timeout)
        assertEquals(s.platformSlop, s.slop)
        assertEquals(48.dp, s.target)
    }

    @Test fun longHoldIs800msAndBigWobbleDoublesSlop() {
        val s = read(ComfortSettings(holdTime = HoldTime.LONG, wobble = Wobble.BIG))
        assertEquals(800L, s.timeout)
        assertEquals(s.platformSlop * 2, s.slop)
    }

    @Test fun largeTouchSetsBothTargetsTo56() {
        val s = read(ComfortSettings(largeTouch = true))
        assertEquals(56.dp, s.target)
        assertEquals(56.dp, s.minimum)
    }
}
