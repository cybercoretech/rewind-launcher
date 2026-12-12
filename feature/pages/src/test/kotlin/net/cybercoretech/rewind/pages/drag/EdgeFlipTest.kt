package net.cybercoretech.rewind.pages.drag

import org.junit.Assert.assertEquals
import org.junit.Test

class EdgeFlipTest {
    private val w = 360f
    private fun timer() = EdgeFlipTimer(edgePx = 32f)
    private fun EdgeFlipTimer.at(x: Float, t: Long, back: Boolean = true, fwd: Boolean = true) = update(x, w, t, back, fwd)

    @Test fun firesAfterHoldInRightZone() {
        val e = timer()
        assertEquals(0, e.at(350f, 0))
        assertEquals(0, e.at(350f, 599))
        assertEquals(1, e.at(350f, 600))
    }

    @Test fun leftZoneFlipsBack() {
        val e = timer()
        assertEquals(0, e.at(10f, 0))
        assertEquals(-1, e.at(10f, 600))
    }

    @Test fun middleNeverFlips() {
        val e = timer()
        assertEquals(0, e.at(180f, 0))
        assertEquals(0, e.at(180f, 5000))
    }

    @Test fun leavingZoneResetsHold() {
        val e = timer()
        assertEquals(0, e.at(350f, 0))
        assertEquals(0, e.at(200f, 300))
        assertEquals(0, e.at(350f, 400))
        assertEquals(0, e.at(350f, 999))
        assertEquals(1, e.at(350f, 1000))
    }

    @Test fun keepsFlippingWhileHeld() {
        val e = timer()
        e.at(350f, 0)
        assertEquals(1, e.at(350f, 600))
        assertEquals(0, e.at(350f, 900))
        assertEquals(1, e.at(350f, 1200))
    }

    @Test fun noFlipPastEndsWithoutWrap() {
        val e = timer()
        e.at(350f, 0, fwd = false)
        assertEquals(0, e.at(350f, 600, fwd = false))
        assertEquals(0, e.at(350f, 5000, fwd = false))
        val b = timer()
        b.at(5f, 0, back = false)
        assertEquals(0, b.at(5f, 5000, back = false))
    }

    @Test fun resetForgetsTheHold() {
        val e = timer()
        e.at(350f, 0)
        e.reset()
        assertEquals(0, e.at(350f, 600))
        assertEquals(1, e.at(350f, 1200))
    }
}
