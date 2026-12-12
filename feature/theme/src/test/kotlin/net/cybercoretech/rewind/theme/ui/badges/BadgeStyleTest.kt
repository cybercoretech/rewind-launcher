package net.cybercoretech.rewind.theme.ui.badges

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File
import net.cybercoretech.rewind.model.BADGE_COLORS
import net.cybercoretech.rewind.model.BadgeContent
import net.cybercoretech.rewind.model.BadgeLook
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.RetroLook
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeStyleTest {
    private val packs: Map<String, ThemePack> =
        PackCatalog { path -> File("src/main/assets/$path").takeIf { it.exists() }?.readText() }.all().associateBy { it.id }

    private fun style(settings: BadgeSettings = BadgeSettings(), pack: String = "plain", count: Int = 7, reduced: Boolean = false) =
        resolveBadgeStyle(settings, packs.getValue(pack), count, reduced)

    private fun Color.rgb() = toArgb() and 0xFFFFFF

    @Test fun packLookFollowsEachPack() {
        assertEquals(10, packs.size)
        assertEquals(BadgeSkin.RED_PILL, style(pack = "plain").skin)
        assertEquals(BadgeSkin.TERMINAL, style(pack = "phosphor").skin)
        assertEquals(BadgeSkin.NEON, style(pack = "neon-grid").skin)
        assertEquals(BadgeSkin.BEVEL, style(pack = "beveled").skin)
        assertEquals(BadgeSkin.RED_PILL, style(pack = "memphis").skin)
        assertEquals(BadgeSkin.NEON, style(pack = "mall-rat").skin)
        assertEquals(BadgeSkin.RED_PILL, style(pack = "vhs").skin)
        assertEquals(BadgeSkin.RED_PILL, style(pack = "lcd-pocket").skin)
        assertEquals(BadgeSkin.NEON, style(pack = "arcade").skin)
        assertEquals(BadgeSkin.NEON, style(pack = "y2k-chrome").skin)
    }

    @Test fun aThirdPartyPackWithNoCluesGetsTheRedPill() {
        assertEquals(BadgeSkin.RED_PILL, resolveBadgeStyle(BadgeSettings(), BuiltInPacks.PLAIN.copy(id = "x"), 7, false).skin)
    }

    @Test fun heatColourFollowsTheCount() {
        val heat = BadgeSettings(look = BadgeLook.HEAT)
        assertEquals(0x3b82f6, style(heat, count = 5).fill.rgb())
        assertEquals(0xa855f7, style(heat, count = 20).fill.rgb())
        val hot = style(heat, count = 60)
        assertEquals(0xff3d7f, hot.fill.rgb())
        assertTrue(hot.pulse)
        assertFalse(style(heat, count = 20).pulse)
        assertFalse(style(heat, count = 60, reduced = true).pulse)
    }

    @Test fun customUsesTheChosenColour() {
        val s = style(BadgeSettings(look = BadgeLook.CUSTOM, customColor = "#39ff6a"))
        assertEquals(BadgeSkin.CUSTOM, s.skin)
        assertEquals(0x39ff6a, s.fill.rgb())
    }

    @Test fun retroPicksItsSkin() {
        assertEquals(BadgeSkin.LED, style(BadgeSettings(look = BadgeLook.RETRO, retro = RetroLook.LED)).skin)
        assertEquals(BadgeSkin.BRACKET, style(BadgeSettings(look = BadgeLook.RETRO, retro = RetroLook.BRACKET)).skin)
        assertEquals(BadgeSkin.PIXEL, style(BadgeSettings(look = BadgeLook.RETRO, retro = RetroLook.PIXEL)).skin)
    }

    @Test fun everyLookMeetsContrast() {
        val settings = buildList {
            add(BadgeSettings())
            listOf(1, 20, 60).forEach { _ -> add(BadgeSettings(look = BadgeLook.HEAT)) }
            BADGE_COLORS.forEach { add(BadgeSettings(look = BadgeLook.CUSTOM, customColor = it)) }
            RetroLook.entries.forEach { add(BadgeSettings(look = BadgeLook.RETRO, retro = it)) }
        }
        for (pack in packs.keys) for (s in settings) for (count in listOf(1, 20, 60)) {
            val st = style(s, pack, count)
            val ratio = Contrast.ratio(st.text.rgb(), st.fill.rgb())
            assertTrue("$pack ${st.skin} ${s.customColor} $count: $ratio", ratio >= 4.5)
        }
    }

    @Test fun descriptionsForScreenReaders() {
        assertEquals("Messages, 7 notifications", badgeDescription("Messages", 7, BadgeSettings().content))
        assertEquals("Messages, new notifications", badgeDescription("Messages", 1, BadgeSettings().content))
    }

    @Test fun oneNotificationIsSingular() {
        assertEquals("1 notification", badgeState(1, BadgeContent.NUMBER))
        assertEquals("Messages, 1 notification", badgeDescription("Messages", 1, BadgeContent.NUMBER))
    }
}
