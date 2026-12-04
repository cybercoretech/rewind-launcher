package net.cybercoretech.rewind.theme

import net.cybercoretech.rewind.model.RewindJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePackTest {
    @Test fun roundTripsAndRejectsUnknownKeys() {
        val text = RewindJson.encodeToString(ThemePack.serializer(), BuiltInPacks.PLAIN)
        assertEquals(BuiltInPacks.PLAIN, parsePack(text).getOrThrow())
        val extra = text.trimEnd().removeSuffix("}") + ""","sounds":{}}"""
        assertTrue(parsePack(extra).isFailure)
    }

    @Test fun enumsUseKebabNames() {
        val text = RewindJson.encodeToString(
            ThemePack.serializer(),
            BuiltInPacks.PLAIN.copy(
                fonts = PackFonts(PackFont.IBM_PLEX_MONO, PackFont.EXO2),
                surface = PackSurface(SurfaceEffect.HORIZON_GRID, PanelStyle.GLOW),
            ),
        )
        assertTrue(text.contains("\"ibm-plex-mono\""))
        assertTrue(text.contains("\"exo-2\""))
        assertTrue(text.contains("\"horizon-grid\""))
    }
}
