package net.cybercoretech.rewind.pages.widgets.retro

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
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import java.io.File
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.apps.notifications.PreviewSource
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.testing.Capturer
import net.cybercoretech.rewind.testing.Pixels
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.RewindTokens
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val PACKS2 = listOf("plain", "phosphor", "neon-grid", "beveled", "memphis", "mall-rat", "vhs", "lcd-pocket", "arcade", "y2k-chrome")

private fun pack2(id: String): ThemePack {
    val read = { path: String -> File("../theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
    return (PackCatalog(read).load(id) as PackLoad.Ok).pack
}

/** A player Rewind can drive in tests: what it reports, what it was told, and how many watch it. */
internal class FakeMedia(var reading: CassetteReading) : MediaAccess {
    val calls = mutableListOf<String>()
    var watching = 0
    private var listener: ((CassetteReading) -> Unit)? = null
    override fun watch(onChange: (CassetteReading) -> Unit): () -> Unit {
        watching++
        listener = onChange
        onChange(reading)
        return { watching--; listener = null }
    }
    fun emit(r: CassetteReading) { reading = r; listener?.invoke(r) }
    override fun play() { calls += "play" }
    override fun pause() { calls += "pause" }
    override fun previous() { calls += "previous" }
    override fun next() { calls += "next" }
    override fun openPlayer() { calls += "open" }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi")
class RetroWidgets2Test {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val cap by lazy { Capturer(rule) }
    private val opened = mutableListOf<String>()
    private var settingsOpened = 0

    private fun host(access: Boolean = true) = RetroHost(
        notificationAccess = access,
        label = { pkg, _ -> pkg.removePrefix("com.").replaceFirstChar { it.uppercase() } },
        shown = { pkg, _ -> pkg != "com.secret" },
        openNotification = { opened += it },
        openAccessSettings = { settingsOpened++ },
    )

    @Before fun setUp() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.app.Application>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        NotificationPreviews.recompute(emptyList())
    }

    @After fun clear() = NotificationPreviews.recompute(emptyList())

    private fun note(key: String, pkg: String, at: Long, title: String, text: String) =
        PreviewSource(key, pkg, 0, title, text, at, isOngoing = false, isGroupSummary = false, canShowBadge = true)

    private var visible by mutableStateOf(true)
    private var tokens: RewindTokens? = null

    private fun show(
        kind: RetroWidget, media: MediaAccess, access: Boolean = true, packId: String = "plain",
        w: Int = 240, h: Int = 130, reduced: Boolean = false, interactive: Boolean = true,
    ) {
        cap.setContent {
            CompositionLocalProvider(LocalRetroMedia provides media, LocalRetroHost provides host(access)) {
                RewindTheme(pack2(packId), plainFont = false, reducedMotion = reduced) {
                    tokens = RewindTheme.current.tokens
                    Box(Modifier.size(w.dp(), h.dp()).testTag("box")) {
                        RetroWidgetView(kind, visible = visible, modifier = Modifier.testTag("retro"), interactive = interactive)
                    }
                }
            }
        }
    }

    private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())

    // --- Cassette ---

    @Test fun cassetteShowsTitleAndArtist() {
        show(RetroWidget.CASSETTE, FakeMedia(CassetteReading.Tape("Africa", "Toto", playing = true)))
        rule.onNodeWithContentDescription("Now playing: Africa, Toto").assertExists()
    }

    @Test fun cassetteButtonsDriveTheSession() {
        val media = FakeMedia(CassetteReading.Tape("Africa", "Toto", playing = true))
        show(RetroWidget.CASSETTE, media)
        rule.onNodeWithContentDescription("Pause").performClick()
        rule.onNodeWithContentDescription("Next").performClick()
        rule.onNodeWithContentDescription("Previous").performClick()
        media.emit(CassetteReading.Tape("Africa", "Toto", playing = false))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Play").performClick()
        rule.onNodeWithContentDescription("Paused: Africa, Toto").performClick()
        assertEquals(listOf("pause", "next", "previous", "play", "open"), media.calls)
    }

    /** TalkBack never reads empty fields ("Now playing: , ") and says when the tape is paused. */
    @Test fun cassetteReadsUntitledAndPausedCleanly() {
        val media = FakeMedia(CassetteReading.Tape("", "", playing = false))
        show(RetroWidget.CASSETTE, media)
        rule.onNodeWithContentDescription("Paused: Untitled tape").assertExists()
        media.emit(CassetteReading.Tape("Africa", "", playing = true))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Now playing: Africa").assertExists()
    }

    /** The playing app's screen opens even while that app is in the background (Android 14+ start rules). */
    @Test fun openPlayerAllowsBackgroundStart() {
        val wanted = android.app.ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()
        val got = backgroundStartOptions()!!
        assertEquals(wanted.keySet(), got.keySet())
        @Suppress("DEPRECATION")
        for (k in wanted.keySet()) assertEquals(k, wanted.get(k), got.get(k))
    }

    @Test fun cassetteWithoutSessionIsNoTape() {
        show(RetroWidget.CASSETTE, FakeMedia(CassetteReading.NoTape))
        rule.onNodeWithText("NO TAPE").assertExists()
        rule.onNodeWithContentDescription("Play").assertIsNotEnabled()
    }

    @Test fun cassetteWithoutAccessOffersSettings() {
        val media = FakeMedia(CassetteReading.Tape("Africa", "Toto", playing = true))
        show(RetroWidget.CASSETTE, media, access = false)
        rule.onNodeWithText("Allow notification access").performClick()
        assertEquals(1, settingsOpened)
        assertEquals("nothing is read without access", 0, media.watching)
    }

    @Test fun cassetteWithAccessRevokedByTheSystemOffersSettings() {
        show(RetroWidget.CASSETTE, FakeMedia(CassetteReading.NoAccess))
        rule.onNodeWithText("Allow notification access").assertExists()
    }

    @Test fun cassetteWatchesOnlyWhileActive() {
        val media = FakeMedia(CassetteReading.NoTape)
        visible = false
        show(RetroWidget.CASSETTE, media)
        assertEquals(0, media.watching)
        visible = true
        rule.waitForIdle()
        assertEquals(1, media.watching)
        visible = false
        rule.waitForIdle()
        assertEquals(0, media.watching)
    }

    @Test fun pickerPreviewNeverWatchesMedia() {
        val media = FakeMedia(CassetteReading.Tape("Africa", "Toto", playing = true))
        show(RetroWidget.CASSETTE, media, interactive = false)
        assertEquals(0, media.watching)
    }

    /** With reduced motion the reels stand still while playing; without it they turn. */
    /** The reels turn only while playing, in sight, without reduced motion, and never in the picker's preview. */
    @Test fun reelsTurnOnlyWhilePlayingInSightWithoutReducedMotion() {
        assertTrue(reelsTurn(playing = true, active = true, reducedMotion = false, preview = false))
        assertTrue(!reelsTurn(playing = false, active = true, reducedMotion = false, preview = false))
        assertTrue(!reelsTurn(playing = true, active = false, reducedMotion = false, preview = false))
        assertTrue(!reelsTurn(playing = true, active = true, reducedMotion = true, preview = false))
        assertTrue(!reelsTurn(playing = true, active = true, reducedMotion = false, preview = true))
    }

    // --- Pager ---

    private val three = listOf(
        note("k1", "com.mail", 5, "Bob", "lunch?"),
        note("k2", "com.chat", 9, "Ann", "on my way"),
        note("k3", "com.sms", 7, "Mum", "call me"),
        note("k4", "com.secret", 20, "X", "hidden"),
    )

    @Test fun pagerShowsNewestAndSteps() {
        NotificationPreviews.recompute(three)
        show(RetroWidget.PAGER, FakeMedia(CassetteReading.NoTape), w = 240, h = 70)
        rule.onNodeWithContentDescription("Chat, Ann: on my way, 1 of 3").assertExists()
        rule.onNodeWithContentDescription("Older").performClick()
        rule.onNodeWithContentDescription("Sms, Mum: call me, 2 of 3").assertExists()
        rule.onNodeWithContentDescription("Older").performClick()
        rule.onNodeWithContentDescription("Older").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Newer").performClick()
        rule.onNodeWithContentDescription("Sms, Mum: call me, 2 of 3").assertExists()
    }

    @Test fun pagerTapOpensThatNotification() {
        NotificationPreviews.recompute(three)
        show(RetroWidget.PAGER, FakeMedia(CassetteReading.NoTape), w = 240, h = 70)
        rule.onNodeWithContentDescription("Older").performClick()
        rule.onNodeWithContentDescription("Sms, Mum: call me, 2 of 3").performClick()
        assertEquals(listOf("k3"), opened)
    }

    @Test fun pagerWithoutSenderReadsCleanly() {
        NotificationPreviews.recompute(listOf(note("k9", "com.chat", 9, "", "hello")))
        show(RetroWidget.PAGER, FakeMedia(CassetteReading.NoTape), w = 240, h = 70)
        rule.onNodeWithContentDescription("Chat: hello, 1 of 1").assertExists()
    }

    @Test fun pagerEmptyAndNoAccess() {
        show(RetroWidget.PAGER, FakeMedia(CassetteReading.NoTape), w = 240, h = 70)
        rule.onNodeWithText("NO MESSAGES").assertExists()
    }

    @Test fun pagerWithoutAccessOffersSettings() {
        NotificationPreviews.recompute(three)
        show(RetroWidget.PAGER, FakeMedia(CassetteReading.NoTape), access = false, w = 240, h = 70)
        rule.onNodeWithText("Allow notification access").performClick()
        assertEquals(1, settingsOpened)
    }

    @Test fun pagerUpdatesWhenANewMessageArrives() {
        NotificationPreviews.recompute(three)
        show(RetroWidget.PAGER, FakeMedia(CassetteReading.NoTape), w = 240, h = 70)
        NotificationPreviews.recompute(three + note("k5", "com.bank", 30, "Bank", "paid"))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Bank, Bank: paid, 1 of 4").assertExists()
    }

    // --- every pack ---

    private fun near(px: Pixels, c: Color): Int {
        val (r, g, b) = Triple(c.red * 255, c.green * 255, c.blue * 255)
        var n = 0
        for (y in 0 until px.height) for (x in 0 until px.width) {
            val p = px[x, y]
            if (maxOf(kotlin.math.abs(p.red * 255 - r), kotlin.math.abs(p.green * 255 - g), kotlin.math.abs(p.blue * 255 - b)) <= 40f) n++
        }
        return n
    }

    private var shownPack by mutableStateOf("plain")
    private var shownKind by mutableStateOf(RetroWidget.CASSETTE)

    @Test fun newWidgetsDrawTheirColoursInEveryPack() {
        NotificationPreviews.recompute(three)
        val media = FakeMedia(CassetteReading.Tape("Africa", "Toto", playing = false))
        cap.setContent {
            CompositionLocalProvider(LocalRetroMedia provides media, LocalRetroHost provides host()) {
                RewindTheme(pack2(shownPack), plainFont = false, reducedMotion = true) {
                    tokens = RewindTheme.current.tokens
                    val (w, h) = if (shownKind == RetroWidget.CASSETTE) 320 to 200 else 320 to 90 // about their default 4 x 2 and 4 x 1 tiles
                    Box(Modifier.size(w.dp(), h.dp()).testTag("box")) {
                        androidx.compose.runtime.key(shownPack, shownKind) { RetroWidgetView(shownKind, visible = true) }
                    }
                }
            }
        }
        for (id in PACKS2) for (kind in listOf(RetroWidget.CASSETTE, RetroWidget.PAGER)) {
            shownPack = id
            shownKind = kind
            rule.waitForIdle()
            val px = cap.capture(rule.onNodeWithTag("box"))
            val t = tokens!!
            val wanted = when (kind) {
                RetroWidget.CASSETTE -> listOf("shell" to t.widgetInk(t.accent), "reels" to t.widgetInk(t.accentAlt), "label" to t.surfaceText)
                else -> listOf("screen" to t.background, "text" to t.text)
            }
            for ((what, c) in wanted) {
                val n = near(px, c)
                assertTrue("$id $kind $what: only $n pixels", n >= 30)
            }
            // Any text the widget draws on its screen reaches 4.5:1.
            if (kind == RetroWidget.PAGER) {
                val ratio = net.cybercoretech.rewind.theme.Contrast.ratio(t.text.toArgb() and 0xFFFFFF, t.background.toArgb() and 0xFFFFFF)
                assertTrue("$id pager text $ratio", ratio >= 4.5)
            }
        }
    }
}
