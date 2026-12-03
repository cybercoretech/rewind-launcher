package net.cybercoretech.rewind.theme.ui

import java.io.File
import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackCatalogTest {
    private fun disk(path: String): String? =
        File("src/main/assets/$path").takeIf { it.isFile }?.readText()

    private fun assertFallback(result: PackLoad, id: String) {
        assertTrue("expected Fallback for $id, got $result", result is PackLoad.Fallback)
        result as PackLoad.Fallback
        assertEquals(BuiltInPacks.PLAIN, result.pack)
        assertEquals(id, result.failedId)
        assertTrue(result.reason.isNotBlank())
    }

    @Test
    fun plainLoadsWithoutReading() {
        val catalog = PackCatalog { error("must not read") }
        assertEquals(PackLoad.Ok(BuiltInPacks.PLAIN), catalog.load("plain"))
    }

    @Test
    fun bundledPacksLoad() {
        val catalog = PackCatalog(::disk)
        for (id in listOf("phosphor", "neon-grid", "beveled")) {
            val r = catalog.load(id)
            assertTrue("$id: $r", r is PackLoad.Ok)
            assertEquals(id, (r as PackLoad.Ok).pack.id)
        }
    }

    @Test
    fun brokenPackFallsBackToPlain() {
        val good = disk("packs/neon-grid/pack.json")!!
        // valid JSON, fails contrast: text colour equals background
        val lowContrast = good.replace("\"text\": \"#f4ecff\"", "\"text\": \"#0a0418\"")
        val cases = mapOf(
            "missing" to null,
            "empty" to "{}",
            "contrast" to lowContrast,
            "mismatch" to good.replace("\"id\": \"neon-grid\"", "\"id\": \"other\""),
        )
        for ((id, json) in cases) {
            val catalog = PackCatalog { path -> if (path == "packs/$id/pack.json") json else null }
            assertFallback(catalog.load(id), id)
        }
    }

    @Test
    fun allListsPlainFirstAndSkipsBroken() {
        val catalog = PackCatalog { path -> if (path.contains("neon-grid")) "{}" else disk(path) }
        assertEquals(listOf("plain", "phosphor", "beveled"), catalog.all().map { it.id })
    }

    @Test
    fun unknownIdFallsBack() {
        assertFallback(PackCatalog(::disk).load("nope"), "nope")
    }
}
