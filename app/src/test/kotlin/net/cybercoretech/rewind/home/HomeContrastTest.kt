package net.cybercoretech.rewind.home

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import java.io.File
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.ui.rewindColorScheme
import net.cybercoretech.rewind.theme.scrimAlpha
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.validationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Spec 6.4: every pack keeps body text legible over the worst-case wallpaper. The pack validation owns the
 * 4.5:1 / 3:1 rules; the scrim is the lowest alpha that satisfies them, never below M1's 0.60 floor (R15).
 */
class HomeContrastTest {
    private val catalog = PackCatalog { path -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }

    @Test fun everyPackIsValidWithAScrimAtOrAboveTheFloor() {
        val packs = catalog.all()
        assertEquals(listOf("plain", "phosphor", "neon-grid", "beveled", "memphis", "mall-rat", "vhs", "lcd-pocket", "arcade", "y2k-chrome"), packs.map { it.id })
        for (pack in packs) {
            assertNull("${pack.id}: ${pack.validationError()}", pack.validationError())
            assertTrue("${pack.id} scrim ${pack.scrimAlpha()}", pack.scrimAlpha() >= 0.6f)
        }
    }

    @Test fun controlColoursReachThreeToOneOnTheSurface() {
        for (pack in catalog.all()) {
            val scheme = rewindColorScheme(pack)
            val surface = scheme.surface.toArgb() and 0xFFFFFF
            fun over(c: androidx.compose.ui.graphics.Color) = c.compositeOver(scheme.surface).toArgb() and 0xFFFFFF
            for ((name, colour) in listOf("primary" to scheme.primary, "outline" to scheme.outline, "onSurfaceVariant" to scheme.onSurfaceVariant)) {
                val ratio = Contrast.ratio(over(colour), surface)
                assertTrue("${pack.id} $name $ratio", ratio >= 3.0)
            }
        }
    }
}
