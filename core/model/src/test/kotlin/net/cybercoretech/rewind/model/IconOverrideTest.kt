package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IconOverrideTest {
    private val a = AppKey("com.a", "Main", 0)
    private val b = AppKey("com.b", "Main", 0)
    private val cfg = RewindConfig(pages = listOf(Page("l", ListContent(listOf(a)))), homePageId = "l")

    private fun roundTrip(c: RewindConfig) =
        RewindJson.decodeFromString(RewindConfig.serializer(), RewindJson.encodeToString(RewindConfig.serializer(), c))

    @Test fun emptyOverridesSaveAsBefore() {
        val json = RewindJson.encodeToString(RewindConfig.serializer(), cfg)
        assertFalse(json, json.contains("iconOverrides"))
        assertEquals(cfg, roundTrip(cfg))
    }

    @Test fun overridesRoundTrip() {
        val c = cfg.setIconOverride(IconOverride(a, "com.pack", "brave_browser")).setIconOverride(IconOverride(b, ICON_OWN))
        assertEquals(c, roundTrip(c))
        assertNull(c.validationError())
    }

    @Test fun setReplacesAndResetRemoves() {
        val c = cfg.setIconOverride(IconOverride(a, ICON_REWIND, "phone")).setIconOverride(IconOverride(a, ICON_REWIND, "camera"))
        assertEquals(listOf(IconOverride(a, ICON_REWIND, "camera")), c.iconOverrides)
        assertEquals(IconOverride(a, ICON_REWIND, "camera"), c.iconOverrideFor(a))
        val reset = c.resetIcon(a)
        assertTrue(reset.iconOverrides.isEmpty())
        assertNull(reset.iconOverrideFor(a))
        assertSame(reset, reset.resetIcon(a))
    }

    @Test fun badOverridesAreErrors() {
        val twice = cfg.copy(iconOverrides = listOf(IconOverride(a, ICON_OWN), IconOverride(a, ICON_OWN)))
        assertEquals("icon override for 'com.a' is listed twice", twice.validationError())
        assertEquals("icon override for 'com.a' needs a name", cfg.copy(iconOverrides = listOf(IconOverride(a, "com.pack"))).validationError())
        assertEquals(
            "icon override for 'com.a' glyph 'rocket' is not a Rewind glyph",
            cfg.copy(iconOverrides = listOf(IconOverride(a, ICON_REWIND, "rocket"))).validationError(),
        )
    }

    @Test fun overrideForAMissingAppIsKept() {
        val gone = AppKey("com.gone", "Main", 0)
        assertNull(cfg.setIconOverride(IconOverride(gone, ICON_REWIND, "music")).validationError())
    }

    @Test fun glyphsComeFromGroupsWithoutRepeats() {
        assertEquals(REWIND_GLYPH_GROUPS.flatMap { it.glyphs }, REWIND_GLYPHS)
        assertEquals(REWIND_GLYPHS.size, REWIND_GLYPHS.toSet().size)
        val name = Regex("[a-z][a-z_]*")
        REWIND_GLYPHS.forEach { assert(name.matches(it)) { it } }
        assertEquals(
            listOf("people", "office", "ai", "safety", "dev", "automation", "media", "money", "tools", "creative", "life"),
            REWIND_GLYPH_GROUPS.map { it.id },
        )
    }
}
