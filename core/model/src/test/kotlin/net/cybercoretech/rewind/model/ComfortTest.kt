package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ComfortTest {
    private val base = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")

    @Test fun holdTimesMapToMillis() {
        assertEquals(350L, HoldTime.SHORT.timeoutMillis(500))
        assertEquals(500L, HoldTime.NORMAL.timeoutMillis(500))
        assertEquals(800L, HoldTime.LONG.timeoutMillis(500))
    }

    @Test fun wobbleScalesTheSystemSlop() {
        assertEquals(6f, Wobble.SMALL.slop(8f))
        assertEquals(8f, Wobble.NORMAL.slop(8f))
        assertEquals(16f, Wobble.BIG.slop(8f))
    }

    @Test fun largeTouchRaisesTheMinimumTo56() {
        assertEquals(48, ComfortSettings().minTouchDp)
        assertEquals(56, ComfortSettings(largeTouch = true).minTouchDp)
    }

    @Test fun anOldConfigLoadsWithTodaysComfort() {
        val text = RewindJson.encodeToString(RewindConfig.serializer(), base)
        assertFalse(text.contains("comfort"))
        assertEquals(ComfortSettings(), RewindJson.decodeFromString(RewindConfig.serializer(), text).comfort)
    }

    @Test fun aDefaultConfigWritesNoComfortKey() {
        assertFalse(RewindJson.encodeToString(RewindConfig.serializer(), base).contains("\"comfort\""))
    }

    @Test fun comfortRoundTrips() {
        val c = base.copy(comfort = ComfortSettings(HoldTime.LONG, Wobble.BIG, largeTouch = true))
        val text = RewindJson.encodeToString(RewindConfig.serializer(), c)
        assertEquals(c.comfort, RewindJson.decodeFromString(RewindConfig.serializer(), text).comfort)
    }

    @Test fun longIsNeverShorterAndShortNeverLongerThanThePhone() {
        assertEquals(1000L, HoldTime.LONG.timeoutMillis(1000))
        assertEquals(1500L, HoldTime.LONG.timeoutMillis(1500))
        assertEquals(300L, HoldTime.SHORT.timeoutMillis(300))
    }
}
