package net.cybercoretech.rewind.pages

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppImageGenerationTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Before fun animationsOff() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @Test
    fun iconLoadersNeverChangeByDefault() {
        assertSame(IconLoader.None.generation, IconLoader { _, _ -> null }.generation)
        assertEquals(0, IconLoader.None.generation.value)
    }

    @Test
    fun appImageReloadsWhenTheGenerationBumps() {
        val loads = AtomicInteger()
        val generation = MutableStateFlow(0)
        val loader = object : IconLoader {
            override fun load(key: AppKey, sizePx: Int): ImageBitmap? { loads.incrementAndGet(); return null }
            override val generation: StateFlow<Int> = generation
        }
        rule.setContent {
            RewindTheme(BuiltInPacks.PLAIN, plainFont = false, reducedMotion = false) {
                AppImage(AppKey("p", "p.Main", 0L), 48.dp, loader)
            }
        }
        rule.waitUntil(5_000) { loads.get() == 1 }

        generation.value = 1
        rule.waitUntil(5_000) { loads.get() == 2 }
        assertEquals(2, loads.get())
    }
}
