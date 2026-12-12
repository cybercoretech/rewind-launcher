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

    private fun reasonOf(result: PackLoad, id: String): String {
        assertFallback(result, id)
        return (result as PackLoad.Fallback).reason
    }

    @Test
    fun brokenPackFallsBackToPlain() {
        val good = disk("packs/neon-grid/pack.json")!!
        // valid JSON, fails contrast: text colour equals background
        val lowContrast = good.replace("\"text\": \"#f4ecff\"", "\"text\": \"#0a0418\"")
        val otherId = good.replace("\"id\": \"neon-grid\"", "\"id\": \"other\"")
        assertTrue(lowContrast != good && otherId != good)

        val missing = reasonOf(PackCatalog { null }.load("phosphor"), "phosphor")
        assertTrue(missing, missing.contains("missing"))

        val thrown = reasonOf(PackCatalog { error("boom") }.load("phosphor"), "phosphor")
        assertTrue(thrown, thrown.contains("missing"))

        val parse = reasonOf(PackCatalog { "{}" }.load("phosphor"), "phosphor")
        assertTrue(parse, parse.startsWith("parse error"))

        val contrast = reasonOf(PackCatalog { lowContrast }.load("neon-grid"), "neon-grid")
        assertTrue(contrast, !contrast.startsWith("parse error") && !contrast.contains("missing") &&
            !contrast.contains("does not match") && !contrast.contains("unknown"))

        val mismatch = reasonOf(PackCatalog { otherId }.load("phosphor"), "phosphor")
        assertTrue(mismatch, mismatch.contains("does not match"))
    }

    @Test
    fun allListsPlainFirstAndSkipsBroken() {
        val catalog = PackCatalog { path -> if (path.contains("neon-grid")) "{}" else disk(path) }
        assertEquals(listOf("plain", "phosphor", "beveled", "memphis", "mall-rat", "vhs", "lcd-pocket", "arcade", "y2k-chrome"), catalog.all().map { it.id })
    }

    @Test
    fun unknownIdFallsBack() {
        assertFallback(PackCatalog(::disk).load("nope"), "nope")
    }
}
