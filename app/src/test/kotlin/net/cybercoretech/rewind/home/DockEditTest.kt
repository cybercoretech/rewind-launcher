package net.cybercoretech.rewind.home

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.tileTag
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
class DockEditTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val names = listOf("a", "b", "c", "d", "e", "f")
    private val entries = names.map { AppEntry(key(it), it.uppercase(), ProfileKind.PERSONAL) }
    private val page = Page("l", ListContent(emptyList()))

    private var ui by mutableStateOf(state(listOf("a", "b", "c")))
    private val launched = mutableListOf<AppKey>()
    private val infos = mutableListOf<AppKey>()

    private fun state(dock: List<String>) =
        HomeUiState(RewindConfig(pages = listOf(page), homePageId = "l", dock = dock.map(::key)), entries.associateBy { it.key }, entries, notice = null)

    private fun dock() = ui.config.dock.map { it.packageName.removePrefix("com.") }

    private fun show(dock: List<String>) {
        ui = state(dock)
        rule.setContent {
            HomeScreen(
                ui = ui,
                previews = emptyMap(),
                homePressed = kotlinx.coroutines.flow.MutableSharedFlow(extraBufferCapacity = 1),
                access = null,
                icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> ui = ui.copy(config = op(ui.config)) },
                    launch = { k, _ -> launched += k },
                    appInfo = { infos += it },
                    dismissNotice = {},
                    openPreview = {},
                    openWallpaperChooser = { true },
                ),
            )
        }
    }

    private fun tile(n: String) = rule.onNodeWithTag(key(n).tileTag())

    private fun openDrawerMenuFor(n: String) {
        rule.onNodeWithTag("home-root").performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.3f) }
        rule.waitForIdle()
        rule.onNodeWithTag("drawer-row-com.$n/Main/0").performTouchInput { longClick() }
        rule.waitForIdle()
    }

    @Test fun longPressDockAppRemoves() {
        show(listOf("a", "b", "c"))
        tile("b").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-menu").assertExists()
        assertTrue(launched.isEmpty())
        rule.onNodeWithTag("dock-menu-remove").performClick()
        rule.waitForIdle()
        assertEquals(listOf("a", "c"), dock())
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
    }

    @Test fun dockMenuAppInfo() {
        show(listOf("a", "b"))
        tile("a").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("dock-menu-info").performClick()
        rule.waitForIdle()
        assertEquals(listOf(key("a")), infos)
        assertEquals(listOf("a", "b"), dock())
    }

    @Test fun tapStillLaunches() {
        show(listOf("a", "b"))
        tile("b").performClick()
        rule.waitForIdle()
        assertEquals(listOf(key("b")), launched)
    }

    @Test fun drawerAddToDockAndFull() {
        show(listOf("a", "b", "c"))
        openDrawerMenuFor("d")
        rule.onNodeWithTag("drawer-menu-dock").performClick()
        rule.waitForIdle()
        assertEquals(listOf("a", "b", "c", "d"), dock())
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)

        // An app already in the dock has no entry.
        openDrawerMenuFor("a")
        rule.onAllNodesWithTag("drawer-menu-dock").assertCountEquals(0)
        rule.onNodeWithTag("drawer-menu-info").assertExists()
    }

    @Test fun drawerAddToFullDockSaysSo() {
        show(listOf("a", "b", "c", "d", "e"))
        openDrawerMenuFor("f")
        rule.onNodeWithTag("drawer-menu-dock").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("The dock is full (5 apps)").assertExists()
        assertEquals(listOf("a", "b", "c", "d", "e"), dock())
    }

    @Test fun dragReordersDock() {
        show(listOf("a", "b", "c", "d", "e"))
        val width = tile("a").fetchSemanticsNode().size.width.toFloat()
        tile("a").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveBy(Offset(width, 0f))
            moveBy(Offset(width, 0f))
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf("b", "c", "a", "d", "e"), dock())
        assertTrue(launched.isEmpty())
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
    }

    @Test fun talkBackActionsMoveAndOpenOptions() {
        show(listOf("a", "b", "c"))
        fun labels(n: String) = tile(n).fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }
        assertTrue("Move right" in labels("a"))
        assertTrue("Move left" !in labels("a"))
        assertTrue("Move left" in labels("c"))
        assertTrue("Move right" !in labels("c"))
        val right = tile("a").fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move right" }
        rule.runOnUiThread { right.action() }
        rule.waitForIdle()
        assertEquals(listOf("b", "a", "c"), dock())
        val longClick = tile("c").fetchSemanticsNode().config[SemanticsActions.OnLongClick]
        assertEquals("Options", longClick.label)
        rule.runOnUiThread { longClick.action!!() }
        rule.waitForIdle()
        rule.onNodeWithTag("dock-menu-remove").assertExists()
    }

    @Test fun changeIconFromTheDockMenuSaves() {
        show(listOf("a", "b"))
        tile("b").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("dock-menu-icon").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("change-icon").assertExists()
        rule.onNodeWithTag("ci-source-rewind").performClick()
        rule.onNodeWithTag("ci-icon-phone").performClick()
        rule.waitForIdle()
        assertEquals(listOf(net.cybercoretech.rewind.model.IconOverride(key("b"), "rewind", "phone")), ui.config.iconOverrides)
        rule.onNodeWithTag("change-icon-close").performClick()
        rule.waitForIdle()
        tile("b").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("dock-menu-reset-icon").performClick()
        rule.waitForIdle()
        assertTrue(ui.config.iconOverrides.isEmpty())
    }

    @Test fun lockedDockDoesNotReorderAndMenuIsAppInfoAndUnlock() {
        show(listOf("a", "b", "c", "d", "e"))
        ui = ui.copy(config = ui.config.copy(layoutLocked = true))
        rule.waitForIdle()
        val width = tile("a").fetchSemanticsNode().size.width.toFloat()
        tile("a").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveBy(Offset(width, 0f)); moveBy(Offset(width, 0f)); up()
        }
        rule.waitForIdle()
        assertEquals(listOf("a", "b", "c", "d", "e"), dock())
        rule.onAllNodesWithTag("item-menu").fetchSemanticsNodes().takeIf { it.isNotEmpty() }?.let { rule.activityRule.scenario.onActivity { a -> a.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }
        tile("b").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("dock-menu-remove").assertCountEquals(0)
        rule.onAllNodesWithTag("dock-menu-icon").assertCountEquals(0)
        rule.onNodeWithTag("dock-menu-info").assertExists()
        rule.onNodeWithTag("dock-menu-unlock").performClick()
        rule.waitForIdle()
        assertEquals(false, ui.config.layoutLocked)
    }

    @Test fun iconScaleReachesTheDock() {
        show(listOf("a", "b"))
        // The dock slot keeps its size; the icon inside it grows.
        fun icon() = rule.onNode(
            androidx.compose.ui.test.hasTestTag("badge-host") and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag(key("a").tileTag())),
            useUnmergedTree = true,
        ).fetchSemanticsNode().size.height
        val before = icon()
        ui = ui.copy(config = ui.config.copy(iconScale = net.cybercoretech.rewind.model.IconScale.XL))
        rule.waitForIdle()
        assertTrue("icon grew: $before -> ${icon()}", icon() > before)
    }
}
