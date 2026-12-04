package net.cybercoretech.rewind.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GlyphMatchTest {
    private val filter = linkedMapOf(
        ("a" to "A1") to "rw_glyph_x",
        ("a" to "A2") to "rw_glyph_y",
    )
    private val roles = mapOf("phone" to "b")

    @Test
    fun exactThenPackageThenRole() {
        assertEquals("y", matchGlyph("a", "A2", filter, roles))
        assertEquals("x", matchGlyph("a", "Zzz", filter, roles))
        assertEquals("phone", matchGlyph("b", "B", filter, roles))
        assertNull(matchGlyph("c", "C", filter, roles))
    }

    @Test
    fun matchDrawableKeepsTheFullNameAndSkipsRoles() {
        assertEquals("rw_glyph_y", matchDrawable("a", "A2", filter))
        assertEquals("rw_glyph_x", matchDrawable("a", "Other", filter))
        assertNull(matchDrawable("b", "B", filter))
    }

    @Test
    fun packageFallbackUsesFileOrderNotKeyOrder() {
        val ordered = linkedMapOf(("p" to "Z") to "first", ("p" to "A") to "second")
        assertEquals("first", matchDrawable("p", "Unlisted", ordered))
    }
}
