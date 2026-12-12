package net.cybercoretech.rewind.theme.ui

import java.io.File
import net.cybercoretech.rewind.theme.PackFont
import net.cybercoretech.rewind.theme.parsePack
import net.cybercoretech.rewind.theme.PATTERN_ALPHA
import net.cybercoretech.rewind.theme.patternLayer
import net.cybercoretech.rewind.theme.scrimAlpha
import net.cybercoretech.rewind.theme.validationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackAssetsTest {
    private val packsDir = File("src/main/assets/packs")
    private val fontDir = File("src/main/res/font")
    private val expectedScrim = mapOf(
        "phosphor" to 0.74f, "neon-grid" to 0.71f, "beveled" to 0.82f, "memphis" to 0.67f, "mall-rat" to 0.68f,
        "vhs" to 0.66f, "lcd-pocket" to 0.71f, "arcade" to 0.64f,
        "y2k-chrome" to 0.67f,
    )

    @Test
    fun everyBundledPackParsesAndValidates() {
        val dirs = packsDir.listFiles { f -> f.isDirectory }.orEmpty().map { it.name }.sorted()
        assertEquals(expectedScrim.keys.sorted(), dirs)
        for (dir in dirs) {
            val pack = parsePack(File(packsDir, "$dir/pack.json").readText()).getOrThrow()
            assertNull("$dir: ${pack.validationError()}", pack.validationError())
            assertEquals(dir, pack.id)
            assertEquals(dir, expectedScrim.getValue(dir), pack.scrimAlpha(), 0.0001f)
        }
    }

    @Test
    fun everyPackFontHasAFile() {
        val files = mapOf(
            PackFont.VT323 to "vt323.ttf",
            PackFont.IBM_PLEX_MONO to "ibm_plex_mono_regular.ttf",
            PackFont.ORBITRON to "orbitron.ttf",
            PackFont.EXO2 to "exo2.ttf",
            PackFont.SILKSCREEN to "silkscreen.ttf",
        )
        for (font in PackFont.entries.filter { it != PackFont.SYSTEM }) {
            val name = files[font]
            assertNotNull("no file mapped for $font", name)
            assertTrue("missing $name", File(fontDir, name!!).isFile)
        }
        assertTrue(File(fontDir, "ibm_plex_mono_bold.ttf").isFile)
    }

    @Test
    fun assetsMdListsEveryFont() {
        val md = File("../../ASSETS.md").readText()
        val ttfs = fontDir.listFiles { f -> f.extension == "ttf" }.orEmpty().map { it.name }
        assertTrue(ttfs.isNotEmpty())
        for (ttf in ttfs) assertTrue("ASSETS.md missing $ttf", md.contains(ttf))
    }

    /** Batch 1: the pattern themes must actually show their pattern, not have it computed away to nothing. */
    @Test
    fun patternPacksShowTheirPattern() {
        for (dir in listOf("memphis", "mall-rat", "vhs", "lcd-pocket", "arcade", "y2k-chrome")) {
            val pack = parsePack(File(packsDir, "$dir/pack.json").readText()).getOrThrow()
            val layer = pack.patternLayer()
            assertTrue("$dir pattern $layer", layer.alpha >= PATTERN_ALPHA)
        }
    }
}
