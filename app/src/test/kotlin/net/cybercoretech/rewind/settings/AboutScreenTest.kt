package net.cybercoretech.rewind.settings

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp")
class AboutScreenTest {
    @get:Rule val rule = createComposeRule()

    private val opened = mutableListOf<Intent>()
    private var closed = 0
    private var canOpen = true

    private fun show() = rule.setContent {
        AboutScreen(version = "0.2.0", open = { opened += it; canOpen }, onClose = { closed++ })
    }

    @Test fun showsTheVersion() {
        show()
        rule.onNodeWithText("Version 0.2.0").assertIsDisplayed()
    }

    @Test fun eachLinkOpensItsAddressInTheBrowser() {
        show()
        val expected = mapOf(
            "about-website" to "https://rewind-launcher.pages.dev/",
            "about-source" to "https://github.com/cybercoretech/rewind-launcher",
            "about-changelog" to "https://github.com/cybercoretech/rewind-launcher/blob/main/CHANGELOG.md",
            "about-issues" to "https://github.com/cybercoretech/rewind-launcher/issues",
            "about-privacy" to "https://github.com/cybercoretech/rewind-launcher/blob/main/PRIVACY.md",
            "about-fdroid" to "https://cybercoretech.github.io/fdroid/#app=net.cybercoretech.rewind",
        )
        expected.forEach { (tag, url) ->
            rule.onNodeWithTag(tag).performScrollTo().performClick()
            val intent = opened.last()
            assertEquals(tag, Intent.ACTION_VIEW, intent.action)
            assertEquals(tag, url, intent.dataString)
        }
        assertEquals(expected.size, opened.size)
    }

    @Test fun emailOpensTheMailApp() {
        show()
        rule.onNodeWithTag("about-email").performScrollTo().performClick()
        assertEquals(Intent.ACTION_SENDTO, opened.single().action)
        assertEquals("mailto:cybercore.sh@gmail.com", opened.single().dataString)
    }

    @Test fun aLinkNothingCanOpenSaysSo() {
        canOpen = false
        show()
        rule.onNodeWithTag("about-website").performScrollTo().performClick()
        rule.onNodeWithTag("about-error").assertIsDisplayed()
    }

    @Test fun aFontShowsItsBundledLicence() {
        show()
        rule.onNodeWithTag("about-font-vt323").performScrollTo().performClick()
        rule.onNodeWithTag("about-licence-text").assertExists()
        rule.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertExists()
    }

    @Test fun closeCloses() {
        show()
        rule.onNodeWithTag("about-close").performClick()
        assertEquals(1, closed)
    }
}
