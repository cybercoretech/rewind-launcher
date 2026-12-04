package net.cybercoretech.rewind.pages.reorder

import org.junit.Assert.assertEquals
import org.junit.Test

class ReorderStateTest {
    private fun state(vararg heights: Float, from: Int = 0): ReorderState = ReorderState().also { s ->
        heights.forEachIndexed { i, h -> s.report(i, h) }
        s.begin(from, heights[from], heights.size)
    }

    @Test fun equalRowsRoundHalfUp() {
        val s = state(100f, 100f, 100f, 100f)
        s.dragBy(160f)
        assertEquals(2, s.target())
    }

    @Test fun dragOverATallRowLandsOnTheRowUnderTheFinger() {
        // rows: 100, 100, 160 (tall), 100. Finger moved 250 px: past row 1 (100), then 150 left, which covers row 2's half (80).
        val s = state(100f, 100f, 160f, 100f)
        s.dragBy(250f)
        assertEquals(2, s.target())
        // 170 px: 70 left after row 1, under half of row 2 (80), so it stays on row 1.
        val t = state(100f, 100f, 160f, 100f)
        t.dragBy(170f)
        assertEquals(1, t.target())
    }

    @Test fun upwardDragWalksTheRowsAbove() {
        val s = state(100f, 160f, 100f, 100f, from = 3)
        s.dragBy(-180f) // row 2 (100), then 80 left >= 160/2 -> row 1
        assertEquals(1, s.target())
    }

    @Test fun offsetsShiftByTheDraggedRowsExtent() {
        val s = state(100f, 100f, 160f, 100f)
        s.dragBy(250f)
        assertEquals(-100f, s.offsetFor(1), 0.001f)
        assertEquals(-100f, s.offsetFor(2), 0.001f)
        assertEquals(0f, s.offsetFor(3), 0.001f)
    }
}
