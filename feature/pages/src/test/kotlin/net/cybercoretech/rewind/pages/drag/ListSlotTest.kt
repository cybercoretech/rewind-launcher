package net.cybercoretech.rewind.pages.drag

import org.junit.Assert.assertEquals
import org.junit.Test

class ListSlotTest {
    private val rows = listOf(0f..100f, 100f..200f, 200f..300f)

    @Test fun topHalfIsBeforeBottomHalfIsAfter() {
        assertEquals(0, slotAt(10f, rows))
        assertEquals(1, slotAt(60f, rows))
        assertEquals(1, slotAt(150f, rows))
        assertEquals(2, slotAt(160f, rows))
    }

    @Test fun outsideTheRowsClamps() {
        assertEquals(3, slotAt(999f, rows))
        assertEquals(0, slotAt(-5f, rows))
        assertEquals(0, slotAt(50f, emptyList()))
    }
}
