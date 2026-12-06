package net.cybercoretech.rewind.icons

import net.cybercoretech.rewind.catalog.AppCategory
import net.cybercoretech.rewind.model.REWIND_GLYPHS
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

    private val none = emptyMap<Pair<String, String>, String>()

    @Test fun listBeatsRoles() {
        val f = linkedMapOf(("com.x" to "M") to "rw_glyph_notes")
        assertEquals("notes", matchGlyph("com.x", "M", f, mapOf("gallery" to "com.x"), mapOf("gallery" to setOf("com.x")), AppCategory.MAPS))
    }

    @Test fun defaultRoleBeatsAnyRole() {
        assertEquals("phone", matchGlyph("com.d", "M", none, mapOf("phone" to "com.d"), linkedMapOf("messages" to setOf("com.d")), null))
    }

    @Test fun anyRoleCoversNonDefaults() {
        assertEquals("gallery", matchGlyph("com.b", "M", none, mapOf("gallery" to "com.a"), mapOf("gallery" to setOf("com.a", "com.b")), null))
    }

    @Test fun anyRoleUsesRoleOrder() {
        val any = linkedMapOf("phone" to setOf("com.v"), "messages" to setOf("com.v"))
        assertEquals("phone", matchGlyph("com.v", "M", none, emptyMap(), any, null))
    }

    @Test fun categoryIsLast() {
        assertEquals("maps", matchGlyph("com.c", "M", none, emptyMap(), emptyMap(), AppCategory.MAPS))
        assertEquals(if ("games" in REWIND_GLYPHS) "games" else null, categoryGlyph(AppCategory.GAME))
        assertNull(categoryGlyph(AppCategory.PRODUCTIVITY))
        assertNull(categoryGlyph(null))
        assertNull(matchGlyph("com.c", "M", none, emptyMap(), emptyMap(), AppCategory.UNDEFINED))
    }

    @Test fun oldOverloadUnchanged() {
        assertEquals("y", matchGlyph("a", "A2", filter, roles))
        assertEquals("phone", matchGlyph("b", "B", filter, roles))
        assertEquals("y", matchGlyph("a", "A2", filter, roles, emptyMap(), null))
        assertEquals("phone", matchGlyph("b", "B", filter, roles, emptyMap(), null))
    }
}
