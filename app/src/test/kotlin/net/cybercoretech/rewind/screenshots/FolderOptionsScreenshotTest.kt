package net.cybercoretech.rewind.screenshots

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.grid.FolderOptionsPreview
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.FolderOptions
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.folders.LocalFolderLook
import net.cybercoretech.rewind.theme.ui.packBackdrop
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Per-folder options side by side in the Neon Grid pack: the README's folder-options picture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h200dp-xxhdpi")
class FolderOptionsScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val colours = listOf(0xFFE53935, 0xFF8E24AA, 0xFF3949AB, 0xFF039BE5, 0xFF00897B, 0xFF7CB342, 0xFFFDD835, 0xFFFB8C00, 0xFF6D4C41)
    private val apps = colours.indices.map { AppEntry(AppKey("com.fake.app$it", "Main", 0), "App $it", ProfileKind.PERSONAL) }

    /** Solid squares, made on the spot so nothing loads off the main thread. */
    private val icons = object : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap {
            val i = apps.indexOfFirst { it.key == key }.coerceAtLeast(0)
            val bmp = android.graphics.Bitmap.createBitmap(sizePx.coerceAtLeast(1), sizePx.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(colours[i].toInt())
            return bmp.asImageBitmap()
        }
        override val generation: StateFlow<Int> = MutableStateFlow(0)
        override val drawsOwnTile: Boolean = false
    }

    private val keys = apps.map { it.key }
    private val folders = listOf(
        FolderItem("a", Cell(0, 0), "Plain", keys.take(4)),
        FolderItem("b", Cell(0, 0), "Own look", keys.drop(2).take(4), FolderOptions(shape = FolderShape.CIRCLE, color = "#ff4fb8")),
        FolderItem("c", Cell(0, 0), "Cover", keys.drop(4).take(3), FolderOptions(cover = true)),
        FolderItem("d", Cell(0, 0), "A–Z", keys.take(4).reversed(), FolderOptions(sortAz = true)),
        FolderItem("e", Cell(0, 0), "Hidden", keys.drop(5).take(4), FolderOptions(hideLabel = true, shape = FolderShape.SQUARE)),
    )

    @Before fun animationsOff() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @Test fun folderOptions() {
        val pack = when (val load = PackCatalog { File("../feature/theme/src/main/assets/$it").readText() }.load("neon-grid")) {
            is PackLoad.Ok -> load.pack
            else -> error("neon-grid did not load: $load")
        }
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) {
                    Box(Modifier.fillMaxSize().packBackdrop(RewindTheme.current)) {
                        CompositionLocalProvider(LocalFolderLook provides FolderLook(opacity = 30)) {
                            Row(Modifier.fillMaxSize().padding(vertical = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                folders.forEach { FolderOptionsPreview(it, apps, icons) }
                            }
                        }
                    }
                }
            }
        }
        repeat(4) { Thread.sleep(50); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("src/test/screenshots/folder-options.png", roborazziOptions = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)))
    }
}
