package net.cybercoretech.rewind.theme.ui

import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetTokensTest {
    @Test fun invalidPackGivesPlainTokens() {
        val bad = BuiltInPacks.PLAIN.copy(id = "Not Valid!", palette = BuiltInPacks.PLAIN.palette.copy(accent = "#ff0000"))
        assertEquals(BuiltInPacks.PLAIN.widgetTokens(), bad.widgetTokens())
    }

    @Test fun validPackGivesItsOwnTokens() {
        val red = BuiltInPacks.PLAIN.copy(id = "red", palette = BuiltInPacks.PLAIN.palette.copy(accent = "#ff4040"))
        assertNotEquals(BuiltInPacks.PLAIN.widgetTokens().accent, red.widgetTokens().accent)
    }
}
