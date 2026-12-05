package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderOptionsTest {
    private val a = AppKey("com.a", "Main", 0)
    private val b = AppKey("com.b", "Main", 0)
    private val c = AppKey("com.c", "Main", 0)
    private val d = AppKey("com.d", "Main", 0)

    private fun configWith(vararg items: GridItem) =
        RewindConfig(pages = listOf(Page("g", GridContent(5, 6, items.toList()))), homePageId = "g")

    private fun RewindConfig.folder(id: String = "f") =
        (pages.first { it.content is GridContent }.content as GridContent).items.first { it.id == id } as FolderItem

    @Test fun untouchedFolderSavesWithoutOptions() {
        val cfg = configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b)))
        val json = RewindJson.encodeToString(RewindConfig.serializer(), cfg)
        assertFalse(json, json.contains("\"options\""))
        assertEquals(cfg, RewindJson.decodeFromString(RewindConfig.serializer(), json))
    }

    @Test fun optionsRoundTrip() {
        val opts = FolderOptions(FolderShape.CIRCLE, "#ff5ec8", hideLabel = true, sortAz = true, cover = true)
        val cfg = configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b), opts))
        val back = RewindJson.decodeFromString(RewindConfig.serializer(), RewindJson.encodeToString(RewindConfig.serializer(), cfg))
        assertEquals(opts, back.folder().options)
        assertNull(back.validationError())
    }

    @Test fun badColorIsAnError() {
        val err = configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b), FolderOptions(color = "pink"))).validationError()
        assertTrue(err, err!!.contains("folder 'f'") && err.contains("color"))
        assertNull(configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b), FolderOptions(color = FOLDER_COLOR_THEME))).validationError())
    }

    @Test fun withOptionsReplacesOnlyShapeAndColour() {
        val g = FolderLook(opacity = 60, effect = FolderEffect.GLOW, color = FolderColor.CUSTOM, customColor = "#5ee0ff")
        assertEquals(g, g.withOptions(FolderOptions()))
        assertEquals(g.copy(shape = FolderShape.SQUARE, color = FolderColor.THEME), g.withOptions(FolderOptions(FolderShape.SQUARE, "theme")))
        assertEquals(g.copy(customColor = "#ff5ec8"), g.withOptions(FolderOptions(color = "#ff5ec8")))
        assertEquals(
            FolderLook(color = FolderColor.CUSTOM, customColor = "#ff5ec8"),
            FolderLook().withOptions(FolderOptions(color = "#ff5ec8")),
        )
    }

    @Test fun setFolderOptionsKeepsEverythingElse() {
        val cfg = configWith(FolderItem("f", Cell(2, 4), "F", listOf(a, b)))
        val opts = FolderOptions(hideLabel = true)
        val out = cfg.setFolderOptions("g", "f", opts).folder()
        assertEquals(FolderItem("f", Cell(2, 4), "F", listOf(a, b), opts), out)
        assertSame(cfg, cfg.setFolderOptions("g", "f", FolderOptions()))
    }

    @Test fun optionsSurviveMoveAndResize() {
        val opts = FolderOptions(cover = true)
        val cfg = configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b), opts))
        assertEquals(opts, cfg.moveItem("g", "f", Cell(4, 4)).folder().options)
        val resized = cfg.withGridSize(4, 4)
        val folder = resized.pages.flatMap { (it.content as? GridContent)?.items.orEmpty() }.filterIsInstance<FolderItem>().single()
        assertEquals(opts, folder.options)
    }

    @Test fun setFolderOrderNeedsTheSameApps() {
        val cfg = configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b, c), FolderOptions(sortAz = true)))
        val out = cfg.setFolderOrder("g", "f", listOf(c, a, b)).folder()
        assertEquals(listOf(c, a, b), out.apps)
        assertFalse(out.options.sortAz)
        assertSame(cfg, cfg.setFolderOrder("g", "f", listOf(a, b)))
        assertSame(cfg, cfg.setFolderOrder("g", "f", listOf(a, b, d)))
    }
}
