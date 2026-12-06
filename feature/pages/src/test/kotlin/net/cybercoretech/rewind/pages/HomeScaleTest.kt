package net.cybercoretech.rewind.pages

import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.pages.grid.gridIconSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScaleTest {
    @Test fun mIsTodaysSize() {
        // Today's rule: min(w * 0.6, h * 0.6, 56 dp).
        assertEquals(43.2f, gridIconSize(72.dp, 72.dp, 1f).value, 0.01f)
        assertEquals(24f, gridIconSize(40.dp, 60.dp, 1f).value, 0.01f)
        assertEquals(56f, gridIconSize(120.dp, 120.dp, 1f).value, 0.01f)
    }

    @Test fun gridIconSizeScales() {
        assertEquals(49.68f, gridIconSize(72.dp, 72.dp, 1.15f).value, 0.01f)
        assertTrue(gridIconSize(200.dp, 200.dp, 1.3f).value <= 56f * 1.3f + 0.01f)
    }

    @Test fun xlIconsFitADenseGrid() {
        assertTrue(gridIconSize(40.dp, 36.dp, 1.3f).value <= 0.8f * 36f + 0.01f)
    }
}
