// Vendored from Ghostdeck 34bb178:app/src/test/kotlin/net/cybercoretech/ghostdeck/icons/AppFilterParserTest.kt
// Adapted: package renamed; the map is keyed by (package, class) pairs instead of ComponentName; also asserts that a
// malformed component never produces an entry and that file order is kept.
package net.cybercoretech.rewind.apps.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParserFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppFilterParserTest {
    private fun parse(xml: String): Map<Pair<String, String>, String> {
        val p = XmlPullParserFactory.newInstance().newPullParser()
        p.setInput(xml.reader())
        return AppFilterParser.parse(p)
    }

    private fun fixture(): Map<Pair<String, String>, String> =
        parse(javaClass.classLoader!!.getResourceAsStream("appfilter.xml")!!.bufferedReader().readText())

    @Test fun parsesComponentInfoEntries() {
        val map = fixture()
        assertEquals("a_icon", map["com.a" to "com.a.Main"])
        assertEquals("b_icon", map["com.b" to "com.b.Short"])
    }

    @Test fun skipsMalformedEntries() {
        val map = fixture()
        assertEquals(setOf("com.a", "com.b", "com.d"), map.keys.map { it.first }.toSet())
        assertNull(map["com.c" to "com.c.Main"])
        assertNull(map["com.c" to "com.c.Other"])
        assertFalse(map.values.any { it == "no_slash" || it == "drawer_icon" || it == "no_component" })
    }

    @Test fun lastDuplicateWins() {
        assertEquals("d_last", fixture()["com.d" to "com.d.Main"])
    }

    @Test fun keepsFileOrder() {
        assertEquals(listOf("com.a", "com.b", "com.d"), fixture().keys.map { it.first })
    }
}
