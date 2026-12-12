package net.cybercoretech.rewind.screenshots

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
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
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.PageHost
import net.cybercoretech.rewind.pages.drag.HomeDragState
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.list.ListPage
import net.cybercoretech.rewind.pages.tileTag
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.packBackdrop
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The drag between pages in the Neon Grid pack: the drop marker over a list, and a folder mid hand-off. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")
class DragScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val colours = listOf(0xFFE53935, 0xFF8E24AA, 0xFF3949AB, 0xFF039BE5, 0xFF00897B)
    private val names = listOf("Phone", "Maps", "Mail", "Camera", "Notes")
    private val entries = names.map { AppEntry(AppKey("com.fake.${it.lowercase()}", "Main", 0), it, ProfileKind.PERSONAL) }
    private val keys = entries.map { it.key }

    /** Solid squares, made on the spot so nothing loads off the main thread. */
    private val icons = object : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap {
            val i = keys.indexOf(key).coerceAtLeast(0)
            val bmp = android.graphics.Bitmap.createBitmap(sizePx.coerceAtLeast(1), sizePx.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(colours[i].toInt())
            return bmp.asImageBitmap()
        }
        override val generation: StateFlow<Int> = MutableStateFlow(0)
        override val drawsOwnTile: Boolean = false
    }
    private val clock = { ZonedDateTime.of(2026, 12, 11, 9, 41, 0, 0, ZoneId.of("UTC")) }
    private val drag = HomeDragState()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun host(page: Page, content: @Composable (Page) -> Unit) {
        val pack = when (val load = PackCatalog { File("../feature/theme/src/main/assets/$it").readText() }.load("neon-grid")) {
            is PackLoad.Ok -> load.pack
            else -> error("neon-grid did not load: $load")
        }
        val state = HomeUiState(RewindConfig(pages = listOf(page), homePageId = page.id), entries.associateBy { it.key }, entries, notice = null)
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) {
                    Box(Modifier.fillMaxSize().packBackdrop(RewindTheme.current)) {
                        PageHost(state, icons = icons, dragState = drag, pageContent = content)
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun capture(name: String) {
        repeat(4) { Thread.sleep(50); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)))
    }

    @Test fun listDropMarker() {
        val page = Page("l", ListContent(keys.take(4)))
        host(page) {
            ListPage(
                content = ListContent(keys.take(4)), apps = entries.associateBy { it.key }, visible = entries, previews = emptyMap(),
                onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> }, clock = clock, icons = icons, showIcons = true,
                pageId = "l", draggedKey = { keys[4] },
            )
        }
        val row = rule.onNodeWithTag("row-com.fake.maps/Main/0").fetchSemanticsNode().boundsInRoot
        rule.runOnIdle {
            drag.start(DragSource.Grid("g", "x"), Offset(row.center.x, row.bottom - 4f)) { size -> AppImage(keys[4], size, icons) }
            Snapshot.sendApplyNotifications()
        }
        capture("drag-list-marker")
    }

    @Test fun folderHandOff() {
        val folder = FolderItem("f", Cell(2, 2), "Tools", keys.take(3))
        host(Page("g", GridContent(items = listOf(folder)))) {
            GridPage(
                GridContent(items = listOf(folder)), entries.associateBy { it.key }, false, { _, _ -> }, {}, {},
                icons = icons, pageId = "g",
            )
        }
        rule.onNodeWithContentDescription("Folder Tools, 3 apps").performClick()
        rule.waitForIdle()
        val start = rule.onNode(hasTestTag(keys[1].tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).fetchSemanticsNode().boundsInRoot.center
        val size = rule.onRoot().fetchSemanticsNode().size
        rule.onRoot().performTouchInput { down(start) }
        rule.mainClock.advanceTimeBy(800)
        rule.onRoot().performTouchInput { moveTo(Offset(start.x, size.height * 0.6f)) }
        rule.onRoot().performTouchInput { moveTo(Offset(size.width * 0.7f, size.height * 0.75f)) }
        capture("drag-folder-handoff")
    }
}
