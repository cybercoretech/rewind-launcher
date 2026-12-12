package net.cybercoretech.rewind.screenshots

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.WIDGET_UNBOUND
import net.cybercoretech.rewind.model.WidgetItem
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.list.ListPage
import net.cybercoretech.rewind.pages.widgets.LocalWidgetViews
import net.cybercoretech.rewind.pages.widgets.WidgetViews
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.widgets.WidgetPickerSheet
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Widgets on a Grid page and in a List page's strip, and the widget picker, in the Plain pack. A fake host draws
 * each bound widget as a labelled block, so the goldens show placement and size, not a real provider.
 * Goldens: `src/test/screenshots/widgets-grid.png`, `widgets-list.png`, `widget-picker.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val options = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F))

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private object SolidIcons : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap = ImageBitmap(sizePx, sizePx).also {
            Canvas(it).drawRect(Rect(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), Paint().apply { color = Color(0xFF00897B) })
        }
        override val generation: StateFlow<Int> = MutableStateFlow(0)
        override val drawsOwnTile: Boolean = false
    }

    /** Each widget is a grey block naming its id. */
    private object BlockViews : WidgetViews {
        override fun hasProvider(id: Int) = true
        override fun createView(context: Context, id: Int): View = TextView(context).apply {
            text = "Widget $id"
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
            setBackgroundColor(0xFF455A64.toInt())
        }
        override fun setSize(view: View, size: DpSize) = Unit
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val entries = listOf("Phone", "Camera", "Maps", "Mail").map { AppEntry(key(it.lowercase()), it, ProfileKind.PERSONAL) }
    private val apps = entries.associateBy { it.key }
    private val clock = ZonedDateTime.of(2026, 12, 3, 10, 42, 0, 0, ZoneId.of("UTC"))

    private fun shoot(name: String, content: @Composable () -> Unit) {
        val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        val pack = (PackCatalog(read).load("plain") as PackLoad.Ok).pack
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                CompositionLocalProvider(LocalWidgetViews provides BlockViews) {
                    Box(Modifier.fillMaxSize().background(Color(0xFF202124))) { content() }
                }
            }
        }
        repeat(5) { Thread.sleep(50); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
    }

    @Test fun gridPage() = shoot("widgets-grid") {
        val content = GridContent(
            items = listOf(
                WidgetItem("w1", Cell(0, 0, 10, 4), WidgetRef(1, "com.w/.Clock", 0)),
                WidgetItem("w2", Cell(0, 4, 6, 4), WidgetRef(WIDGET_UNBOUND, "com.w/.Notes", 0)),
            ) + entries.mapIndexed { i, e -> AppItem("a$i", Cell(i * 2, 10), e.key) },
        )
        GridPage(content = content, apps = apps, editing = false, onLaunch = { _, _ -> }, onOpenFolder = {}, onEditEvent = {}, icons = SolidIcons, pickerApps = entries)
    }

    @Test fun listPage() = shoot("widgets-list") {
        ListPage(
            content = ListContent(entries.map { it.key }), apps = apps, visible = entries, previews = emptyMap(),
            onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> }, clock = { clock }, is24Hour = true, icons = SolidIcons,
            widgets = listOf(
                StripWidget("s1", WidgetRef(1, "com.w/.Clock", 0), 3),
                StripWidget("s2", WidgetRef(WIDGET_UNBOUND, "com.w/.Notes", 0), 2),
            ),
        )
    }

    @Test fun picker() = shoot("widget-picker") {
        val user = android.os.Process.myUserHandle()
        fun p(pkg: String, cls: String, label: String, app: String, w: Int, h: Int) = ProviderEntry(ComponentName(pkg, "$pkg.$cls"), user, label, app, 0, w, h)
        WidgetPickerSheet(
            providers = listOf(
                p("com.clock", "Big", "Big clock", "Clock", 250, 110),
                p("com.clock", "Small", "Small clock", "Clock", 70, 60),
                p("com.notes", "List", "Note list", "Notes", 180, 250),
                p("com.weather", "Today", "Today", "Weather", 320, 110),
            ),
            cellDp = 82f to 120f, preview = { _, _ -> null }, busy = false, onPick = {}, onClose = {},
        )
    }
}
