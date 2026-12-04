package net.cybercoretech.rewind.pages

import net.cybercoretech.rewind.testing.Capturer
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi") // 1 dp == 1 px
class AppImageTileTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val cap by lazy { Capturer(rule) }

    private fun loader(ownTile: Boolean) = object : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap? = null
        override val drawsOwnTile: Boolean = ownTile
    }

    /** Centre pixels of the tile and of an empty reference box of the same size beside it (the window background). */
    private fun centres(ownTile: Boolean): Pair<Color, Color> {
        cap.setContent {
            RewindTheme(BuiltInPacks.PLAIN, plainFont = false, reducedMotion = false) {
                // Plain's text is light, so its 8 % tile only shows over a dark background.
                Row(Modifier.background(Color.Black)) {
                    Box(Modifier.size(48.dp).testTag("ref"))
                    Box(Modifier.testTag("img")) { AppImage(AppKey("p", "p.Main", 0L), 48.dp, loader(ownTile)) }
                }
            }
        }
        fun centre(tag: String) = cap.capture(rule.onNodeWithTag(tag)).let { it[it.width / 2, it.height / 2] }
        return centre("img") to centre("ref")
    }

    @Test fun faintTileIsDrawnWhenTheLoaderDoesNotDrawItsOwn() {
        val (tile, background) = centres(ownTile = false)
        assertNotEquals(background, tile)
    }

    @Test fun noTileIsDrawnWhenTheLoaderDrawsItsOwn() {
        val (tile, background) = centres(ownTile = true)
        assertEquals(background, tile)
    }
}
