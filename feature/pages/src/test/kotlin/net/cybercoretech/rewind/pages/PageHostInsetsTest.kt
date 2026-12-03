package net.cybercoretech.rewind.pages

import android.content.Context
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class PageHostInsetsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private fun page(id: String) = Page(id, ListContent(emptyList()))
    private fun ui(notice: String? = null, vararg ids: String = arrayOf("a", "b")) = HomeUiState(
        config = RewindConfig(pages = ids.map(::page), homePageId = ids.first(), dock = listOf(phone)),
        apps = mapOf(phone to AppEntry(phone, "Phone", ProfileKind.PERSONAL)),
        visible = emptyList(),
        notice = notice,
    )

    private lateinit var pager: PagerState

    private fun show(state: HomeUiState, pagingEnabled: Boolean = true) = rule.setContent {
        pager = rememberPageHostState(state.config)
        PageHost(state, pagerState = pager, pagingEnabled = pagingEnabled) { p ->
            Box(Modifier.fillMaxSize().testTag("content-${p.id}")) { Text(p.id) }
        }
    }

    /** Feeds a fake 40 px status bar and 96 px navigation bar to the compose root, as a real window would. */
    private fun applyInsets(top: Int = 40, bottom: Int = 96) {
        rule.runOnUiThread {
            val content = rule.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom))
                .setVisible(WindowInsetsCompat.Type.statusBars(), true)
                .setVisible(WindowInsetsCompat.Type.navigationBars(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(content, insets)
        }
        rule.waitForIdle()
    }

    @Test fun pageContentSitsBelowTheStatusBarAndTheDockAboveTheNavigationBar() {
        show(ui())
        applyInsets()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val content = rule.onNodeWithTag("content-a").fetchSemanticsNode().boundsInRoot
        val dock = rule.onNodeWithTag("dock").fetchSemanticsNode().boundsInRoot
        assertTrue("content top ${content.top} >= 40", content.top >= 40f)
        assertTrue("dock bottom ${dock.bottom} <= ${root.height - 96f}", dock.bottom <= root.height - 96f + 0.5f)
    }

    @Test fun noticeSitsBelowTheStatusBar() {
        show(ui(notice = "Hello notice"))
        applyInsets()
        val notice = rule.onNodeWithTag("notice").fetchSemanticsNode().boundsInRoot
        assertTrue("notice top ${notice.top} >= 40", notice.top >= 40f)
    }

    @Test fun noticeDismissIsATallPoliteLiveRegion() {
        show(ui(notice = "Hello notice"))
        val dismiss = rule.onNodeWithTag("notice-dismiss").fetchSemanticsNode()
        val minPx = 48f * ctx.resources.displayMetrics.density
        assertTrue("dismiss height ${dismiss.boundsInRoot.height} >= $minPx", dismiss.boundsInRoot.height >= minPx - 0.5f)
        val notice = rule.onNodeWithTag("notice").fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, notice.config[SemanticsProperties.LiveRegion])
    }

    @Test fun pagingCanBeSwitchedOff() {
        show(ui(), pagingEnabled = false)
        rule.onNodeWithTag("content-a").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(0, pager.currentPage)
    }

    @Test fun pagingIsOnByDefault() {
        show(ui())
        rule.onNodeWithTag("content-a").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
    }
}
