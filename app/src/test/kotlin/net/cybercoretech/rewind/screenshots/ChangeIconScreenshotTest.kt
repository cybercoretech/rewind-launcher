package net.cybercoretech.rewind.screenshots

import android.graphics.drawable.ColorDrawable
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import net.cybercoretech.rewind.ThemedIconLoader
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.IconOverride
import net.cybercoretech.rewind.settings.ChangeIconSheet
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.icons.ThemedIcons
import net.cybercoretech.rewind.theme.ui.packBackdrop
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Change icon picker on Rewind's glyphs in the Neon Grid pack: the README's change-icon picture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h860dp-xxhdpi")
class ChangeIconScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val app = AppEntry(AppKey("com.fake.camera", "Main", 0), "Camera", ProfileKind.PERSONAL)

    @Before fun animationsOff() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @Suppress("DiscouragedApi")
    @Test fun changeIcon() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val pack = when (val load = PackCatalog { File("../feature/theme/src/main/assets/$it").readText() }.load("neon-grid")) {
            is PackLoad.Ok -> load.pack
            else -> error("neon-grid did not load: $load")
        }
        val themed = ThemedIcons(
            system = { _, _ -> ColorDrawable(0xFF039BE5.toInt()) },
            glyphDrawable = { name -> ctx.resources.getIdentifier("rw_glyph_$name", "drawable", ctx.packageName).takeIf { it != 0 }?.let(ctx::getDrawable) },
            filter = emptyMap(),
            roles = { emptyMap() },
            external = null,
        )
        val current = IconOverride(app.key, ICON_REWIND, "camera")
        val icons = ThemedIconLoader(themed).apply { select(pack, IconChoice.Rewind, mapOf(app.key to current)) }
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) {
                    Box(Modifier.fillMaxSize().packBackdrop(RewindTheme.current)) {
                        ChangeIconSheet(app, current, emptyList(), { emptyList() }, { null }, icons, {}, {}, {})
                    }
                }
            }
        }
        repeat(10) { Thread.sleep(80); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("src/test/screenshots/change-icon.png", roborazziOptions = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)))
    }
}
