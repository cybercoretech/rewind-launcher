package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderLookTest {
    private val base = RewindConfig(pages = listOf(Page("p1", ListContent(emptyList()))), homePageId = "p1")

    @Test fun defaultsMatchTodaysLook() {
        val look = FolderLook()
        assertEquals(FolderShape.ROUNDED, look.shape)
        assertEquals(12, look.opacity)
        assertEquals(FolderOutline.NONE, look.outline)
        assertEquals(FolderEffect.NONE, look.effect)
        assertEquals(FolderPreview.GRID_2, look.preview)
        assertEquals(FolderOpen.POPUP, look.open)
        assertFalse(look.blur)
    }

    @Test fun oldConfigWithoutFoldersLoadsWithDefaults() {
        val json = """{"schema":1,"pages":[{"id":"p1","content":{"type":"list","favourites":[]}}],"homePageId":"p1"}"""
        val cfg = RewindJson.decodeFromString(RewindConfig.serializer(), json)
        assertEquals(FolderLook(), cfg.folders)
        assertNull(cfg.validationError())
    }

    @Test fun roundTripsThroughJson() {
        val look = FolderLook(
            shape = FolderShape.SQUIRCLE, color = FolderColor.CUSTOM, customColor = "#39ff6a", opacity = 60,
            outline = FolderOutline.THICK, effect = FolderEffect.BEVEL, preview = FolderPreview.STACK,
            open = FolderOpen.FULL_SCREEN, blur = true,
        )
        val cfg = base.copy(folders = look)
        val back = RewindJson.decodeFromString(RewindConfig.serializer(), RewindJson.encodeToString(RewindConfig.serializer(), cfg))
        assertEquals(look, back.folders)
    }

    @Test fun badFolderLookIsRejected() {
        for (bad in listOf(FolderLook(opacity = 50), FolderLook(customColor = "blue"))) {
            val err = base.copy(folders = bad).validationError()
            assertTrue("$bad -> $err", err != null && "folders" in err)
        }
    }

    @Test fun newShapesAndPreviewsRoundTrip() {
        val shapes = mapOf(
            FolderShape.PENTAGON to "pentagon", FolderShape.HEXAGON to "hexagon", FolderShape.OCTAGON to "octagon",
            FolderShape.DIAMOND to "diamond", FolderShape.STAR to "star", FolderShape.SHIELD to "shield",
            FolderShape.CLOUD to "cloud", FolderShape.MATCH_ICONS to "match_icons",
        )
        val previews = mapOf(FolderPreview.FAN to "fan", FolderPreview.LINE to "line", FolderPreview.RING to "ring", FolderPreview.CASCADE to "cascade")
        for ((v, name) in shapes) {
            val json = RewindJson.encodeToString(FolderLook.serializer(), FolderLook(shape = v))
            assertTrue(json, json.contains("\"$name\""))
            assertEquals(v, RewindJson.decodeFromString(FolderLook.serializer(), json).shape)
        }
        for ((v, name) in previews) {
            val json = RewindJson.encodeToString(FolderLook.serializer(), FolderLook(preview = v))
            assertTrue(json, json.contains("\"$name\""))
            assertEquals(v, RewindJson.decodeFromString(FolderLook.serializer(), json).preview)
        }
    }

    @Test fun oldNamesUnchanged() {
        val look = RewindJson.decodeFromString(FolderLook.serializer(), """{"shape":"rounded","preview":"grid2"}""")
        assertEquals(FolderShape.ROUNDED, look.shape)
        assertEquals(FolderPreview.GRID_2, look.preview)
    }

    @Test fun purpleSitsAfterCyan() {
        assertEquals(listOf("#ff4fb8", "#5ee0ff", "#9b5cff", "#39ff6a", "#ffcc00", "#ff3b30", "#ffffff"), BADGE_COLORS)
    }
}
