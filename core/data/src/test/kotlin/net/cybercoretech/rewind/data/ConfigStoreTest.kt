// Vendored from Ghostdeck 34bb178:core/data/src/test/kotlin/net/cybercoretech/ghostdeck/data/ConfigStoreTest.kt (adapted)
package net.cybercoretech.rewind.data

import java.io.File
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.RewindJson
import net.cybercoretech.rewind.model.defaultConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ConfigStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun config() = defaultConfig(listOf(AppKey("com.a", "com.a.Main", 0), AppKey("com.b", "com.b.Main", 0)))

    private fun encode(c: RewindConfig) = RewindJson.encodeToString(RewindConfig.serializer(), c)

    private fun store() = ConfigStore(tmp.root, clock = { 1234L })

    @Test fun missingFileIsMissing() {
        assertEquals(LoadResult.Missing, store().load())
    }

    @Test fun saveThenLoadRoundTrips() {
        val s = store()
        val c = config()
        s.save(c)
        assertEquals(LoadResult.Loaded(c), s.load())
    }

    @Test fun saveIsAtomic() {
        val s = store()
        val c = config()
        s.save(c)
        assertFalse(File(tmp.root, "config.json.tmp").exists())
        // A failing write (tmp path is a directory) must leave the old file intact.
        File(tmp.root, "config.json.tmp").mkdir()
        val failed = try { s.save(c.copy(favouritesLimit = 5)); false } catch (_: java.io.IOException) { true }
        assertTrue(failed)
        assertEquals(LoadResult.Loaded(c), s.load())
    }

    @Test fun invalidJsonIsMovedAside() {
        val s = store()
        s.file.writeText("{not json")
        val r = s.load()
        assertTrue(r is LoadResult.Corrupt)
        r as LoadResult.Corrupt
        assertEquals("config.corrupt-1234.json", r.movedTo!!.name)
        assertEquals("{not json", r.movedTo!!.readText())
        assertFalse(s.file.exists())
    }

    @Test fun newerSchemaIsMovedAside() {
        val s = store()
        s.file.writeText(encode(config().copy(schema = 2)))
        val r = s.load()
        assertTrue(r is LoadResult.Corrupt)
        assertFalse(s.file.exists())
        assertTrue((r as LoadResult.Corrupt).movedTo!!.exists())
    }

    @Test fun leftoverTmpIsIgnored() {
        val s = store()
        val c = config()
        s.save(c)
        File(tmp.root, "config.json.tmp").writeText("garbage")
        assertEquals(LoadResult.Loaded(c), s.load())
    }

    @Test fun saveOverwritesStaleTmp() {
        val s = store()
        val c = config()
        val stale = File(tmp.root, "config.json.tmp")
        stale.writeText("garbage")
        s.save(c)
        assertEquals(LoadResult.Loaded(c), s.load())
        assertFalse(stale.exists())
    }

    @Test fun unreadableFileIsLeftInPlace() {
        val s = store()
        s.file.mkdir() // readText() on a directory throws IOException
        val r = s.load()
        assertTrue("expected Unreadable, got $r", r is LoadResult.Unreadable)
        assertTrue(s.file.exists())
        assertTrue(tmp.root.list()!!.none { it.startsWith("config.corrupt-") })
    }

    @Test fun twoCorruptionsInOneMillisecondKeepBoth() {
        val s = store()
        s.file.writeText("{first")
        val a = (s.load() as LoadResult.Corrupt).movedTo!!
        s.file.writeText("{second")
        val b = (s.load() as LoadResult.Corrupt).movedTo!!
        assertTrue(a != b)
        assertEquals("{first", a.readText())
        assertEquals("{second", b.readText())
    }

    private fun assertCorruptAndMoved(s: ConfigStore, raw: String) {
        s.file.writeText(raw)
        val r = s.load()
        assertTrue("expected Corrupt, got $r", r is LoadResult.Corrupt)
        assertFalse(s.file.exists())
        assertEquals(raw, (r as LoadResult.Corrupt).movedTo!!.readText())
    }

    @Test fun noPagesIsMovedAside() {
        assertCorruptAndMoved(store(), """{"schema":1,"pages":[],"homePageId":"p"}""")
    }

    @Test fun unknownHomePageIsMovedAside() {
        assertCorruptAndMoved(store(), encode(config().copy(homePageId = "gone")))
    }

    @Test fun overlappingGridItemsAreMovedAside() {
        val k = AppKey("com.a", "com.a.Main", 0)
        val grid = GridContent(items = listOf(AppItem("x", Cell(0, 0), k), AppItem("y", Cell(0, 0), k)))
        val base = config()
        val bad = base.copy(pages = listOf(base.pages[0].copy(content = grid)), homePageId = base.pages[0].id)
        assertCorruptAndMoved(store(), encode(bad))
    }

    @Test fun moveFailureStillReportsCorrupt() {
        val s = ConfigStore(tmp.root, clock = { 1234L }, mover = { _, _ -> throw java.io.IOException("read-only") })
        s.file.writeText("{not json")
        val r = s.load()
        assertTrue("expected Corrupt, got $r", r is LoadResult.Corrupt)
        assertNull("nothing was moved", (r as LoadResult.Corrupt).movedTo)
        assertTrue(s.file.exists())
    }

    @Test fun keptRoundTripsAndDrops() {
        val s = store()
        assertEquals(null, s.kept())
        s.keep(config())
        assertEquals(config(), s.kept())
        s.dropKept()
        assertEquals(null, s.kept())
    }

    @Test fun keptIgnoresAGarbageFile() {
        java.io.File(tmp.root, "config.before-import.json").writeText("x")
        assertEquals(null, store().kept())
    }
}
