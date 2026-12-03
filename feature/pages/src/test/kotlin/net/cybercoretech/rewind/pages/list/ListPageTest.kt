package net.cybercoretech.rewind.pages.list

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import java.time.ZoneOffset
import java.time.ZonedDateTime
import net.cybercoretech.rewind.apps.notifications.NotificationPreview
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class ListPageTest {
    @get:Rule val rule = createComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val messages = AppKey("com.messages", "Main", 0)
    private val calendar = AppKey("com.calendar", "Main", 0)
    private val camera = AppKey("com.camera", "Main", 0)
    private val numbers = AppKey("com.numbers", "Main", 0)
    private val hidden = AppKey("com.hidden", "Main", 10)

    private val apps = listOf(
        AppEntry(phone, "Phone", ProfileKind.PERSONAL),
        AppEntry(messages, "Messages", ProfileKind.PERSONAL),
        AppEntry(calendar, "Calendar", ProfileKind.PERSONAL),
        AppEntry(camera, "Camera", ProfileKind.PERSONAL),
        AppEntry(numbers, "1Password", ProfileKind.PERSONAL),
    ).associateBy { it.key }
    private val visible = apps.values.sortedBy { it.label }

    private val clock = { ZonedDateTime.of(2026, 12, 2, 9, 5, 0, 0, ZoneOffset.UTC) }

    private val launched = mutableListOf<AppKey>()
    private val swipes = mutableListOf<Pair<AppKey, SwipeDir>>()
    private val opened = mutableListOf<String>()

    private fun show(
        favourites: List<AppKey> = listOf(phone, messages, hidden, calendar),
        previews: Map<String, NotificationPreview> = emptyMap(),
    ) = rule.setContent {
        ListPage(
            content = ListContent(favourites),
            apps = apps,
            visible = visible,
            previews = previews,
            onLaunch = { key, _ -> launched += key },
            onSwipeAction = { key, dir -> swipes += key to dir },
            onOpenPreview = { opened += it },
            clock = clock,
        )
    }

    private fun rowTag(key: AppKey) = "row-${key.packageName}/${key.className}/${key.userSerial}"
    private fun popupTag(key: AppKey) = "popup-${key.packageName}/${key.className}/${key.userSerial}"

    private fun top(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    private fun letterCenterInScroller(letter: Char): Offset {
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val c = rule.onNodeWithTag("letter-$letter").fetchSemanticsNode().boundsInRoot.center
        return Offset(scroller.width / 2f, c.y - scroller.top)
    }

    @Test fun showsFavouritesInOrder() {
        show()
        val p = top(rowTag(phone))
        val m = top(rowTag(messages))
        val c = top(rowTag(calendar))
        assertTrue("$p < $m < $c", p < m && m < c)
    }

    @Test fun hiddenProfileAppsNotShown() {
        show()
        rule.onAllNodesWithTag(rowTag(hidden)).assertCountEquals(0)
        rule.onAllNodes(
            SemanticsMatcher("is a favourite row") {
                SemanticsProperties.TestTag in it.config && it.config[SemanticsProperties.TestTag].startsWith("row-")
            },
        ).assertCountEquals(3)
    }

    @Test fun scrollerShowsOnlyNonEmptyLetters() {
        show()
        rule.onAllNodes(
            SemanticsMatcher("is a letter") {
                SemanticsProperties.TestTag in it.config && it.config[SemanticsProperties.TestTag].startsWith("letter-")
            },
        ).assertCountEquals(4) // #, C, M, P
        for (l in listOf('#', 'C', 'M', 'P')) rule.onNodeWithTag("letter-$l").assertExists()
        rule.onAllNodesWithTag("letter-B").assertCountEquals(0)
    }

    @Test fun dragToLetterShowsItsApps() {
        show()
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
        val c = letterCenterInScroller('C')
        rule.onNodeWithTag("scroller").performTouchInput { down(c) }
        rule.waitForIdle()
        rule.onNodeWithTag("letter-popup").assertIsDisplayed()
        rule.onNodeWithTag(popupTag(calendar)).assertExists()
        rule.onNodeWithTag(popupTag(camera)).assertExists()
        rule.onAllNodesWithTag(popupTag(messages)).assertCountEquals(0)
        assertTrue(top(popupTag(calendar)) < top(popupTag(camera)))
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
        assertTrue(launched.isEmpty())
    }

    @Test fun liftOnAppLaunches() {
        show()
        val c = letterCenterInScroller('C')
        rule.onNodeWithTag("scroller").performTouchInput { down(c) }
        rule.waitForIdle()
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val target = rule.onNodeWithTag(popupTag(camera)).fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("scroller").performTouchInput { moveTo(Offset(target.x - scroller.left, target.y - scroller.top)) }
        rule.waitForIdle()
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf(camera), launched)
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
    }

    @Test fun liftElsewhereClosesPopup() {
        show()
        rule.onNodeWithTag("scroller").performTouchInput { down(letterCenterInScroller('M')) }
        rule.waitForIdle()
        rule.onNodeWithTag("letter-popup").assertExists()
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
        assertTrue(launched.isEmpty())
    }

    @Test fun previewShownUnderApp() {
        val previews = mapOf(
            NotificationPreviews.key(messages.packageName, messages.userSerial) to
                NotificationPreview("sbn-1", "Alice", "Lunch at noon?", 3),
        )
        show(previews = previews)
        rule.onNodeWithText("Alice: Lunch at noon?").assertExists()
        rule.onNodeWithText("+2").assertExists()
        assertTrue(top("preview-${messages.packageName}/${messages.className}/0") > top(rowTag(messages)))
        rule.onAllNodesWithTag("preview-${phone.packageName}/${phone.className}/0").assertCountEquals(0)
        rule.onNodeWithText("Alice: Lunch at noon?").performClick()
        assertEquals(listOf("sbn-1"), opened)
    }

    @Test fun swipesCallAction() {
        show()
        rule.onNodeWithTag(rowTag(phone)).performTouchInput { swipeRight() }
        rule.onNodeWithTag(rowTag(messages)).performTouchInput { swipeLeft() }
        assertEquals(listOf(phone to SwipeDir.RIGHT, messages to SwipeDir.LEFT), swipes)
        assertTrue(launched.isEmpty())
    }

    @Test fun tapOnRowLaunches() {
        show()
        rule.onNodeWithTag(rowTag(calendar)).performClick()
        assertEquals(listOf(calendar), launched)
    }

    @Test fun headerShowsTimeAndDate() {
        show()
        assertNotNull(rule.onNodeWithTag("header-time").fetchSemanticsNode())
        rule.onNodeWithTag("header-time").assertTextContainsAny("9:05")
        rule.onNodeWithTag("header-date").assertTextContainsAny("Dec")
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertTextContainsAny(s: String) {
        val text = fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue("'$text' should contain '$s'", text.contains(s))
    }
}
