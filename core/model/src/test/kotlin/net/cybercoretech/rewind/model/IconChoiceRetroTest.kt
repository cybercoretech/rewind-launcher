package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconChoiceRetroTest {
    private val a = AppKey("com.a", "Main", 0)
    private val cfg = RewindConfig(pages = listOf(Page("l", ListContent(listOf(a)))), homePageId = "l")

    @Test fun retroChoicesRoundTrip() {
        assertEquals("retro80", IconChoice.Retro80.encode())
        assertEquals("retro90", IconChoice.Retro90.encode())
        assertEquals(IconChoice.Retro80, IconChoice.parse("retro80"))
        assertEquals(IconChoice.Retro90, IconChoice.parse("retro90"))
        assertNull(cfg.copy(iconChoice = "retro90").validationError())
    }

    @Test fun existingChoicesStillParse() {
        assertEquals(IconChoice.Rewind, IconChoice.parse("rewind"))
        assertEquals(IconChoice.System, IconChoice.parse("system"))
        assertEquals(IconChoice.External("com.p"), IconChoice.parse("pack:com.p"))
        assertNull(IconChoice.parse("retro70"))
    }

    @Test fun retroOverridesNeedAGlyphName() {
        assertNull(cfg.setIconOverride(IconOverride(a, ICON_RETRO80, "phone")).validationError())
        assertEquals(
            "icon override for 'com.a' glyph 'rocket' is not a Rewind glyph",
            cfg.copy(iconOverrides = listOf(IconOverride(a, ICON_RETRO90, "rocket"))).validationError(),
        )
        assertEquals("icon override for 'com.a' needs a name", cfg.copy(iconOverrides = listOf(IconOverride(a, ICON_RETRO80))).validationError())
    }
}
