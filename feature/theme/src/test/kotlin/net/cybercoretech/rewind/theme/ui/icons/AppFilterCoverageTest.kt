package net.cybercoretech.rewind.theme.ui.icons

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.apps.icons.AppFilterParser
import net.cybercoretech.rewind.icons.matchGlyph
import net.cybercoretech.rewind.model.REWIND_GLYPHS
import net.cybercoretech.rewind.theme.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Rewind's app list: only known glyphs, one glyph per package, broad coverage, and well-known apps land right. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppFilterCoverageTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val filter by lazy { ctx.resources.getXml(R.xml.rewind_appfilter).use { AppFilterParser.parse(it) } }

    @Test fun everyEntryIsAKnownGlyph() {
        for ((component, drawable) in filter) {
            assertTrue("$component → $drawable", drawable.startsWith("rw_glyph_") && drawable.removePrefix("rw_glyph_") in REWIND_GLYPHS)
        }
    }

    @Test fun noPackageMapsToTwoGlyphs() {
        val byPackage = filter.entries.groupBy({ it.key.first }, { it.value }).mapValues { it.value.toSet() }
        val split = byPackage.filterValues { it.size > 1 }
        assertTrue("packages with two glyphs: $split", split.isEmpty())
    }

    @Test fun coversAtLeast400Packages() {
        val packages = filter.keys.map { it.first }.toSet()
        assertTrue("only ${packages.size} packages", packages.size >= 400)
    }

    @Test fun wellKnownAppsMatch() {
        val expected = mapOf(
            "com.google.android.apps.photosgo" to "gallery", "com.android.chrome" to "browser", "com.openai.chatgpt" to "ai",
            "com.anthropic.claude" to "ai", "com.termux" to "terminal", "com.x8bit.bitwarden" to "passwords",
            "com.spotify.music" to "music", "com.reddit.frontpage" to "forum", "org.thoughtcrime.securesms" to "private_chat",
            "com.google.android.youtube" to "video", "com.dropbox.android" to "cloud", "com.paypal.android.p2pmobile" to "money",
            "app.buymeacoffee" to "coffee", "com.samsung.sree" to "heart", "com.churan.shizako" to "terminal",
            "gov.or.oregonone" to "id",
        )
        for ((pkg, glyph) in expected) assertEquals(pkg, glyph, matchGlyph(pkg, "$pkg.Unlisted", filter, emptyMap()))
    }
}
