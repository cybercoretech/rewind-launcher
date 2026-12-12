package net.cybercoretech.rewind.theme.ui.folders

import android.graphics.Region
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.FrameShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real path geometry for Region checks
class FolderShapesTest {
    private val density = Density(1f)
    private val box = Size(100f, 100f)

    private fun path(shape: Shape): android.graphics.Path =
        Path().apply { addOutline(shape.createOutline(box, LayoutDirection.Ltr, density)) }.asAndroidPath()

    private fun inside(shape: Shape, x: Int, y: Int): Boolean {
        val region = Region().apply { setPath(path(shape), Region(0, 0, 100, 100)) }
        return region.contains(x, y)
    }

    private fun bounds(shape: Shape) = android.graphics.RectF().also { path(shape).computeBounds(it, true) }

    private fun FolderShape.at100() = toShape(100.dp)

    @Test fun everyShapeOutlineFitsItsBox() {
        for (s in FolderShape.entries) {
            val b = bounds(s.at100())
            assertTrue("$s $b", b.left >= -0.5f && b.top >= -0.5f && b.right <= 100.5f && b.bottom <= 100.5f)
            assertTrue("$s $b", b.width() >= 80f || b.height() >= 80f)
        }
    }

    @Test fun starContainsCentreNotCorner() {
        assertTrue(inside(FolderShape.STAR.at100(), 50, 50))
        assertFalse(inside(FolderShape.STAR.at100(), 2, 2))
    }

    @Test fun diamondExcludesCorners() {
        assertFalse(inside(FolderShape.DIAMOND.at100(), 5, 5))
        assertTrue(inside(FolderShape.DIAMOND.at100(), 50, 5))
    }

    @Test fun previewAreaFitsInside() {
        val full = setOf(FolderShape.ROUNDED, FolderShape.SQUIRCLE, FolderShape.SQUARE)
        for (s in FolderShape.entries - full - FolderShape.MATCH_ICONS) {
            val half = s.previewArea() * 50f
            val lo = (50f - half).toInt() + 1
            val hi = (50f + half).toInt() - 1
            for ((x, y) in listOf(lo to lo, hi to lo, lo to hi, hi to hi)) assertTrue("$s corner $x,$y", inside(s.at100(), x, y))
        }
        for (s in full) assertEquals(1f, s.previewArea())
    }

    @Test fun matchUsesFrameForRewind() {
        assertEquals(CircleShape, matchedFolderShape(IconMatch(IconChoice.Rewind, null), FrameShape.CIRCLE))
    }

    @Test fun matchBevelIsSquare() {
        val m = matchedFolderShape(IconMatch(IconChoice.Rewind, null), FrameShape.BEVEL)
        assertEquals(bounds(FolderShape.SQUARE.at100()), bounds(m))
        assertEquals(inside(FolderShape.SQUARE.at100(), 1, 1), inside(m, 1, 1))
    }

    @Test fun matchUsesMaskForSystem() {
        val triangle = android.graphics.Path().apply { moveTo(0f, 100f); lineTo(50f, 0f); lineTo(100f, 100f); close() }
        val m = matchedFolderShape(IconMatch(IconChoice.System, triangle), FrameShape.SQUIRCLE)
        assertFalse(inside(m, 95, 5))
        assertTrue(inside(m, 50, 80))
    }

    @Test fun matchFallsBackToRoundedWithoutMask() {
        val m = matchedFolderShape(IconMatch(IconChoice.System, null), FrameShape.SQUIRCLE)
        assertEquals(bounds(FolderShape.ROUNDED.at100()), bounds(m))
        assertEquals(inside(FolderShape.ROUNDED.at100(), 3, 3), inside(m, 3, 3))
    }

    @Test fun matchIconsUsesTheMatchedShape() {
        assertEquals(CircleShape, FolderShape.MATCH_ICONS.toShape(100.dp, CircleShape))
    }

    /** Drawing a folder asks for its outline every frame: the same size must not rebuild the path. */
    @Test fun outlinesAreReusedForTheSameSize() {
        // The path-built shapes; the rounded-corner and circle shapes are cheap Compose shapes.
        val built = listOf(FolderShape.PENTAGON, FolderShape.HEXAGON, FolderShape.OCTAGON, FolderShape.DIAMOND, FolderShape.STAR, FolderShape.SHIELD, FolderShape.CLOUD)
        for (s in built) {
            val shape = s.at100()
            assertTrue("$s", shape.createOutline(box, LayoutDirection.Ltr, density) === shape.createOutline(box, LayoutDirection.Ltr, density))
        }
        val triangle = android.graphics.Path().apply { moveTo(0f, 100f); lineTo(50f, 0f); lineTo(100f, 100f); close() }
        val mask = matchedFolderShape(IconMatch(IconChoice.System, triangle), FrameShape.SQUIRCLE)
        assertTrue(mask.createOutline(box, LayoutDirection.Ltr, density) === mask.createOutline(box, LayoutDirection.Ltr, density))
    }

    /** Match icons lays previews out for the shape it resolved to: a circle or an unknown mask needs the circle's area. */
    @Test fun matchIconsPreviewAreaFollowsTheResolvedShape() {
        val triangle = android.graphics.Path().apply { moveTo(0f, 100f); lineTo(50f, 0f); lineTo(100f, 100f); close() }
        assertEquals(0.7f, FolderShape.MATCH_ICONS.previewArea(CircleShape))
        assertEquals(0.7f, FolderShape.MATCH_ICONS.previewArea(matchedFolderShape(IconMatch(IconChoice.System, triangle), FrameShape.SQUIRCLE)))
        assertEquals(1f, FolderShape.MATCH_ICONS.previewArea(matchedFolderShape(IconMatch(IconChoice.Rewind, null), FrameShape.SQUIRCLE)))
        assertEquals(1f, FolderShape.MATCH_ICONS.previewArea(null))
    }
}
