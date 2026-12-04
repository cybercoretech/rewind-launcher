package net.cybercoretech.rewind.pages

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.ZoneOffset
import java.time.ZonedDateTime
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.pages.list.ListHeader
import net.cybercoretech.rewind.pages.list.WaveScroller
import net.cybercoretech.rewind.theme.IndicatorStyle
import net.cybercoretech.rewind.theme.ScrollerStyle
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The theme pack drives pages and widgets: label colours, indicator styles, scroller styles and the Phosphor cursor. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemedPagesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOn() {
        // The system animator scale must not count as reduced motion here.
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    private fun pack(id: String): ThemePack {
        val read = { path: String -> File("../theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        return (PackCatalog(read).load(id) as PackLoad.Ok).pack
    }

    private val clock = { ZonedDateTime.of(2026, 12, 3, 9, 41, 0, 0, ZoneOffset.UTC) }

    private fun labelColor(node: SemanticsNodeInteraction): Color {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first().layoutInput.style.color
    }

    private fun appIconUnder(id: String) {
        rule.setContent {
            RewindTheme(pack(id), plainFont = false, reducedMotion = false) {
                AppIcon(
                    key = AppKey("com.x", "Main", 0), label = "Notes", iconSize = 48.dp,
                    showLabel = true, available = true, icons = IconLoader.None, onTap = {},
                )
            }
        }
    }

    @Test fun labelsUseTokenText() {
        appIconUnder("beveled")
        assertEquals(Color(0xFFFFFFFF), labelColor(rule.onNodeWithText("Notes")))
    }

    private fun labelShadow(node: SemanticsNodeInteraction): androidx.compose.ui.graphics.Shadow? {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first().layoutInput.style.shadow
    }

    @Test fun labelsOnPanelsHaveNoHaloButHomeLabelsDo() {
        rule.setContent {
            RewindTheme(pack("beveled"), plainFont = false, reducedMotion = false) {
                androidx.compose.foundation.layout.Column {
                    AppIcon(
                        key = AppKey("com.x", "Main", 0), label = "Home", iconSize = 48.dp,
                        showLabel = true, available = true, icons = IconLoader.None, onTap = {},
                    )
                    AppIcon(
                        key = AppKey("com.y", "Main", 0), label = "Panel", iconSize = 48.dp,
                        showLabel = true, available = true, icons = IconLoader.None, onTap = {}, onPanel = true,
                    )
                }
            }
        }
        assertEquals(HomeShadowColor, labelShadow(rule.onNodeWithText("Home"))?.color)
        assertEquals(null, labelShadow(rule.onNodeWithText("Panel")))
    }

    @Test fun phosphorLabelsUseItsGreen() {
        appIconUnder("phosphor")
        assertEquals(Color(0xFF7DFF9B), labelColor(rule.onNodeWithText("Notes")))
    }

    @Test fun folderTileLabelUsesTokenText() {
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = false, reducedMotion = false) {
                net.cybercoretech.rewind.pages.grid.FolderTile(
                    folder = net.cybercoretech.rewind.model.FolderItem("f", net.cybercoretech.rewind.model.Cell(0, 0), "Tools", emptyList()),
                    visible = emptyList(), iconSize = 48.dp, showLabel = true, icons = IconLoader.None, onTap = {},
                )
            }
        }
        assertEquals(Color(0xFF7DFF9B), labelColor(rule.onNodeWithText("Tools")))
    }

    @Test fun searchFieldTextUsesThePackBodyFont() {
        lateinit var body: androidx.compose.ui.text.font.FontFamily
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = false, reducedMotion = false) {
                body = RewindTheme.current.body
                net.cybercoretech.rewind.pages.drawer.SearchField(query = "abc", onQueryChange = {}, onSearch = {})
            }
        }
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag("drawer-search").fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertNotEquals(androidx.compose.ui.text.font.FontFamily.Default, body)
        assertEquals(body, results.first().layoutInput.style.fontFamily)
    }

    private fun fontOf(node: SemanticsNodeInteraction): androidx.compose.ui.text.font.FontFamily? {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first().layoutInput.style.fontFamily
    }

    @Test fun favouriteRowLabelAndDateUseThePackBodyFont() {
        lateinit var body: androidx.compose.ui.text.font.FontFamily
        val key = AppKey("com.x", "Main", 0)
        val entry = net.cybercoretech.rewind.catalog.AppEntry(key, "Notes", net.cybercoretech.rewind.catalog.ProfileKind.PERSONAL)
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = false, reducedMotion = true) {
                body = RewindTheme.current.body
                net.cybercoretech.rewind.pages.list.ListPage(
                    content = net.cybercoretech.rewind.model.ListContent(listOf(key)), apps = mapOf(key to entry), visible = listOf(entry),
                    previews = emptyMap(), onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> }, clock = clock, is24Hour = true,
                )
            }
        }
        assertNotEquals(androidx.compose.ui.text.font.FontFamily.Default, body)
        assertEquals(body, fontOf(rule.onAllNodesWithText("Notes").onFirst()))
        assertEquals(body, fontOf(rule.onNodeWithTag("header-date")))
    }

    @Test fun previewLineAndCountUseThePackBodyFont() {
        lateinit var body: androidx.compose.ui.text.font.FontFamily
        val key = AppKey("com.x", "Main", 0)
        val entry = net.cybercoretech.rewind.catalog.AppEntry(key, "Notes", net.cybercoretech.rewind.catalog.ProfileKind.PERSONAL)
        val preview = net.cybercoretech.rewind.apps.notifications.NotificationPreview("k", "Ana", "Lunch?", count = 3)
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = false, reducedMotion = true) {
                body = RewindTheme.current.body
                net.cybercoretech.rewind.pages.list.ListPage(
                    content = net.cybercoretech.rewind.model.ListContent(listOf(key)), apps = mapOf(key to entry), visible = listOf(entry),
                    previews = mapOf(net.cybercoretech.rewind.apps.notifications.NotificationPreviews.key("com.x", 0) to preview),
                    onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> }, clock = clock, is24Hour = true,
                )
            }
        }
        assertNotEquals(androidx.compose.ui.text.font.FontFamily.Default, body)
        assertEquals(body, fontOf(rule.onNodeWithTag("preview-com.x/Main/0", useUnmergedTree = true)))
        assertEquals(body, fontOf(rule.onNodeWithText("+2", useUnmergedTree = true)))
    }

    @Test fun gridTileAndFolderLabelsUseThePackBodyFont() {
        lateinit var body: androidx.compose.ui.text.font.FontFamily
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = false, reducedMotion = true) {
                body = RewindTheme.current.body
                androidx.compose.foundation.layout.Column {
                    AppIcon(
                        key = AppKey("com.x", "Main", 0), label = "Notes", iconSize = 48.dp,
                        showLabel = true, available = true, icons = IconLoader.None, onTap = {},
                    )
                    net.cybercoretech.rewind.pages.grid.FolderTile(
                        folder = net.cybercoretech.rewind.model.FolderItem("f", net.cybercoretech.rewind.model.Cell(0, 0), "Tools", emptyList()),
                        visible = emptyList(), iconSize = 48.dp, showLabel = true, icons = IconLoader.None, onTap = {},
                    )
                }
            }
        }
        assertNotEquals(androidx.compose.ui.text.font.FontFamily.Default, body)
        assertEquals(body, fontOf(rule.onNodeWithText("Notes", useUnmergedTree = true)))
        assertEquals(body, fontOf(rule.onNodeWithText("Tools", useUnmergedTree = true)))
    }

    @Test fun plainFontModeKeepsTheSystemFontOnHomeText() {
        lateinit var body: androidx.compose.ui.text.font.FontFamily
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = true, reducedMotion = true) {
                body = RewindTheme.current.body
                ListHeader(clock = clock, is24Hour = true, active = true)
            }
        }
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, body)
        assertEquals(body, fontOf(rule.onNodeWithTag("header-date")))
    }

    @Test fun phosphorCursorIsAsTallAsTheDigitsAndStandsOnTheBaseline() {
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = false, reducedMotion = true) {
                ListHeader(clock = clock, is24Hour = true, active = true)
            }
        }
        val cursor = rule.onNodeWithTag("header-cursor").fetchSemanticsNode().boundsInRoot
        val time = rule.onNodeWithTag("header-time").fetchSemanticsNode().boundsInRoot
        val em = ctx.resources.displayMetrics.scaledDensity * 48f
        assertEquals(0.6f * em, cursor.height, 1f)
        assertEquals(0.55f * em, cursor.width, 1f)
        // Shorter than the clock's line box, not hanging below it.
        org.junit.Assert.assertTrue("cursor $cursor time $time", cursor.height < time.height)
        org.junit.Assert.assertTrue(cursor.bottom <= time.bottom)
    }

    @Test fun counterIndicatorReadsPosition() {
        rule.setContent { PageIndicator(count = 3, current = 1, style = IndicatorStyle.COUNTER) }
        rule.onNodeWithText("002/003").assertExists()
    }

    @Test fun ledIndicatorKeepsOneNodePerPage() {
        rule.setContent { PageIndicator(count = 3, current = 1, style = IndicatorStyle.LED) }
        (0..2).forEach { rule.onNodeWithTag("page-dot-$it").assertExists() }
    }

    /** Where the letter is drawn, graphicsLayer translation included (semantics bounds ignore a node's own layer). */
    private fun letterBoundsOf(letter: Char): androidx.compose.ui.geometry.Rect {
        val coordinates = rule.onNodeWithTag("letter-$letter").fetchSemanticsNode().layoutInfo.coordinates
        return androidx.compose.ui.geometry.Rect(coordinates.positionInRoot(), coordinates.size.toSize())
    }

    private fun scrollerBoundsUnderTouch(style: ScrollerStyle): Pair<List<androidx.compose.ui.geometry.Rect>, List<androidx.compose.ui.geometry.Rect>> {
        val letters = ('A'..'Z').toList()
        rule.setContent {
            Box(Modifier.fillMaxSize()) {
                WaveScroller(letters, onTouch = { _, _ -> }, onLift = {}, style = style)
            }
        }
        rule.waitForIdle()
        val before = letters.map(::letterBoundsOf)
        val scrollerTop = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot.top
        val mY = letterBoundsOf('M').center.y - scrollerTop
        rule.onNodeWithTag("scroller").performTouchInput { down(Offset(width / 2f, mY)) }
        rule.waitForIdle()
        val after = letters.map(::letterBoundsOf)
        return before to after
    }

    @Test fun blockScrollerDoesNotDisplace() {
        val (before, after) = scrollerBoundsUnderTouch(ScrollerStyle.BLOCK)
        assertEquals(before, after)
    }

    @Test fun blockScrollerInvertsTheTouchedLetter() {
        rule.setContent {
            RewindTheme(pack("phosphor"), plainFont = false, reducedMotion = false) {
                Box(Modifier.fillMaxSize()) {
                    WaveScroller(('A'..'Z').toList(), onTouch = { _, _ -> }, onLift = {}, style = ScrollerStyle.BLOCK)
                }
            }
        }
        rule.waitForIdle()
        val mY = letterBoundsOf('M').center.y - rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot.top
        rule.onNodeWithTag("scroller").performTouchInput { down(Offset(width / 2f, mY)) }
        rule.waitForIdle()
        assertEquals(Color(0xFF020A04), labelColor(rule.onNodeWithTag("letter-M")))
        assertNotEquals(Color(0xFF020A04), labelColor(rule.onNodeWithTag("letter-N")))
    }

    @Test fun waveScrollerStillDisplaces() {
        val (before, after) = scrollerBoundsUnderTouch(ScrollerStyle.WAVE)
        assertNotEquals(before, after)
    }

    private fun cursorShown() = rule.onAllNodesWithTag("header-cursor").fetchSemanticsNodes().isNotEmpty()

    private var elapsed = 0L
    private fun advanceTo(ms: Long) {
        rule.mainClock.advanceTimeBy(ms - elapsed)
        elapsed = ms
    }

    private fun headerUnder(id: String, reducedMotion: Boolean) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            RewindTheme(pack(id), plainFont = false, reducedMotion = reducedMotion) { ListHeader(clock = clock) }
        }
        rule.mainClock.advanceTimeByFrame()
    }

    @Test fun cursorBlinksThreeTimesThenSolid() {
        headerUnder("phosphor", reducedMotion = false)
        assertEquals("on at 0", true, cursorShown())
        advanceTo(500)
        assertEquals("off at 500", false, cursorShown())
        advanceTo(750)
        assertEquals("off at 750", false, cursorShown())
        advanceTo(1250)
        assertEquals("on at 1250", true, cursorShown())
        advanceTo(2750)
        assertEquals("off at 2750", false, cursorShown())
        for (t in 3100L..6000L step 100L) {
            advanceTo(t)
            assertEquals("solid at $t", true, cursorShown())
        }
    }

    @Test fun noCursorUnderReducedMotion() {
        headerUnder("phosphor", reducedMotion = true)
        for (t in 0L..6000L step 250L) {
            advanceTo(t)
            assertEquals("displayed at $t", true, cursorShown())
        }
    }

    @Test fun packsWithoutACursorShowNone() {
        headerUnder("neon-grid", reducedMotion = false)
        assertEquals(false, cursorShown())
    }
}

