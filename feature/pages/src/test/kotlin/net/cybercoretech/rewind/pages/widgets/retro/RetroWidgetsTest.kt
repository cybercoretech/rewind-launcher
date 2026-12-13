package net.cybercoretech.rewind.pages.widgets.retro

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDateTime
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.pages.widgets.WidgetFrame
import net.cybercoretech.rewind.testing.Capturer
import net.cybercoretech.rewind.testing.Pixels
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.RewindTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val PACKS = listOf("plain", "phosphor", "neon-grid", "beveled", "memphis", "mall-rat", "vhs", "lcd-pocket", "arcade", "y2k-chrome")

private fun pack(id: String): ThemePack {
    val read = { path: String -> File("../theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
    return (PackCatalog(read).load(id) as PackLoad.Ok).pack
}

private fun Color.rgb() = toArgb() and 0xFFFFFF

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi") // 1 dp == 1 px
class RetroWidgetsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val cap by lazy { Capturer(rule) }
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        Settings.System.putString(ctx.contentResolver, Settings.System.TIME_12_24, "12")
    }

    // --- ink ---

    /** Every pack's tokens, from one composition (a test may set content once). */
    private fun allTokens(): Map<String, RewindTokens> {
        val out = HashMap<String, RewindTokens>()
        rule.setContent {
            for (id in PACKS) RewindTheme(pack(id), plainFont = false, reducedMotion = false) { out[id] = RewindTheme.current.tokens }
        }
        rule.waitForIdle()
        return out
    }

    @Test fun inkKeepsATokenThatReaches3To1AndElseFallsBackToSurfaceText() {
        val y2k = allTokens().getValue("y2k-chrome")
        // Y2K Chrome's ice-blue accent is about 1:1 on its silver panel: it falls back.
        assertEquals(y2k.surfaceText, y2k.widgetInk(y2k.accent))
        // Its surface text always passes, so it is kept.
        assertEquals(y2k.surfaceText, y2k.widgetInk(y2k.surfaceText))
    }

    @Test fun inkAlwaysReaches3To1InEveryPack() {
        val all = allTokens()
        for (id in PACKS) {
            val t = all.getValue(id)
            for (c in listOf(t.accent, t.accentAlt, t.glow, t.surfaceText)) {
                val r = Contrast.ratio(t.widgetInk(c).rgb(), t.surface.rgb())
                assertTrue("$id ${Integer.toHexString(c.rgb())} -> $r", r >= 3.0)
            }
        }
    }

    // --- drawing ---

    private val now = LocalDateTime.of(2026, 12, 12, 22, 42)

    private class Shown(val pack: String, val kind: RetroWidget, val w: Int, val h: Int)
    private var shown by mutableStateOf<Shown?>(null)
    private var shownTokens: RewindTokens? = null

    /** Shows [kind] in pack [id] at [w] x [h] dp: the first call sets the content, later ones only change state. */
    private fun show(id: String, kind: RetroWidget, w: Int, h: Int) {
        val first = shown == null
        shown = Shown(id, kind, w, h)
        if (first) cap.setContent {
            val s = shown!!
            CompositionLocalProvider(LocalRetroNow provides { now }) {
                RewindTheme(pack(s.pack), plainFont = false, reducedMotion = false) {
                    shownTokens = RewindTheme.current.tokens
                    Box(Modifier.size(s.w.dp, s.h.dp).testTag("box")) {
                        androidx.compose.runtime.key(s.pack, s.kind) {
                            RetroWidgetView(s.kind, visible = true, modifier = Modifier.testTag("retro"))
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    /** Pixels that stand out from the panel by at least 3:1: what the eye can read. */
    private fun inkPixels(px: Pixels, surface: Color): Int {
        var n = 0
        for (y in 0 until px.height) for (x in 0 until px.width) {
            if (Contrast.ratio(px[x, y].rgb(), surface.rgb()) >= 3.0) n++
        }
        return n
    }

    private fun sizeOf(kind: RetroWidget) = when (kind) {
        RetroWidget.FLIP_CLOCK -> 200 to 100
        RetroWidget.LCD_CLOCK -> 200 to 50
        RetroWidget.ANALOG_CLOCK -> 100 to 100
        RetroWidget.BATTERY -> 160 to 60 // about a 2 x 1 tile: the percentage beside it needs room
        RetroWidget.CASSETTE -> 240 to 130
        RetroWidget.PAGER -> 240 to 70
    }

    @Test fun everyWidgetIsVisibleInEveryPack() {
        // Batch 1's kinds; the Cassette and Pager need a player and messages (RetroWidgets2Test).
        for (id in PACKS) for (kind in RetroWidget.entries - RetroWidget.CASSETTE - RetroWidget.PAGER) {
            val (w, h) = sizeOf(kind)
            show(id, kind, w, h)
            val px = cap.capture(rule.onNodeWithTag("box"))
            val n = inkPixels(px, shownTokens!!.surface)
            assertTrue("$id $kind: only $n readable pixels", n > w * h / 40)
        }
    }

    /** Pixels within a small distance of [c]: anti-aliased edges aside, where that colour was drawn. */
    private fun near(px: Pixels, c: Color): Int {
        val (r, g, b) = Triple(c.red * 255, c.green * 255, c.blue * 255)
        var n = 0
        for (y in 0 until px.height) for (x in 0 until px.width) {
            val p = px[x, y]
            if (maxOf(kotlin.math.abs(p.red * 255 - r), kotlin.math.abs(p.green * 255 - g), kotlin.math.abs(p.blue * 255 - b)) <= 40f) n++
        }
        return n
    }

    /** Review I1: each widget's own colours are drawn (not just the always-readable panel text), in every pack. */
    @Test fun eachWidgetDrawsItsOwnColoursInEveryPack() {
        @Suppress("DEPRECATION") app.sendStickyBroadcast(battery(76, charging = false))
        for (id in PACKS) for (kind in RetroWidget.entries) {
            val (w, h) = sizeOf(kind)
            show(id, kind, w, h)
            val px = cap.capture(rule.onNodeWithTag("box"))
            val t = shownTokens!!
            val wanted = when (kind) {
                RetroWidget.FLIP_CLOCK -> listOf("digits" to t.text, "cards" to t.background)
                RetroWidget.LCD_CLOCK -> listOf("segments" to t.widgetInk(t.accent))
                RetroWidget.ANALOG_CLOCK -> listOf("rim" to t.widgetInk(t.accent), "cap" to t.widgetInk(t.accentAlt))
                RetroWidget.BATTERY -> listOf("fill" to batteryFill(t, BatteryState(76, charging = false)))
                // Batch 2: checked in RetroWidgets2Test with a fake player and fake notifications.
                RetroWidget.CASSETTE, RetroWidget.PAGER -> emptyList()
            }
            for ((what, c) in wanted) {
                val n = near(px, c)
                assertTrue("$id $kind $what: only $n pixels", n >= 30)
            }
        }
    }

    /** Review I2: with reduced motion a changed flip card is drawn at once, without the fold; without it, it folds. */
    @Test fun flipClockChangesInPlaceWithReducedMotion() {
        var t by mutableStateOf(now)
        var reduced by mutableStateOf(true)
        cap.setContent {
            CompositionLocalProvider(LocalRetroNow provides { t }) {
                RewindTheme(pack("plain"), plainFont = false, reducedMotion = reduced) {
                    Box(Modifier.size(200.dp, 100.dp).testTag("box")) {
                        RetroWidgetView(RetroWidget.FLIP_CLOCK, visible = true, modifier = Modifier)
                    }
                }
            }
        }
        fun changeAndCompare(): Boolean {
            rule.mainClock.autoAdvance = false
            t = t.plusMinutes(1)
            app.sendBroadcast(Intent(Intent.ACTION_TIME_TICK))
            // Deliver the tick before moving the clock, so the frames below come after the change.
            shadowOf(android.os.Looper.getMainLooper()).idle()
            rule.mainClock.advanceTimeBy(64)
            val mid = cap.capture(rule.onNodeWithTag("box"))
            rule.mainClock.advanceTimeBy(1_000)
            val end = cap.capture(rule.onNodeWithTag("box"))
            rule.mainClock.autoAdvance = true
            var diff = 0
            for (y in 0 until end.height) for (x in 0 until end.width) if (mid[x, y] != end[x, y]) diff++
            return diff == 0
        }
        assertTrue("reduced motion: the new time is drawn at once", changeAndCompare())
        reduced = false
        rule.waitForIdle()
        assertTrue("without reduced motion the card folds in", !changeAndCompare())
    }

    /** Review I3: with Rewind stopped (behind another app) nothing listens, even on a page in sight. */
    @Test fun nothingListensWhileStopped() {
        val owner = object : androidx.lifecycle.LifecycleOwner {
            val registry = androidx.lifecycle.LifecycleRegistry(this)
            override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
        }
        owner.registry.currentState = androidx.lifecycle.Lifecycle.State.RESUMED
        cap.setContent {
            CompositionLocalProvider(LocalRetroNow provides { now }, androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                RewindTheme(pack("plain"), plainFont = false, reducedMotion = false) {
                    Box(Modifier.size(100.dp, 100.dp)) {
                        RetroWidgetView(RetroWidget.BATTERY, visible = true, modifier = Modifier)
                        RetroWidgetView(RetroWidget.ANALOG_CLOCK, visible = true, modifier = Modifier)
                    }
                }
            }
        }
        assertEquals(1, batteryReceivers())
        assertEquals(1, tickReceivers())
        rule.runOnUiThread { owner.registry.currentState = androidx.lifecycle.Lifecycle.State.CREATED }
        rule.waitForIdle()
        assertEquals(0, batteryReceivers())
        assertEquals(0, tickReceivers())
        rule.runOnUiThread { owner.registry.currentState = androidx.lifecycle.Lifecycle.State.STARTED }
        rule.waitForIdle()
        assertEquals(1, batteryReceivers())
        assertEquals(1, tickReceivers())
    }

    @Test fun clocksReadTheTimeAndBatteryItsLevel() {
        for (kind in listOf(RetroWidget.FLIP_CLOCK, RetroWidget.LCD_CLOCK, RetroWidget.ANALOG_CLOCK)) {
            show("plain", kind, 200, 100)
            val cd = rule.onNodeWithTag("retro").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
            assertEquals(kind.name, listOf("10:42 PM"), cd)
        }
        @Suppress("DEPRECATION") app.sendStickyBroadcast(battery(76, charging = true))
        show("plain", RetroWidget.BATTERY, 100, 50)
        val cd = rule.onNodeWithTag("retro").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        assertEquals(listOf("Battery 76 %, charging"), cd)
    }

    @Test fun twentyFourHourPhonesGet24HourClocks() {
        Settings.System.putString(app.contentResolver, Settings.System.TIME_12_24, "24")
        show("plain", RetroWidget.LCD_CLOCK, 200, 50)
        val cd = rule.onNodeWithTag("retro").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        assertEquals(listOf("22:42"), cd)
    }

    private fun battery(level: Int, charging: Boolean) = Intent(Intent.ACTION_BATTERY_CHANGED)
        .putExtra(BatteryManager.EXTRA_LEVEL, level)
        .putExtra(BatteryManager.EXTRA_SCALE, 100)
        .putExtra(
            BatteryManager.EXTRA_STATUS,
            if (charging) BatteryManager.BATTERY_STATUS_CHARGING else BatteryManager.BATTERY_STATUS_DISCHARGING,
        )

    @Test fun batterySegmentsFollowTheLevelRoundingUp() {
        assertEquals(0, litSegments(0))
        assertEquals(1, litSegments(1))
        assertEquals(8, litSegments(76))
        assertEquals(10, litSegments(100))
    }

    @Test fun batteryFillColourIsLowOrChargingOrNormal() {
        val t = allTokens().getValue("plain")
        assertEquals(t.widgetInk(t.accent), batteryFill(t, BatteryState(50, charging = false)))
        assertEquals(t.widgetInk(t.accentAlt), batteryFill(t, BatteryState(15, charging = false)))
        assertEquals(t.widgetInk(t.glow), batteryFill(t, BatteryState(15, charging = true)))
    }

    private fun batteryReceivers() = shadowOf(app).registeredReceivers.count { it.intentFilter.hasAction(Intent.ACTION_BATTERY_CHANGED) }
    private fun tickReceivers() = shadowOf(app).registeredReceivers.count { it.intentFilter.hasAction(Intent.ACTION_TIME_TICK) }

    @Test fun nothingListensWhileHidden() {
        var visible by mutableStateOf(false)
        cap.setContent {
            CompositionLocalProvider(LocalRetroNow provides { now }) {
                RewindTheme(pack("plain"), plainFont = false, reducedMotion = false) {
                    Box(Modifier.size(100.dp, 100.dp)) {
                        RetroWidgetView(RetroWidget.BATTERY, visible = visible, modifier = Modifier)
                        RetroWidgetView(RetroWidget.ANALOG_CLOCK, visible = visible, modifier = Modifier)
                    }
                }
            }
        }
        assertEquals(0, batteryReceivers())
        assertEquals(0, tickReceivers())
        visible = true
        rule.waitForIdle()
        assertEquals(1, batteryReceivers())
        assertEquals(1, tickReceivers())
        visible = false
        rule.waitForIdle()
        assertEquals(0, batteryReceivers())
        assertEquals(0, tickReceivers())
    }

    @Test fun clockMovesOnAtTheMinuteTick() {
        var t = now
        cap.setContent {
            CompositionLocalProvider(LocalRetroNow provides { t }) {
                RewindTheme(pack("plain"), plainFont = false, reducedMotion = true) {
                    Box(Modifier.size(200.dp, 50.dp)) { RetroWidgetView(RetroWidget.LCD_CLOCK, visible = true, modifier = Modifier.testTag("retro")) }
                }
            }
        }
        t = now.plusMinutes(1)
        app.sendBroadcast(Intent(Intent.ACTION_TIME_TICK))
        rule.waitForIdle()
        val cd = rule.onNodeWithTag("retro").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        assertEquals(listOf("10:43 PM"), cd)
    }

    @Test fun unknownRewindKindShowsUnavailable() {
        cap.setContent {
            RewindTheme(pack("plain"), plainFont = false, reducedMotion = false) {
                Box(Modifier.size(200.dp, 100.dp)) {
                    WidgetFrame(WidgetRef(-7, "rewind:walkman", 0), visible = true, onSetUp = {}, onRemove = {})
                }
            }
        }
        rule.onNodeWithTag("widget-unavailable").assertExists()
    }
}
