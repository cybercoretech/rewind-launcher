package net.cybercoretech.rewind.theme.ui.icons

import java.io.File
import net.cybercoretech.rewind.model.REWIND_GLYPHS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every glyph kind has a drawing in both eras, the right size, in the era's palette, and not blank. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RetroArtTest {
    private val assets = File("src/main/assets/retro")

    @Test fun everyGlyphHasArtInBothEras() {
        for ((era, palette) in listOf(RetroEra.EIGHTIES to RETRO80_PALETTE, RetroEra.NINETIES to RETRO90_PALETTE)) {
            for (glyph in REWIND_GLYPHS) {
                val file = File(assets, "${era.dir}/$glyph.txt")
                assertTrue("missing $file", file.isFile)
                val grid = parseRetroGrid(file.readText(), palette)
                assertEquals("$file width", era.cells, grid.width)
                assertEquals("$file height", era.cells, grid.height)
                assertTrue("$file is blank", grid.pixels.count { it != 0 } > era.cells * era.cells / 10)
            }
        }
        assertEquals("no stray drawings", REWIND_GLYPHS.toSet() + "", (File(assets, "80s").list()!!.map { it.removeSuffix(".txt") } + "").toSet())
    }
}
