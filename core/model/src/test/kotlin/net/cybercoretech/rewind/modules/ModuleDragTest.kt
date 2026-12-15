package net.cybercoretech.rewind.modules

import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ModulesEdit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModuleDragTest {
    private fun app(id: String, parent: String) = PageApp(id, AppKey("com.$id", "Main", 0), id, parent)
    private val sections = listOf(
        PageSection(null, null, listOf(app("r1", "ai"), app("r2", "ai"), app("r3", "ai"))),
        PageSection("f1", "Dev", listOf(app("r4", "f1"), app("r5", "f1"))),
    )
    private val emptyOwn = listOf(PageSection(null, null, emptyList()), PageSection("f1", "Dev", listOf(app("r4", "f1"))))

    private fun spot(dragged: String, hit: DragHit, s: List<PageSection> = sections) = dropSpot(s, "ai", dragged, hit)
    private fun ids(s: List<PageSection>) = s.map { sec -> sec.apps.map { it.rowId } }

    @Test fun tileLeftHalfDropsBefore() {
        assertEquals(DropSpot("ai", "r1"), spot("r3", DragHit.Tile("r1", after = false)))
    }

    @Test fun tileRightHalfDropsBeforeNext() {
        assertEquals(DropSpot("ai", "r2"), spot("r3", DragHit.Tile("r1", after = true)))
        assertEquals(DropSpot("ai", null), spot("r1", DragHit.Tile("r3", after = true)))
    }

    @Test fun rightHalfSkipsTheDraggedTile() {
        assertEquals(DropSpot("ai", "r3"), spot("r2", DragHit.Tile("r1", after = true)))
    }

    @Test fun overTheDraggedTileIsNoSpot() {
        assertNull(spot("r2", DragHit.Tile("r2", after = false)))
    }

    @Test fun headingTopHalfMeansEndOfPreviousSection() {
        assertEquals(DropSpot("ai", null), spot("r4", DragHit.Heading("f1", upper = true)))
        assertEquals(DropSpot("ai", null), spot("r4", DragHit.Heading("f1", upper = true), emptyOwn))
    }

    @Test fun headingLowerHalfMeansStartOfThatSection() {
        assertEquals(DropSpot("f1", "r4"), spot("r1", DragHit.Heading("f1", upper = false)))
        assertEquals(DropSpot("f1", "r5"), spot("r4", DragHit.Heading("f1", upper = false)))
    }

    @Test fun noneIsNoSpot() {
        assertNull(spot("r1", DragHit.None))
    }

    @Test fun previewMovesTheTileAcrossSections() {
        val p = previewSections(sections, "ai", "r1", DropSpot("f1", "r5"))
        assertEquals(listOf(listOf("r2", "r3"), listOf("r4", "r1", "r5")), ids(p))
        assertEquals("f1", p[1].apps[1].parentId)
        assertEquals(sections, previewSections(sections, "ai", "r1", null))
    }

    @Test fun stepSpotMovesOneVisiblePlace() {
        assertEquals(DropSpot("ai", "r1"), stepSpot(sections, "ai", "r2", -1))
        assertEquals(DropSpot("ai", null), stepSpot(sections, "ai", "r2", +1))
        assertNull(stepSpot(sections, "ai", "r1", -1))
        assertNull(stepSpot(sections, "ai", "r3", +1))
    }

    @Test fun placeEditIsNullWhenNothingMoves() {
        assertNull(placeEdit(sections, "ai", "r2", DropSpot("ai", "r3")))
        assertNull(placeEdit(sections, "ai", "r3", DropSpot("ai", null)))
        assertEquals(ModulesEdit.Place("r3", "ai", "r1"), placeEdit(sections, "ai", "r3", DropSpot("ai", "r1")))
    }
}
