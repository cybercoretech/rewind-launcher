package net.cybercoretech.rewind.pages.grid

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderPreview
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.theme.ui.folders.LocalFolderLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Fan, Line, Ring and Cascade previews on a grid folder. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FolderPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val many = (1..9).map { AppKey("com.app$it", "Main", 0) }
    private val apps = many.mapIndexed { i, k -> AppEntry(k, "App ${i + 1}", ProfileKind.PERSONAL) }.associateBy { it.key }

    private fun show(preview: FolderPreview, count: Int = 9, shape: FolderShape = FolderShape.ROUNDED) {
        val c = GridContent(5, 6, listOf(FolderItem("f", Cell(0, 0, 2, 2), "Many", many.take(count))))
        rule.setContent {
            CompositionLocalProvider(LocalFolderLook provides FolderLook(preview = preview, shape = shape)) {
                GridPage(c, apps, false, { _, _ -> }, {}, {}, Modifier.size(300.dp, 360.dp))
            }
        }
    }

    private fun previews() = rule.onAllNodesWithTag("folder-preview-icon", useUnmergedTree = true)

    @Test fun fanShowsFive() { show(FolderPreview.FAN); previews().assertCountEquals(5) }
    @Test fun lineShowsFour() { show(FolderPreview.LINE); previews().assertCountEquals(4) }
    @Test fun ringShowsSix() { show(FolderPreview.RING); previews().assertCountEquals(6) }
    @Test fun cascadeShowsThree() { show(FolderPreview.CASCADE); previews().assertCountEquals(3) }

    /** One app: shown once, centred across the folder and inside its face. */
    private fun assertOneCentred(p: FolderPreview) {
        show(p, count = 1)
        previews().assertCountEquals(1)
        val icon = previews().fetchSemanticsNodes().single().boundsInRoot.center
        val tile = rule.onNodeWithTag("folder-f").fetchSemanticsNode().boundsInRoot
        val face = tile.width.coerceAtMost(tile.height)
        assertEquals("$p x", tile.center.x, icon.x, 2f)
        assertTrue("$p y ${icon.y} within the face from ${tile.top}", icon.y > tile.top && icon.y < tile.top + face)
    }

    @Test fun fanWithOneApp() = assertOneCentred(FolderPreview.FAN)
    @Test fun ringWithOneApp() = assertOneCentred(FolderPreview.RING)

    /** Every preview icon stays inside the folder tile, on the narrow Star. */
    private fun assertInsideOnStar(p: FolderPreview) {
        show(p, shape = FolderShape.STAR)
        val tile = rule.onNodeWithTag("folder-f").fetchSemanticsNode().boundsInRoot
        for (n in previews().fetchSemanticsNodes()) {
            val b = n.boundsInRoot
            assertTrue("$p $b outside $tile", b.left >= tile.left - 0.5f && b.right <= tile.right + 0.5f && b.top >= tile.top - 0.5f)
        }
    }

    @Test fun fanStaysInside() = assertInsideOnStar(FolderPreview.FAN)
    @Test fun lineStaysInside() = assertInsideOnStar(FolderPreview.LINE)
    @Test fun ringStaysInside() = assertInsideOnStar(FolderPreview.RING)
    @Test fun cascadeStaysInside() = assertInsideOnStar(FolderPreview.CASCADE)
}
