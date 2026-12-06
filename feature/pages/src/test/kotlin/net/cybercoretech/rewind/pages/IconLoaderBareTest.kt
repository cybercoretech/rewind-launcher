package net.cybercoretech.rewind.pages

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.model.AppKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IconLoaderBareTest {
    private val key = AppKey("p", "p.Main", 0L)

    @Test fun defaultBareKeepsIconsAndDropsTheFaintTile() {
        val asked = mutableListOf<Pair<AppKey, Int>>()
        val flow = MutableStateFlow(3)
        val plain = object : IconLoader {
            override fun load(key: AppKey, sizePx: Int): ImageBitmap? { asked += key to sizePx; return null }
            override val generation: StateFlow<Int> get() = flow
        }
        val bare = plain.bare()
        bare.load(key, 36)
        assertEquals(listOf(key to 36), asked)
        assertTrue("a bare icon never gets the faint tile behind it", bare.drawsOwnTile)
        assertSame(flow, bare.generation)
    }
}
