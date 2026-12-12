package net.cybercoretech.rewind.model

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    private val a = AppKey("com.a", "Main", 0)
    private val b = AppKey("com.b", "Main", 0)
    private val c = AppKey("com.c", "Main", 0)

    private val cfg = RewindConfig(
        pages = listOf(Page("g", GridContent(5, 6, listOf(AppItem("i", Cell(0, 0), c))))),
        homePageId = "g",
        dock = listOf(a, b),
        onboarded = true,
    )

    @Test fun roundTrip() {
        assertEquals(BackupRead.Ok(cfg, "2026-12-05T18:30"), decodeBackup(encodeBackup(cfg, "2026-12-05T18:30", "1.0")))
    }

    @Test fun bareConfigIsAccepted() {
        assertEquals(BackupRead.Ok(cfg, null), decodeBackup(RewindJson.encodeToString(RewindConfig.serializer(), cfg)))
    }

    @Test fun notJsonOrOtherJson() {
        for (text in listOf("hello", "{\"a\":1}", "[]", "")) assertEquals(text, BackupRead.NotABackup, decodeBackup(text))
    }

    @Test fun newerFormatVersion() {
        val text = encodeBackup(cfg, "2026-12-05T18:30", "1.0").replace("\"version\":1", "\"version\":2")
        assertEquals(BackupRead.Newer, decodeBackup(text))
    }

    @Test fun unknownKeysMeanNewer() {
        val o = RewindJson.parseToJsonElement(encodeBackup(cfg, "2026-12-05T18:30", "1.0")).jsonObject
        val config = JsonObject(o.getValue("config").jsonObject + ("futureSetting" to JsonPrimitive(true)))
        assertEquals(BackupRead.Newer, decodeBackup(JsonObject(o + ("config" to config)).toString()))
    }

    @Test fun invalidConfigIsDamaged() {
        val read = decodeBackup(encodeBackup(cfg.copy(homePageId = "nope"), "2026-12-05T18:30", "1.0"))
        assertTrue(read.toString(), read is BackupRead.Damaged && read.reason.isNotBlank())
    }

    @Test fun summaryCountsMissingApps() {
        assertEquals(BackupSummary("t", pages = 1, dockApps = 2, missing = listOf(b)), cfg.backupSummary("t") { it != b })
    }

    @Test fun backupKeepsHiddenApps() {
        val c = cfg.copy(hiddenApps = listOf(AppKey("p", "A", 0)), swipeDown = GestureAction.NOTHING)
        assertEquals(BackupRead.Ok(c, "2026-12-06T10:00"), decodeBackup(encodeBackup(c, "2026-12-06T10:00", "1.0")))
    }

    private fun unreadableTheme(): kotlinx.serialization.json.JsonElement {
        val pack = net.cybercoretech.rewind.theme.BuiltInPacks.PLAIN.copy(id = "my-0000000a")
        val raw = RewindJson.encodeToJsonElement(
            net.cybercoretech.rewind.theme.CustomPack.serializer(),
            net.cybercoretech.rewind.theme.CustomPack(pack, "plain"),
        ).jsonObject
        val inner = raw.getValue("pack").jsonObject + ("sparkle" to JsonPrimitive(true))
        return JsonObject(raw + ("pack" to JsonObject(inner)))
    }

    @Test fun restoreKeepsUnreadableInUseTheme() {
        val c = cfg.copy(customPacks = listOf(unreadableTheme()), packId = "my-0000000a")
        val read = decodeBackup(encodeBackup(c, "t", "1.0"))
        assertEquals(BackupRead.Ok(c, "t"), read)
    }

    @Test fun unreadableEntryIsNotNewer() {
        val c = cfg.copy(customPacks = listOf(unreadableTheme()))
        assertTrue(decodeBackup(encodeBackup(c, "t", "1.0")) is BackupRead.Ok)
    }

    @Test fun summaryCountsThemes() {
        val c = cfg.copy(customPacks = listOf(unreadableTheme(), unreadableTheme()))
        assertEquals(2, c.backupSummary("t") { true }.themes)
    }
}
