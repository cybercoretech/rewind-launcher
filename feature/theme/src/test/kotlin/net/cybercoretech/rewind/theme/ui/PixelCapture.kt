package net.cybercoretech.rewind.theme.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/**
 * Pixel capture for Robolectric (`GraphicsMode.NATIVE`, mdpi so 1 dp = 1 px).
 *
 * `captureToImage()` of ui-test 1.9.3 times out under Robolectric (its forceRedraw waits for a
 * looper turn that never comes while the test thread blocks), so the root view is drawn into a
 * bitmap directly and cropped to the node.
 */
internal class Pixels(private val bmp: Bitmap) {
    val width get() = bmp.width
    val height get() = bmp.height
    operator fun get(x: Int, y: Int): androidx.compose.ui.graphics.Color =
        androidx.compose.ui.graphics.Color(bmp.getPixel(x, y))
}

internal class Capturer(private val rule: ComposeContentTestRule) {
    private lateinit var host: View

    fun setContent(content: @Composable () -> Unit) {
        rule.setContent {
            host = LocalView.current
            content()
        }
        rule.waitForIdle()
    }

    fun capture(node: SemanticsNodeInteraction): Pixels {
        rule.waitForIdle()
        val b = node.fetchSemanticsNode().boundsInRoot
        val root = host.rootView
        val full = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(full))
        val left = b.left.toInt()
        val top = b.top.toInt()
        return Pixels(Bitmap.createBitmap(full, left, top, b.width.toInt(), b.height.toInt()))
    }
}
