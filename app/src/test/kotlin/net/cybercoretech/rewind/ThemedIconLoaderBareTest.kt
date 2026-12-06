package net.cybercoretech.rewind

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.graphics.asAndroidBitmap
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.icons.ThemedIcons
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ThemedIconLoaderBareTest {
    private val key = AppKey("p", "p.Main", 0L)
    private val icons = ThemedIcons({ _, _ -> ColorDrawable(Color.RED) }, { ColorDrawable(Color.WHITE) }, emptyMap(), { mapOf("phone" to "p") }, null)
    private val loader = ThemedIconLoader(icons)

    @Test fun themedBareLoadsBareIcons() {
        loader.select(BuiltInPacks.PLAIN, IconChoice.Rewind)
        val bare = loader.bare().load(key, 96)!!.asAndroidBitmap()
        assertTrue(bare.sameAs(icons.icon(key, 96, bare = true)!!.asAndroidBitmap()))
        assertTrue(!bare.sameAs(loader.load(key, 96)!!.asAndroidBitmap()))
    }

    @Test fun themedBareSharesGenerationAndNeverDrawsTheFaintTile() {
        loader.select(BuiltInPacks.PLAIN, IconChoice.System)
        val bare = loader.bare()
        assertSame(loader.generation, bare.generation)
        assertTrue(bare.drawsOwnTile)
    }

    @Test fun themedFolderIconUsesTheChosenGlyph() {
        loader.select(BuiltInPacks.PLAIN, IconChoice.Rewind)
        val icon = net.cybercoretech.rewind.model.FolderIcon(net.cybercoretech.rewind.model.ICON_REWIND, "games")
        assertTrue(loader.folderIcon(icon, 96)!!.asAndroidBitmap().sameAs(icons.chosen(icon.source, icon.name, 96)!!.asAndroidBitmap()))
    }
}
