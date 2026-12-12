package net.cybercoretech.rewind.theme

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.RewindJson
import net.cybercoretech.rewind.model.validationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomThemesTest {
    private val cfg = RewindConfig(
        pages = listOf(Page("g", GridContent(5, 6, listOf(AppItem("i", Cell(0, 0), AppKey("com.c", "Main", 0)))))),
        homePageId = "g",
        onboarded = true,
    )
    private val plain = BuiltInPacks.PLAIN
    private val unreadable = plain.copy(id = "my-0000000b", palette = plain.palette.copy(text = plain.palette.background))

    private fun encode(c: RewindConfig) = RewindJson.encodeToString(RewindConfig.serializer(), c)
    private fun decode(s: String) = RewindJson.decodeFromString(RewindConfig.serializer(), s)
    private fun raw(p: ThemePack, basedOn: String = "plain") =
        RewindJson.encodeToJsonElement(CustomPack.serializer(), CustomPack(p, basedOn))
    private fun withRaw(vararg entries: kotlinx.serialization.json.JsonElement) = cfg.copy(customPacks = entries.toList())
    private fun rawEdited(p: ThemePack, edit: (MutableMap<String, kotlinx.serialization.json.JsonElement>) -> Unit): JsonObject {
        val outer = raw(p).jsonObject.toMutableMap()
        val pack = outer.getValue("pack").jsonObject.toMutableMap().also(edit)
        outer["pack"] = JsonObject(pack)
        return JsonObject(outer)
    }

    @Test fun oldConfigStaysByteIdentical() {
        val text = encode(cfg)
        assertFalse("customPacks" in text)
        assertEquals(text, encode(decode(text)))
    }

    @Test fun duplicateAddsCopyNamedAndBasedOn() {
        val out = cfg.duplicateTheme(plain, "my-1a2b3c4d", "Plain copy")!!
        val entry = out.customEntries().single() as CustomEntry.Usable
        assertEquals("Plain copy", entry.custom.pack.name)
        assertEquals("my-1a2b3c4d", entry.custom.pack.id)
        assertEquals("plain", entry.custom.basedOn)
    }

    @Test fun newIdsAreValidAndUnique() {
        var n = 0
        val id = newCustomThemeId(setOf("my-00000000")) { n++ }
        assertTrue(Regex("my-[0-9a-f]{8}").matches(id))
        assertEquals("my-00000001", id)
    }

    @Test fun duplicateRefusedAtLimit() {
        var c = cfg
        repeat(CUSTOM_THEME_LIMIT) { c = c.duplicateTheme(plain, "my-%08x".format(it), "P $it")!! }
        assertNull(c.duplicateTheme(plain, "my-ffffffff", "One more"))
    }

    @Test fun saveReplacesAndUses() {
        val c = cfg.duplicateTheme(plain, "my-1a2b3c4d", "Plain copy")!!
        val edited = plain.copy(id = "my-1a2b3c4d", name = "Night", palette = plain.palette.copy(accent = "#22e6ff"))
        val out = c.saveTheme(edited)
        assertEquals("my-1a2b3c4d", out.packId)
        assertEquals(1, out.customPacks.size)
        val e = out.customEntries().single() as CustomEntry.Usable
        assertEquals(edited, e.custom.pack)
        assertEquals("plain", e.custom.basedOn)
    }

    @Test fun saveOfNewCopyAppends() {
        val out = cfg.saveTheme(plain.copy(id = "my-1a2b3c4d", name = "New"), basedOn = "plain")
        assertEquals(1, out.customPacks.size)
        assertEquals("my-1a2b3c4d", out.packId)
    }

    @Test fun renameTrimsAndRefusesBlank() {
        val c = cfg.duplicateTheme(plain, "my-1a2b3c4d", "Plain copy")!!
        val long = "  " + "x".repeat(58) + "🙂" + "  "
        val out = c.renameTheme("my-1a2b3c4d", long)!!
        assertEquals(32, (out.customEntries().single() as CustomEntry.Usable).custom.pack.name.length)
        assertNull(c.renameTheme("my-1a2b3c4d", "   "))
    }

    @Test fun deleteInUseFallsBackToBasedOnThenPlain() {
        val a = cfg.duplicateTheme(BuiltInPacks.PLAIN.copy(id = "neon-grid", name = "Neon Grid"), "my-0000000a", "Neon copy")!!
            .let { it.copy(packId = "my-0000000a") }
        assertEquals("neon-grid", a.deleteTheme("my-0000000a").packId)
        val b = a.copy(customPacks = listOf(raw(plain.copy(id = "my-0000000a"), basedOn = "my-gone0000")))
        assertEquals("plain", b.deleteTheme("my-0000000a").packId)
        val notInUse = a.copy(packId = "phosphor")
        assertEquals("phosphor", notInUse.deleteTheme("my-0000000a").packId)
        assertTrue(a.deleteTheme("my-0000000a").customPacks.isEmpty())
    }

    @Test fun needsFixingEntryLoadsAndSurvivesSave() {
        val c = withRaw(raw(unreadable))
        val e = c.customEntries().single()
        assertTrue(e is CustomEntry.NeedsFixing)
        val text = encode(c)
        assertEquals(text, encode(decode(text)))
        assertNull(c.validationError())
        assertNull(c.usableCustomPack("my-0000000b"))
    }

    @Test fun unreadableEntriesLoad() {
        val good = plain.copy(id = "my-0000000c")
        val unknownField = rawEdited(good) { it["sparkle"] = JsonPrimitive(true) }
        val unknownFont = rawEdited(good) { it["fonts"] = JsonObject(mapOf("display" to JsonPrimitive("comic-sans"), "body" to JsonPrimitive("system"))) }
        val schema2 = rawEdited(good) { it["schema"] = JsonPrimitive(2) }
        val c = withRaw(unknownField, unknownFont, schema2)
        val text = encode(c)
        val back = decode(text)
        assertNull(back.validationError())
        back.customEntries().forEach { assertTrue(it.toString(), it is CustomEntry.Unreadable) }
        assertEquals(text, encode(back))
    }

    @Test fun duplicateIdsSecondNeedsFixing() {
        val p = plain.copy(id = "my-0000000d")
        val entries = withRaw(raw(p), raw(p.copy(name = "Twin")), raw(plain.copy(id = "neon-grid"))).customEntries()
        assertTrue(entries[0] is CustomEntry.Usable)
        assertEquals("Same id as another theme", (entries[1] as CustomEntry.NeedsFixing).reason)
        assertTrue(entries[2] is CustomEntry.NeedsFixing)
    }

    @Test fun opsLeaveOtherRawEntriesUntouched() {
        val bad = rawEdited(plain.copy(id = "my-0000000e")) { it["sparkle"] = JsonPrimitive(true) }
        val c = withRaw(bad).duplicateTheme(plain, "my-0000000f", "P")!!
        val saved = c.saveTheme(plain.copy(id = "my-0000000f", name = "Q"))
        val renamed = saved.renameTheme("my-0000000f", "R")!!
        val deleted = renamed.deleteTheme("my-0000000f")
        listOf(c, saved, renamed, deleted).forEach { assertEquals(bad, it.customPacks.first()) }
        assertTrue(withRaw(bad).deleteTheme("my-0000000e").customPacks.isEmpty())
    }

    @Test fun undoDeletePutsBackOnlyThatEntry() {
        val x = plain.copy(id = "my-0000000a", name = "X")
        val y = plain.copy(id = "my-0000000b", name = "Y")
        val start = cfg.saveTheme(x, basedOn = "neon-grid").saveTheme(y, basedOn = "plain").copy(packId = "phosphor")
        val removed = start.customPacks[0]
        val deleted = start.deleteThemeAt(0)
        // Meanwhile: Y renamed and another theme picked.
        val later = deleted.renameTheme("my-0000000b", "Y2")!!.copy(packId = "beveled")
        val undone = later.undoDeleteTheme(removed, 0, packIdBefore = start.packId, packIdAfter = deleted.packId)
        assertEquals(listOf("X", "Y2"), undone.customEntries().map { (it as CustomEntry.Usable).custom.pack.name })
        assertEquals("beveled", undone.packId)
    }

    @Test fun undoDeleteRestoresThePackIdOnlyIfStillTheFallback() {
        val x = plain.copy(id = "my-0000000a", name = "X")
        val start = cfg.saveTheme(x, basedOn = "neon-grid")
        val removed = start.customPacks[0]
        val deleted = start.deleteThemeAt(0)
        assertEquals("neon-grid", deleted.packId)
        assertEquals("my-0000000a", deleted.undoDeleteTheme(removed, 0, start.packId, deleted.packId).packId)
        val picked = deleted.copy(packId = "phosphor")
        assertEquals("phosphor", picked.undoDeleteTheme(removed, 0, start.packId, deleted.packId).packId)
    }
}
