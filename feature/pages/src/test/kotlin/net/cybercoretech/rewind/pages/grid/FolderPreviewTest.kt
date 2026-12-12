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
    private fun assertInsideOnStar(p: FolderPreview) = assertInside(p, FolderShape.STAR, margin = 0f)

    /**
     * Every preview icon keeps at least [margin] of the folder face's side clear of its edges (a rotated Fan card is
     * measured by its unrotated layout box, so its margin is generous).
     */
    private fun assertInside(p: FolderPreview, shape: FolderShape, margin: Float) {
        show(p, shape = shape)
        val face = rule.onNodeWithTag("folder-face", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val gap = face.width * margin
        for (n in previews().fetchSemanticsNodes()) {
            val b = n.boundsInRoot
            assertTrue(
                "$p on $shape: $b not $gap inside face $face",
                b.left >= face.left + gap - 0.5f && b.right <= face.right - gap + 0.5f &&
                    b.top >= face.top + gap - 0.5f && b.bottom <= face.bottom - gap + 0.5f,
            )
        }
    }

    @Test fun lineClearsTheEdgesOnRounded() = assertInside(FolderPreview.LINE, FolderShape.ROUNDED, margin = 0.04f)
    @Test fun ringClearsTheEdgesOnRounded() = assertInside(FolderPreview.RING, FolderShape.ROUNDED, margin = 0.04f)
    @Test fun fanClearsTheEdgesOnRounded() = assertInside(FolderPreview.FAN, FolderShape.ROUNDED, margin = 0.08f)

    @Test fun fanStaysInside() = assertInsideOnStar(FolderPreview.FAN)
    @Test fun lineStaysInside() = assertInsideOnStar(FolderPreview.LINE)
    @Test fun ringStaysInside() = assertInsideOnStar(FolderPreview.RING)
    @Test fun cascadeStaysInside() = assertInsideOnStar(FolderPreview.CASCADE)

    /** Fan cards mirror each other about the face's centre, for any count. */
    private fun assertFanSymmetric(count: Int) {
        show(FolderPreview.FAN, count = count)
        val face = rule.onNodeWithTag("folder-face", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val xs = previews().fetchSemanticsNodes().map { it.boundsInRoot.center.x }.sorted()
        assertEquals(count, xs.size)
        for (k in xs.indices) assertEquals("fan of $count: $xs about ${face.center.x}", 2 * face.center.x, xs[k] + xs[xs.size - 1 - k], 1f)
    }

    @Test fun fanOfTwoIsSymmetric() = assertFanSymmetric(2)
    @Test fun fanOfFourIsSymmetric() = assertFanSymmetric(4)
}
