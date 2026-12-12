package net.cybercoretech.rewind.screenshots

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import net.cybercoretech.rewind.model.FolderColor
import net.cybercoretech.rewind.model.FolderEffect
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderOutline
import net.cybercoretech.rewind.model.FolderPreview
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.grid.FolderLookPreview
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

/** Eight folder looks side by side in the Neon Grid pack: the README's folder-look picture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h360dp-xxhdpi")
class FolderLookScreenshotTest {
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

    private val looks = listOf(
        FolderLook(),
        FolderLook(shape = FolderShape.CIRCLE, effect = FolderEffect.GLOW, outline = FolderOutline.THIN),
        FolderLook(shape = FolderShape.SQUIRCLE, effect = FolderEffect.SCANLINES, opacity = 30),
        FolderLook(shape = FolderShape.SQUARE, effect = FolderEffect.BEVEL, opacity = 60),
        FolderLook(color = FolderColor.CUSTOM, customColor = "#ff4fb8", opacity = 30, outline = FolderOutline.THICK),
        FolderLook(effect = FolderEffect.SHADOW, opacity = 60),
        FolderLook(preview = FolderPreview.GRID_3, opacity = 30),
        FolderLook(preview = FolderPreview.STACK, shape = FolderShape.SQUIRCLE, opacity = 30),
    )

    @Before fun animationsOff() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun neonGrid() = when (val load = PackCatalog { File("../feature/theme/src/main/assets/$it").readText() }.load("neon-grid")) {
        is PackLoad.Ok -> load.pack
        else -> error("neon-grid did not load: $load")
    }

    /** [shown] folders, four to a row, in the Neon Grid pack, captured to [file]. */
    private fun capture(shown: List<FolderLook>, file: String) {
        val pack = neonGrid()
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) {
                    Box(Modifier.fillMaxSize().packBackdrop(RewindTheme.current)) {
                        Column(Modifier.fillMaxSize().padding(vertical = 24.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                            shown.chunked(4).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    row.forEach { look ->
                                        CompositionLocalProvider(LocalFolderLook provides look) { FolderLookPreview(apps, icons) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        repeat(4) { Thread.sleep(50); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("src/test/screenshots/$file", roborazziOptions = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)))
    }

    @Test fun folderLooks() = capture(looks, "folder-looks.png")

    /** Every shape with a glow and a thin outline, so the edge shows. */
    @Test @Config(qualifiers = "w411dp-h560dp-xxhdpi")
    fun allShapes() = capture(
        FolderShape.entries.map { FolderLook(shape = it, effect = FolderEffect.GLOW, outline = FolderOutline.THIN, opacity = 30) },
        "folder-shapes.png",
    )

    /** Every preview on Rounded, then Fan on a Star. */
    @Test @Config(qualifiers = "w411dp-h560dp-xxhdpi")
    fun allPreviews() = capture(
        FolderPreview.entries.map { FolderLook(preview = it, opacity = 30) } + FolderLook(preview = FolderPreview.FAN, shape = FolderShape.STAR, opacity = 30),
        "folder-previews.png",
    )
}
