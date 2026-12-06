package net.cybercoretech.rewind.pages

import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.performTouchInput
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class PageHostTest {
    @get:Rule val rule = createComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)

    private fun page(id: String, showDock: Boolean = true) = Page(id, ListContent(emptyList()), showDock)

    private fun uiState(home: String, vararg pages: Page, notice: String? = null) = HomeUiState(
        config = RewindConfig(pages = pages.toList(), homePageId = home, dock = listOf(phone)),
        apps = mapOf(phone to AppEntry(phone, "Phone", ProfileKind.PERSONAL)),
        visible = emptyList(),
        notice = notice,
    )

    private lateinit var pager: PagerState
    private lateinit var scope: CoroutineScope

    private fun show(state: HomeUiState, onDismiss: () -> Unit = {}) = rule.setContent {
        pager = rememberPageHostState(state.config)
        scope = rememberCoroutineScope()
        PageHost(state, pagerState = pager, onDismissNotice = onDismiss) { Text(it.id) }
    }

    @Test fun startsOnHomePage() {
        show(uiState("b", page("a"), page("b"), page("c")))
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        rule.onNodeWithText("b").assertExists()
    }

    @Test fun dockHiddenWhenPageHidesIt() {
        show(uiState("b", page("a"), page("b", showDock = false)))
        rule.waitForIdle()
        rule.onAllNodesWithTag("dock").assertCountEquals(0)
        rule.runOnIdle { scope.launch { pager.scrollToPage(0) } }
        rule.waitForIdle()
        rule.onAllNodesWithTag("dock").assertCountEquals(1)
        rule.onNodeWithTag("item-${phone.packageName}/${phone.className}/0").assertExists()
    }

    @Test fun indicatorMarksCurrentPage() {
        show(uiState("b", page("a"), page("b"), page("c")))
        rule.waitForIdle()
        rule.onAllNodes(
            SemanticsMatcher("is a page dot") { SemanticsProperties.TestTag in it.config && it.config[SemanticsProperties.TestTag].startsWith("page-dot-") },
            useUnmergedTree = true,
        ).assertCountEquals(3)
        rule.onNodeWithTag("page-dot-1", useUnmergedTree = true).assertIsSelected()
        rule.onNodeWithTag("page-dot-0", useUnmergedTree = true).assertIsNotSelected()
    }

    @Test fun returnsToHomePage() {
        val state = uiState("b", page("a"), page("b"))
        show(state)
        rule.runOnIdle { scope.launch { pager.scrollToPage(0) } }
        rule.waitForIdle()
        assertEquals(0, pager.currentPage)
        rule.runOnIdle { scope.launch { pager.animateToHome(state.config) } }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
    }

    @Test fun noticeShownOnHomePageAndDismissable() {
        var dismissed = 0
        show(uiState("a", page("a"), page("b"), notice = "Hello notice"), onDismiss = { dismissed++ })
        rule.onNodeWithText("Hello notice").assertExists()
        rule.onNodeWithTag("notice-dismiss").performClick()
        assertEquals(1, dismissed)
    }

    @Test fun pagerFollowsAPageWhenOneIsInsertedBeforeIt() {
        var state by androidx.compose.runtime.mutableStateOf(uiState("b", page("a"), page("b")))
        rule.setContent {
            pager = rememberPageHostState(state.config)
            PageHost(state, pagerState = pager) { Text(it.id) }
        }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        state = uiState("b", page("x"), page("a"), page("b"))
        rule.waitForIdle()
        assertEquals("b", state.config.pages[pager.currentPage].id)
    }

    // ---- Infinite scroll ----

    private fun infinite(home: String, vararg pages: Page) = uiState(home, *pages).let { it.copy(config = it.config.copy(infiniteScroll = true)) }

    // Across the whole screen: a page's text node is only a few pixels wide.
    private fun nextPage() = rule.onRoot().performTouchInput { swipeLeft() }
    private fun previousPage() = rule.onRoot().performTouchInput { swipeRight() }

    @Test fun infiniteScrollWrapsPastTheLastPage() {
        show(infinite("c", page("a"), page("b"), page("c")))
        rule.waitForIdle()
        assertEquals(2, pager.realPage(3))
        nextPage()
        rule.waitForIdle()
        assertEquals(0, pager.realPage(3))
        rule.onNodeWithText("a").assertExists()
    }

    @Test fun infiniteScrollWrapsBackPastTheFirst() {
        show(infinite("a", page("a"), page("b"), page("c")))
        rule.waitForIdle()
        previousPage()
        rule.waitForIdle()
        assertEquals(2, pager.realPage(3))
    }

    @Test fun indicatorShowsTheRealPage() {
        show(infinite("c", page("a"), page("b"), page("c")))
        rule.waitForIdle()
        nextPage()
        rule.waitForIdle()
        rule.onNodeWithTag("page-dot-0", useUnmergedTree = true).assertIsSelected()
    }

    @Test fun onePageIgnoresInfiniteScroll() {
        show(infinite("a", page("a")))
        rule.waitForIdle()
        assertEquals(1, pager.pageCount)
    }

    @Test fun infiniteHomeTakesTheShortWay() {
        val state = infinite("a", page("a"), page("b"), page("c"))
        show(state)
        rule.waitForIdle()
        val start = pager.currentPage
        previousPage()
        rule.waitForIdle()
        rule.runOnIdle { scope.launch { pager.animateToHome(state.config) } }
        rule.waitForIdle()
        assertEquals(start, pager.currentPage)
    }
}
