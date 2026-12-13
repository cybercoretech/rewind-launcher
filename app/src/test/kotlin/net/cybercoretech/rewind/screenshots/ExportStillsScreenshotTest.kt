package net.cybercoretech.rewind.screenshots

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.util.TimeZone
import net.cybercoretech.rewind.exports.ExportThemeActivity
import net.cybercoretech.rewind.exports.buildExportViews
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.pages.widgets.retro.BatteryState
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Rewind's widgets as another launcher shows them: the four exported kinds (still image plus the system's own clocks,
 * or the battery's percentage) in five packs, and the "Choose a theme" screen. Time zone UTC, Robolectric's fixed clock.
 * Goldens: `src/test/screenshots/export-<pack>.png`, `export-chooser.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExportStillsScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val options = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F))
    private var zone: TimeZone? = null

    @Before fun utc() { zone = TimeZone.getDefault(); TimeZone.setDefault(TimeZone.getTimeZone("UTC")) }
    @After fun restore() = TimeZone.setDefault(zone)

    private fun stills(packId: String) {
        val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        val pack = (PackCatalog(read).load(packId) as PackLoad.Ok).pack
        val d = ctx.resources.displayMetrics.density
        val sizes = listOf(RetroWidget.FLIP_CLOCK to (250 to 110), RetroWidget.LCD_CLOCK to (250 to 60), RetroWidget.ANALOG_CLOCK to (110 to 110), RetroWidget.BATTERY to (130 to 60))
        val gap = (8 * d).toInt()
        val w = (250 * d).toInt() + 2 * gap
        val h = sizes.sumOf { (it.second.second * d).toInt() + gap } + gap
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(0xFF5A6B7A.toInt())
        var top = gap
        for ((kind, wh) in sizes) {
            val v = buildExportViews(ctx, kind, pack, wh.first, wh.second, BatteryState(76, charging = true)).apply(ctx, FrameLayout(ctx))
            clocks(v).forEach { it.refreshTime() } // a TextClock fills itself on attach; these views are never attached
            val pw = (wh.first * d).toInt(); val ph = (wh.second * d).toInt()
            v.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY))
            v.layout(0, 0, pw, ph)
            canvas.save(); canvas.translate(gap.toFloat(), top.toFloat()); v.draw(canvas); canvas.restore()
            top += ph + gap
        }
        out.captureRoboImage("src/test/screenshots/export-$packId.png", roborazziOptions = options)
    }

    private fun clocks(v: View): List<android.widget.TextClock> = when (v) {
        is android.widget.TextClock -> listOf(v)
        is android.view.ViewGroup -> (0 until v.childCount).flatMap { clocks(v.getChildAt(it)) }
        else -> emptyList()
    }

    @Test fun plain() = stills("plain")
    @Test fun phosphor() = stills("phosphor")
    @Test fun beveled() = stills("beveled")
    @Test fun vhs() = stills("vhs")
    @Test fun y2kChrome() = stills("y2k-chrome")

    @Test fun chooser() {
        org.robolectric.Shadows.shadowOf(AppWidgetManager.getInstance(ctx)).putWidgetInfo(
            7, android.appwidget.AppWidgetProviderInfo().apply { provider = android.content.ComponentName(ctx, net.cybercoretech.rewind.exports.FlipClockExportReceiver::class.java) },
        )
        ActivityScenario.launch<ExportThemeActivity>(
            Intent(ctx, ExportThemeActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 7),
        ).use {
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("src/test/screenshots/export-chooser.png", roborazziOptions = options)
        }
    }
}
