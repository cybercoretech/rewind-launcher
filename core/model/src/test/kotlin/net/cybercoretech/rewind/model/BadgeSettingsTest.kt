package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeSettingsTest {
    @Test fun dotNeverHasText() {
        assertNull(badgeText(1, BadgeContent.DOT))
        assertNull(badgeText(42, BadgeContent.DOT))
    }

    @Test fun numberShowsTheCountAndCapsAt99Plus() {
        assertEquals("1", badgeText(1, BadgeContent.NUMBER))
        assertEquals("99", badgeText(99, BadgeContent.NUMBER))
        assertEquals("99+", badgeText(100, BadgeContent.NUMBER))
    }

    @Test fun growsIsADotAtOneAndANumberFromTwo() {
        assertNull(badgeText(1, BadgeContent.GROWS))
        assertEquals("2", badgeText(2, BadgeContent.GROWS))
        assertEquals("99+", badgeText(128, BadgeContent.GROWS))
    }

    @Test fun heatLevels() {
        assertEquals(1, heatLevel(1))
        assertEquals(1, heatLevel(9))
        assertEquals(2, heatLevel(10))
        assertEquals(2, heatLevel(49))
        assertEquals(3, heatLevel(50))
    }

    @Test fun hexColours() {
        assertTrue(isHexColor("#ff4fb8"))
        assertTrue(isHexColor("#FF4FB8"))
        assertFalse(isHexColor("ff4fb8"))
        assertFalse(isHexColor("#ff4fb"))
        assertFalse(isHexColor("#gg0000"))
    }

    @Test fun theDefaultsMatchTheDesign() {
        val d = BadgeSettings()
        assertEquals(true, d.enabled)
        assertEquals(BadgeContent.GROWS, d.content)
        assertEquals(BadgeLook.PACK, d.look)
        assertEquals("#ff4fb8", d.customColor)
        assertEquals(BadgeShape.CIRCLE, d.customShape)
        assertEquals(RetroLook.LED, d.retro)
        assertEquals(BadgeType.BUBBLE, d.type)
        assertEquals(BadgeSize.MEDIUM, d.size)
        assertEquals(Corner.TOP_RIGHT, d.corner)
        assertEquals(listOf("#ff4fb8", "#5ee0ff", "#9b5cff", "#39ff6a", "#ffcc00", "#ff3b30", "#ffffff"), BADGE_COLORS)
    }
}
