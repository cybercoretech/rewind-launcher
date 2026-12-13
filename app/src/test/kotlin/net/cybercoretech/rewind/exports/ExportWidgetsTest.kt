package net.cybercoretech.rewind.exports

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.pages.widgets.retro.BatteryState
import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ExportWidgetsTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun applied(kind: RetroWidget, battery: BatteryState? = null): View =
        buildExportViews(context, kind, BuiltInPacks.PLAIN, 250, 110, battery).apply(context, FrameLayout(context))

    private fun <T : View> View.all(type: Class<T>): List<T> = buildList {
        fun walk(v: View) {
            if (type.isInstance(v)) add(type.cast(v)!!)
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(this@all)
    }

    /** Tells the test AppWidgetManager that [id] is a widget of [cls], as a launcher's bind would. */
    private fun bind(id: Int, cls: Class<*>) = shadowOf(AppWidgetManager.getInstance(context)).putWidgetInfo(
        id, android.appwidget.AppWidgetProviderInfo().apply { provider = ComponentName(context, cls) },
    )

    @Test fun manifestDeclaresFourConfigurableExports() {
        val pm = context.packageManager
        val found = pm.queryBroadcastReceivers(
            Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName), PackageManager.GET_META_DATA,
        )
        assertEquals(4, found.size)
        for (r in found) {
            val xml = r.activityInfo.loadXmlMetaData(pm, AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            assertNotNull(r.activityInfo.name, xml)
            val attrs = mutableMapOf<String, String>()
            while (xml.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && xml.name == "appwidget-provider") {
                    for (i in 0 until xml.attributeCount) attrs[xml.getAttributeName(i)] = xml.getAttributeValue(i)
                }
            }
            assertEquals(r.activityInfo.name, ExportThemeActivity::class.java.name, attrs["configure"])
            // A real picture in widget pickers: the live layout has no still image until a theme is picked.
            assertNotNull("${r.activityInfo.name} previewImage", attrs["previewImage"])
            assertNull("${r.activityInfo.name} previewLayout", attrs["previewLayout"])
        }
    }

    @Test fun chooserListsThemesAndSavesThePick() {
        bind(42, LcdClockExportReceiver::class.java)
        val intent = Intent(context, ExportThemeActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 42)
        val scenario = ActivityScenario.launchActivityForResult<ExportThemeActivity>(intent)
        compose.onNodeWithText("Choose a theme").assertExists()
        compose.onNodeWithText("VHS").performClick()
        assertEquals("vhs", ExportThemes(context).packId(42))
        assertEquals(Activity.RESULT_OK, scenario.result.resultCode)
        assertEquals(42, scenario.result.resultData.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
    }

    @Test fun backFromChooserCancelsTheAdd() {
        bind(43, LcdClockExportReceiver::class.java)
        val intent = Intent(context, ExportThemeActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 43)
        val scenario = ActivityScenario.launchActivityForResult<ExportThemeActivity>(intent)
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        assertEquals(Activity.RESULT_CANCELED, scenario.result.resultCode)
        assertEquals(43, scenario.result.resultData.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
        assertNull(ExportThemes(context).packId(43))
    }

    @Test fun chooserIgnoresWidgetsThatAreNotRewinds() {
        val intent = Intent(context, ExportThemeActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 77)
        val scenario = ActivityScenario.launchActivityForResult<ExportThemeActivity>(intent)
        assertEquals(Activity.RESULT_CANCELED, scenario.result.resultCode)
        assertNull(ExportThemes(context).packId(77))
    }

    @Test fun choosingAThemeForABatteryStartsItsRefresh() {
        bind(45, BatteryExportReceiver::class.java)
        val intent = Intent(context, ExportThemeActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 45)
        ActivityScenario.launchActivityForResult<ExportThemeActivity>(intent)
        compose.onNodeWithText("Plain").performClick()
        val alarms = shadowOf(context.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms
        assertTrue(alarms.any { it.interval == android.app.AlarmManager.INTERVAL_FIFTEEN_MINUTES })
    }

    @Test fun landscapeSizeUsesMaxWidthAndMinHeight() {
        val o = android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 400)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 80); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 120)
        }
        assertEquals(250 to 120, widgetSizeDp(o, RetroWidget.LCD_CLOCK, landscape = false))
        assertEquals(400 to 80, widgetSizeDp(o, RetroWidget.LCD_CLOCK, landscape = true))
        assertEquals(250 to 60, widgetSizeDp(android.os.Bundle(), RetroWidget.LCD_CLOCK, landscape = false))
    }

    @Test fun batteryPercentFollowsTheLanguage() {
        val before = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr"))
            val texts = applied(RetroWidget.BATTERY, BatteryState(76, charging = false)).all(TextView::class.java).map { it.text.toString() }
            assertTrue(texts.toString(), "%76" in texts)
        } finally {
            java.util.Locale.setDefault(before)
        }
    }

    @Test fun analogCapIsDrawnOverTheHands() {
        val root = applied(RetroWidget.ANALOG_CLOCK) as ViewGroup
        val ids = (0 until root.childCount).map { root.getChildAt(it).id }
        val hands = ids.indexOf(net.cybercoretech.rewind.R.id.export_analog)
        val cap = ids.indexOf(net.cybercoretech.rewind.R.id.export_cap)
        assertTrue("cap after hands: $ids", hands >= 0 && cap > hands)
    }

    @Test fun manyWidgetsReadTheSetupOnce() {
        val manager = AppWidgetManager.getInstance(context)
        val ids = shadowOf(manager).createWidgets(LcdClockExportReceiver::class.java, net.cybercoretech.rewind.R.layout.export_lcd, 3)
        var reads = 0
        updateExports(context, manager, ids, RetroWidget.LCD_CLOCK) { reads++; null }
        assertEquals(1, reads)
    }

    @Test fun clockSetsBothHourFormats() {
        for (kind in listOf(RetroWidget.LCD_CLOCK, RetroWidget.FLIP_CLOCK)) {
            val clocks = applied(kind).all(TextClock::class.java)
            assertTrue("$kind has clocks", clocks.isNotEmpty())
            for (c in clocks) {
                assertNotNull("$kind 12h", c.format12Hour)
                assertNotNull("$kind 24h", c.format24Hour)
            }
        }
    }

    @Test fun flipDigitsFillTallCards() {
        // Fossify gave a 4 x 2 flip clock 252 x 216 dp: cards 115 dp wide; two digits should fill over half of one.
        val d = context.resources.displayMetrics.density
        val v = buildExportViews(context, RetroWidget.FLIP_CLOCK, BuiltInPacks.PLAIN, 252, 216, null).apply(context, FrameLayout(context))
        val hour = v.all(TextClock::class.java).first { it.id == net.cybercoretech.rewind.R.id.export_hour }
        val cardW = (252 - 16 - 6) / 2f
        assertTrue("hour text ${hour.textSize / d} dp", hour.textSize / d >= cardW * 0.5f)
    }

    @Test fun batteryShowsLevelAndReadsIt() {
        val v = applied(RetroWidget.BATTERY, BatteryState(76, charging = true))
        assertTrue(v.all(TextView::class.java).any { it.text.toString() == "76%" })
        assertTrue(v.all(View::class.java).any { it.contentDescription?.toString() == "Battery 76 %, charging" })
    }

    @Test fun deletedWidgetForgetsItsTheme() {
        ExportThemes(context).set(44, "arcade")
        context.sendBroadcast(
            Intent(AppWidgetManager.ACTION_APPWIDGET_DELETED)
                .setComponent(ComponentName(context, LcdClockExportReceiver::class.java))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 44),
        )
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(ExportThemes(context).packId(44))
    }
}
