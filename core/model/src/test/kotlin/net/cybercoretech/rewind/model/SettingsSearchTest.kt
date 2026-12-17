package net.cybercoretech.rewind.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {
    @Test fun emptyOrBlankMatchesNothing() {
        assertFalse(settingMatches("", listOf("Desktop grid")))
        assertFalse(settingMatches("   ", listOf("Desktop grid")))
    }

    @Test fun caseAndAccentsFold() {
        assertTrue(settingMatches("GRID", listOf("Desktop grid")))
        assertTrue(settingMatches("grid ", listOf("Desktop grid")))
        assertTrue(settingMatches("Grïd", listOf("Desktop grid")))
        assertTrue(settingMatches("cafe", listOf("Café mode")))
    }

    @Test fun everyWordMustAppear() {
        assertTrue(settingMatches("dock apps", listOf("Dock apps")))
        assertFalse(settingMatches("dock theme", listOf("Dock apps")))
        assertTrue(settingMatches("dock home", listOf("Dock apps", "Home screen")))
    }

    @Test fun matchesInsideWords() {
        assertTrue(settingMatches("lock", listOf("Layout lock")))
        assertTrue(settingMatches("ayou", listOf("Layout lock")))
    }
}
