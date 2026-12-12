package net.cybercoretech.rewind.home

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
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

/** Dragging apps out of folders and between pages, end to end through HomeScreen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HomeDragFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val phone = key("phone")
    private val maps = key("maps")
    private val mail = key("mail")
    private val camera = key("camera")
    private val notes = key("notes")
    private val entries = listOf("phone", "maps", "mail", "camera", "notes").map { AppEntry(key(it), it.replaceFirstChar(Char::uppercase), ProfileKind.PERSONAL) }

    private fun config(favs: List<AppKey> = listOf(camera, notes), limit: Int = 12, locked: Boolean = false) = RewindConfig(
        pages = listOf(
            Page("g", GridContent(items = listOf(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps, mail))))),
            Page("l", ListContent(favs)),
        ),
        homePageId = "g",
        favouritesLimit = limit,
        layoutLocked = locked,
    )

    /** Two Grid pages: the folder's page and an empty one, optionally wrapping. */
    private fun twoGrids(wraps: Boolean) = RewindConfig(
        pages = listOf(
            Page("g", GridContent(items = listOf(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps, mail))))),
            Page("g2", GridContent(items = emptyList())),
        ),
        homePageId = "g",
        infiniteScroll = wraps,
    )
    private val grid2 get() = (ui.config.pages.first { it.id == "g2" }.content as GridContent).items

    private var ui by mutableStateOf(HomeUiState(config(), emptyMap(), emptyList(), notice = null))

    private fun show(c: RewindConfig) {
        ui = HomeUiState(c, entries.associateBy { it.key }, entries.sortedBy { it.label }, notice = null)
        rule.setContent {
            HomeScreen(
                ui = ui,
                previews = emptyMap(),
                homePressed = kotlinx.coroutines.flow.MutableSharedFlow(extraBufferCapacity = 1),
                access = null,
                icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> ui = ui.copy(config = op(ui.config)) },
                    launch = { _, _ -> },
                    appInfo = {},
                    dismissNotice = {},
                    openPreview = {},
                    openWallpaperChooser = { true },
                    openShade = { true },
                ),
            )
        }
        rule.onNodeWithContentDescription("Folder Tools, 3 apps").performClick()
        rule.waitForIdle()
    }

    private val grid get() = (ui.config.pages.first { it.id == "g" }.content as GridContent).items
    private val favs get() = (ui.config.pages.first { it.id == "l" }.content as ListContent).favourites
    private val root get() = rule.onRoot().fetchSemanticsNode().size

    private fun inFolder(k: AppKey) = rule.onNode(hasTestTag(k.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet")))
    private fun frames(ms: Long) = repeat((ms / 16).toInt()) { rule.mainClock.advanceTimeBy(16) }

    /** Holds [k] in the open folder and drags it below the panel, so it leaves the folder. */
    private fun dragOut(k: AppKey) {
        val start = inFolder(k).fetchSemanticsNode().boundsInRoot.center
        rule.onRoot().performTouchInput { down(start) }
        rule.mainClock.advanceTimeBy(800)
        val below = Offset(start.x, root.height * 0.75f)
        rule.onRoot().performTouchInput { moveTo((start + below) / 2f) }
        rule.onRoot().performTouchInput { moveTo(below) }
    }

    private fun moveTo(p: Offset) = rule.onRoot().performTouchInput { moveTo(p) }
    private fun lift() {
        rule.onRoot().performTouchInput { up() }
        rule.waitForIdle()
    }

    /** From a drag in progress: hold at the right edge until the list page is on screen. */
    private fun flipToList(y: Float) {
        rule.mainClock.autoAdvance = false
        moveTo(Offset(root.width - 6f, y))
        flush()
        frames(800) // 600 ms hold, then the flip starts
        moveTo(Offset(root.width / 2f, y))
        flush()
        frames(1200)
        rule.mainClock.autoAdvance = true
    }

    /** With the clock paused, state written by injected touches waits for this before Compose sees it. */
    private fun flush() = rule.runOnIdle { Snapshot.sendApplyNotifications() }

    /** A wrapping pager composes copies of the landing page; the drop must land on the copy on screen. */
    @Test fun wrappingPagerDropsOnTheVisibleCopy() {
        show(twoGrids(wraps = true))
        dragOut(maps)
        val y = root.height * 0.5f
        flipToList(y)
        moveTo(Offset(root.width * 0.5f, y))
        lift()
        assertTrue("maps should be on g2: $grid2", grid2.any { it is AppItem && it.key == maps })
    }

    /** Lifting while the flip still animates drops on the Grid page it lands on. */
    @Test fun liftDuringFlipDropsOnTheLandingGridPage() {
        show(twoGrids(wraps = false))
        dragOut(maps)
        val y = root.height * 0.5f
        rule.mainClock.autoAdvance = false
        moveTo(Offset(root.width - 6f, y))
        flush()
        frames(720) // the flip has just started
        rule.onRoot().performTouchInput { up() }
        flush()
        frames(1500)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertTrue("maps should be on g2: $grid2", grid2.any { it is AppItem && it.key == maps })
    }

    /** Two quick moves: only the latest offers Undo, and Undo takes back only that one. */
    @Test fun undoTakesBackOnlyTheLatestMove() {
        show(config())
        for (k in listOf(maps, mail)) {
            val action = inFolder(k).fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move to page 2" }
            rule.runOnIdle { action.action() }
            rule.waitForIdle()
        }
        assertEquals(listOf(camera, notes, maps, mail), favs)
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals(listOf(camera, notes, maps), favs)
    }

    @Test fun dragAppOutOfFolderOntoEmptyCell() {
        show(config())
        dragOut(maps)
        moveTo(Offset(root.width * 0.7f, root.height * 0.5f))
        lift()
        assertEquals(listOf(phone, mail), (grid.first { it.id == "f" } as FolderItem).apps)
        assertTrue("maps has a tile: $grid", grid.any { it is AppItem && it.key == maps })
        rule.onNodeWithText("Moved").assertExists()
    }

    @Test fun dragToEdgeFlipsAndDropsBetweenFavourites() {
        show(config())
        dragOut(maps)
        val y = root.height * 0.5f
        flipToList(y)
        val cam = rule.onNode(hasTestTag("row-com.camera/Main/0")).fetchSemanticsNode().boundsInRoot
        moveTo(Offset(cam.center.x, cam.bottom - 3f)) // bottom half of the first row: between camera and notes
        lift()
        assertEquals(listOf(camera, maps, notes), favs)
        assertEquals(listOf(phone, mail), (grid.single() as FolderItem).apps)
        rule.onNodeWithText("Moved").assertExists()
    }

    @Test fun undoRestoresTheFolder() {
        val start = config()
        show(start)
        dragOut(maps)
        moveTo(Offset(root.width * 0.7f, root.height * 0.5f))
        lift()
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals(start.pages, ui.config.pages)
    }

    @Test fun fullListSnapsBackWithMessage() {
        val start = config(limit = 2)
        show(start)
        dragOut(maps)
        val y = root.height * 0.5f
        flipToList(y)
        lift()
        assertEquals(start.pages, ui.config.pages)
        rule.onNodeWithText("Favourites are full").assertExists()
    }

    @Test fun duplicateFavouriteSnapsBackWithMessage() {
        val start = config(favs = listOf(maps, notes))
        show(start)
        dragOut(maps)
        flipToList(root.height * 0.5f)
        lift()
        assertEquals(start.pages, ui.config.pages)
        rule.onNodeWithText("Already a favourite").assertExists()
    }

    @Test fun lockedLayoutDragsNothing() {
        val start = config(locked = true)
        show(start)
        dragOut(maps)
        moveTo(Offset(root.width * 0.7f, root.height * 0.5f))
        lift()
        assertEquals(start.pages, ui.config.pages)
    }

    @Test fun configChangeMidDragDropsNothing() {
        show(config())
        dragOut(maps)
        val replaced = config().copy(pages = listOf(Page("g", GridContent(items = emptyList())), Page("l", ListContent(listOf(camera)))))
        rule.runOnIdle { ui = ui.copy(config = replaced) }
        moveTo(Offset(root.width * 0.7f, root.height * 0.5f))
        lift()
        assertEquals(replaced.pages, ui.config.pages)
    }

    @Test fun talkBackMoveToPage() {
        show(config())
        val node = inFolder(maps).fetchSemanticsNode()
        val action = node.config[SemanticsActions.CustomActions].first { it.label == "Move to page 2" }
        rule.runOnIdle { action.action() }
        rule.waitForIdle()
        assertEquals(listOf(camera, notes, maps), favs)
        assertEquals(listOf(phone, mail), (grid.single() as FolderItem).apps)
    }

    /** S25 report: with infinite scroll on, a loose app dragged onto a folder on its own Grid page snapped back. */
    private fun appAndFolder(wraps: Boolean) = RewindConfig(
        pages = listOf(
            Page("g", GridContent(items = listOf(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps)), AppItem("a", Cell(4, 0), mail)))),
            Page("l", ListContent(listOf(camera))),
        ),
        homePageId = "g",
        infiniteScroll = wraps,
    )

    private fun showGrid(c: RewindConfig) {
        ui = HomeUiState(c, entries.associateBy { it.key }, entries.sortedBy { it.label }, notice = null)
        rule.setContent {
            HomeScreen(
                ui = ui,
                previews = emptyMap(),
                homePressed = kotlinx.coroutines.flow.MutableSharedFlow(extraBufferCapacity = 1),
                access = null,
                icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> ui = ui.copy(config = op(ui.config)) },
                    launch = { _, _ -> }, appInfo = {}, dismissNotice = {}, openPreview = {},
                    openWallpaperChooser = { true }, openShade = { true },
                ),
            )
        }
        rule.waitForIdle()
    }

    private fun dragOnto(fromTag: String, toDesc: String) {
        val start = rule.onNodeWithTag(fromTag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center
        val end = rule.onNodeWithContentDescription(toDesc).fetchSemanticsNode().boundsInRoot.center
        rule.onRoot().performTouchInput { down(start) }
        rule.mainClock.advanceTimeBy(800)
        moveTo(Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f))
        moveTo(end)
        rule.mainClock.advanceTimeBy(300)
        lift()
    }

    @Test fun wrappingPagerAppDroppedOnFolderJoinsIt() {
        showGrid(appAndFolder(wraps = true))
        dragOnto(mail.tileTag(), "Folder Tools, 2 apps")
        val folder = grid.filterIsInstance<FolderItem>().single()
        assertTrue("mail should be in the folder: $grid", mail in folder.apps && grid.none { it is AppItem })
    }

    @Test fun appDroppedOnFolderJoinsItWithoutWrapping() {
        showGrid(appAndFolder(wraps = false))
        dragOnto(mail.tileTag(), "Folder Tools, 2 apps")
        val folder = grid.filterIsInstance<FolderItem>().single()
        assertTrue("mail should be in the folder: $grid", mail in folder.apps && grid.none { it is AppItem })
    }

    /** As on the S25: home is another page, the Grid page is reached by swiping, then the drag. */
    @Test fun wrappingPagerAfterSwipingAppDroppedOnFolderJoinsIt() = swipedThenDropped(wraps = true)

    @Test fun afterSwipingAppDroppedOnFolderJoinsItWithoutWrapping() = swipedThenDropped(wraps = false)

    private fun swipedThenDropped(wraps: Boolean) {
        val c = appAndFolder(wraps)
        showGrid(c.copy(pages = c.pages.reversed(), homePageId = "l"))
        rule.onRoot().performTouchInput { swipeLeft(startX = width * 0.7f, endX = width * 0.05f, durationMillis = 150) }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        dragOnto(mail.tileTag(), "Folder Tools, 2 apps")
        val folder = grid.filterIsInstance<FolderItem>().single()
        assertTrue("mail should be in the folder: $grid", mail in folder.apps && grid.none { it is AppItem })
    }

    /** The S25's shape: five pages, home on the List page, the Grid page three swipes away. */
    @Test fun wrappingFivePagesThreeSwipesAppDroppedOnFolderJoinsIt() = fivePages(wraps = true)

    @Test fun fivePagesThreeSwipesAppDroppedOnFolderJoinsItWithoutWrapping() = fivePages(wraps = false)

    private fun fivePages(wraps: Boolean) {
        val c = appAndFolder(wraps)
        val g = c.pages.first { it.id == "g" }
        showGrid(
            c.copy(
                pages = listOf(
                    Page("l", ListContent(listOf(camera))),
                    Page("e1", GridContent(items = emptyList())),
                    Page("e2", GridContent(items = emptyList())),
                    g,
                    Page("e3", GridContent(items = emptyList())),
                ),
                homePageId = "l",
            ),
        )
        repeat(3) {
            rule.onRoot().performTouchInput { swipeLeft(startX = width * 0.7f, endX = width * 0.05f, durationMillis = 150) }
            rule.mainClock.advanceTimeBy(2000)
            rule.waitForIdle()
        }
        dragOnto(mail.tileTag(), "Folder Tools, 2 apps")
        val folder = grid.filterIsInstance<FolderItem>().single()
        assertTrue("mail should be in the folder: $grid", mail in folder.apps && grid.none { it is AppItem })
    }

    /** S25: an app just added with the page sheet's Add app could not be dragged onto a folder until a restart. */
    @Test fun appAddedWithAddAppCanBeDroppedOnAFolder() {
        showGrid(
            RewindConfig(
                pages = listOf(Page("g", GridContent(items = listOf(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps)))))),
                homePageId = "g",
            ),
        )
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(Offset(width * 0.8f, height * 0.8f)) }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-app").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Mail").performClick()
        rule.onNodeWithText("Add (1)").performClick()
        rule.waitForIdle()
        assertTrue("mail placed: $grid", grid.any { it is AppItem && it.key == mail })
        dragOnto(mail.tileTag(), "Folder Tools, 2 apps")
        val folder = grid.filterIsInstance<FolderItem>().single()
        assertTrue("mail should be in the folder: $grid", mail in folder.apps && grid.none { it is AppItem })
    }

    /** The drop handler must see the latest config: once a favourite is gone, a full list has room again. */
    @Test fun listTakesADropOnceAFavouriteIsRemoved() {
        show(config(limit = 2))
        ui = ui.copy(config = ui.config.copy(pages = ui.config.pages.map { p -> if (p.id == "l") p.copy(content = ListContent(listOf(camera))) else p }))
        rule.waitForIdle()
        dragOut(maps)
        val y = root.height * 0.5f
        flipToList(y)
        lift()
        assertEquals(listOf(camera, maps), favs)
    }

    /** Undo after a move takes back that move only, not a change made before it in a later composition. */
    @Test fun undoKeepsAChangeMadeBeforeTheMove() {
        show(config())
        ui = ui.copy(config = ui.config.copy(pages = ui.config.pages.map { p -> if (p.id == "l") p.copy(content = ListContent(listOf(camera))) else p }))
        rule.waitForIdle()
        dragOut(maps)
        val y = root.height * 0.5f
        flipToList(y)
        lift()
        assertEquals(listOf(camera, maps), favs)
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals("notes stays removed", listOf(camera), favs)
    }
}
