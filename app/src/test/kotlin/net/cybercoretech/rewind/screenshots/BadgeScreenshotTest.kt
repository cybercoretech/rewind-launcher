package net.cybercoretech.rewind.screenshots

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.settings.BadgeSettingsScreen
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The badge settings preview (one icon at 1, 7 and 128 waiting, default settings) under every built-in pack:
 * 4 goldens `src/test/screenshots/badges-<pack>.png`, so a change to any pack's badge look shows up in review.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class BadgeScreenshotTest(private val packId: String) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun packs(): List<String> = listOf("plain", "phosphor", "neon-grid", "beveled")

        private val OPTIONS by lazy { RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)) }
    }

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    /** A plain teal square for every app, drawn at once, so the golden never waits on icon loading. */
    private object SolidIcons : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap = ImageBitmap(sizePx, sizePx).also {
            Canvas(it).drawRect(Rect(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), Paint().apply { color = Color(0xFF00897B) })
        }
        override val generation: StateFlow<Int> = MutableStateFlow(0)
        override val drawsOwnTile: Boolean = false
    }

    @Test fun badgeSettingsPreview() {
        val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        val pack = (PackCatalog(read).load(packId) as PackLoad.Ok).pack
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                BadgeSettingsScreen(settings = BadgeSettings(), onApply = {}, onClose = {}, icons = SolidIcons)
            }
        }
        // AppImage loads off the main thread: give the bitmaps a moment to land.
        repeat(5) { Thread.sleep(50); rule.waitForIdle() }
        rule.onNodeWithTag("badges-preview").captureRoboImage("src/test/screenshots/badges-$packId.png", roborazziOptions = OPTIONS)
    }
}
