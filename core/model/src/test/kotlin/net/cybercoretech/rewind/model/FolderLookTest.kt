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
}
