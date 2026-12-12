package net.cybercoretech.rewind.pages.grid.edit

import net.cybercoretech.rewind.model.setFolderIcon
import androidx.compose.ui.test.hasText
import androidx.compose.ui.semantics.getOrNull
import android.content.Context
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.cancel
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipe
import net.cybercoretech.rewind.pages.drawerSwipe
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.GridItem
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.addFolder
import net.cybercoretech.rewind.model.moveInFolder
import net.cybercoretech.rewind.model.placeApps
import net.cybercoretech.rewind.model.renameFolder
import net.cybercoretech.rewind.pages.grid.GridEditEvent
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.grid.toOp
import net.cybercoretech.rewind.pages.tileTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class GridEditTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val maps = AppKey("com.maps", "Main", 0)
    private val mail = AppKey("com.mail", "Main", 0)
    private val entries = listOf(
        AppEntry(phone, "Phone", ProfileKind.PERSONAL),
        AppEntry(maps, "Maps", ProfileKind.PERSONAL),
        AppEntry(mail, "Mail", ProfileKind.PERSONAL),
    )
    private val apps = entries.associateBy { it.key }

    // 300 x 360 dp at density 1: on a 5 x 6 grid one half-cell is 30 x 30.
    private val gridSize = Modifier.size(300.dp, 360.dp)
    private val events = mutableListOf<GridEditEvent>()

    private fun content(vararg items: GridItem, columns: Int = 5, rows: Int = 6) = GridContent(columns, rows, items.toList())

    private fun show(c: GridContent) {
        rule.setContent {
            // The caller owns the picker (Task 12 opens it from the page edit sheet); this stands in for it.
            var open by remember { mutableStateOf(false) }
            GridPage(
                c, apps, false, { _, _ -> }, {},
                { events += it; if (it == GridEditEvent.LongPressEmpty) open = true },
                gridSize, pickerApps = entries, pickerOpen = open, onPickerOpenChange = { open = it },
            )
        }
    }

    /** Holds a finger on the page at [from] past the long-press time, optionally moves it to [to], and lifts it. */
    private fun holdAndDrag(from: Offset, to: Offset? = null) {
        // Each performTouchInput flushes its events, so the clock moves between the calls.
        rule.onNodeWithTag("page-grid").performTouchInput { down(from) }
        rule.mainClock.advanceTimeBy(800)
        if (to != null) {
            rule.onNodeWithTag("page-grid").performTouchInput { moveTo((from + to) / 2f) }
            rule.onNodeWithTag("page-grid").performTouchInput { moveTo(to) }
        }
        rule.onNodeWithTag("page-grid").performTouchInput { up() }
        rule.waitForIdle()
    }

    private val a = AppItem("a", Cell(0, 0), phone)
    private val b = AppItem("b", Cell(4, 0), maps)

    @Test fun dragMovesItem() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(150f, 150f))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.Move("a", Cell(4, 4, 2, 2))), events)
        rule.onAllNodes(hasTestTag("item-menu")).assertCountEquals(0)
    }

    @Test fun dropOnAppMakesFolder() {
        show(content(a, b))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(150f, 30f)) // inside b (x 120..180)
        assertEquals(listOf<GridEditEvent>(GridEditEvent.MakeFolder("a", "b")), events)
    }

    @Test fun dropOnFolderJoinsIt() {
        show(content(a, FolderItem("f", Cell(4, 0), "Tools", listOf(maps, mail))))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(150f, 30f))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.MakeFolder("a", "f")), events)
    }

    @Test fun dropOverlappingWithoutBeingOnItSnapsBack() {
        show(content(a, b))
        // The finger (110) is left of b, but the centred item would cover half-cells 3..5 and b starts at 4.
        holdAndDrag(from = Offset(30f, 30f), to = Offset(110f, 30f))
        assertTrue("nothing is emitted, the item stays: $events", events.isEmpty())
    }

    @Test fun dropOnHiddenPlaceholderSnapsBack() {
        // An app of a paused profile keeps its slot but draws nothing: it is an obstacle, never a merge target.
        val hidden = AppItem("h", Cell(4, 0), AppKey("com.work", "Main", 10))
        show(content(a, hidden))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(150f, 30f)) // inside the invisible h (x 120..180)
        assertTrue("no MakeFolder and no Move: $events", events.isEmpty())
    }

    @Test fun dropOnOwnCellIsNoOp() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(40f, 40f)) // past the touch slop, same snapped cell
        assertTrue("nothing to change: $events", events.isEmpty())
    }

    @Test fun halfCellNudgeOverlappingSelfMoves() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(50f, 30f)) // snaps to x = 1: overlaps only itself
        assertEquals(listOf<GridEditEvent>(GridEditEvent.Move("a", Cell(1, 0, 2, 2))), events)
    }

    @Test fun dropClampedAtGridEdge() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(299f, 359f))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.Move("a", Cell(8, 10, 2, 2))), events)
    }

    @Test fun ordinarySwipeOnIconStillPages() {
        lateinit var pager: PagerState
        val c = content(AppItem("a", Cell(0, 0, 10, 12), phone))
        rule.setContent {
            pager = rememberPagerState { 2 }
            HorizontalPager(pager, gridSize) {
                GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize, pickerApps = entries)
            }
        }
        rule.onNodeWithTag(phone.tileTag()).performTouchInput { swipeLeft() } // no long press
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        assertTrue(events.isEmpty())
    }

    @Test fun cancelDuringHoldClearsHeldAndDoesNothing() {
        show(content(a))
        rule.onNodeWithTag("page-grid").performTouchInput { down(Offset(30f, 30f)) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithTag(phone.tileTag()).assertIsSelected() // lifted while held
        rule.onNodeWithTag("page-grid").performTouchInput { cancel() }
        rule.waitForIdle()
        rule.onNodeWithTag(phone.tileTag()).assertIsNotSelected()
        rule.onAllNodes(hasTestTag("item-menu")).assertCountEquals(0)
        assertTrue(events.isEmpty())
    }

    @Test fun cancelDuringDragDropsNothing() {
        show(content(a))
        rule.onNodeWithTag("page-grid").performTouchInput { down(Offset(30f, 30f)) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithTag("page-grid").performTouchInput { moveTo(Offset(90f, 90f)) }
        rule.onNodeWithTag("page-grid").performTouchInput { moveTo(Offset(150f, 150f)) }
        rule.onNodeWithTag("drag-ghost").assertIsDisplayed()
        rule.onNodeWithTag("page-grid").performTouchInput { cancel() }
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("drag-ghost")).assertCountEquals(0)
        rule.onNodeWithTag(phone.tileTag()).assertIsNotSelected()
        rule.onAllNodes(hasTestTag("item-menu")).assertCountEquals(0)
        assertTrue("a cancel is not a drop: $events", events.isEmpty())
    }

    @Test fun longPressOnTheWidenedTapMarginTargetsTheItem() {
        // 12 x 12 grid: the tile is 25 x 30 dp at x 125..150, y 150..180; its 48 dp tap area reaches x 113.5.
        show(content(AppItem("a", Cell(10, 10), phone), columns = 12, rows = 12))
        holdAndDrag(from = Offset(118f, 165f))
        rule.onNodeWithTag("item-menu").assertIsDisplayed()
        assertTrue("not treated as empty space: $events", events.isEmpty())
    }

    @Test fun menuRemove() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f)) // released without moving
        rule.onNodeWithTag("item-menu").assertIsDisplayed()
        rule.onNodeWithTag("menu-app-info").assertIsDisplayed()
        assertTrue("the long press did not also tap or edit", events.isEmpty())
        rule.onNodeWithTag("menu-remove").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.Remove("a")), events)
        rule.onAllNodes(hasTestTag("item-menu")).assertCountEquals(0)
    }

    @Test fun menuAppInfo() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-app-info").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.AppInfo(phone)), events)
    }

    @Test fun folderMenuOffersRenameAndRemoveFolder() {
        show(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onAllNodes(hasTestTag("menu-app-info")).assertCountEquals(0)
        rule.onNodeWithTag("menu-rename").assertTextContains("Rename", substring = true)
        rule.onNodeWithTag("menu-remove").assertTextContains("Remove folder", substring = true)
        rule.onNodeWithTag("menu-remove").assertTextContains("stay on your phone", substring = true)
        rule.onNodeWithTag("menu-remove").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.Remove("f")), events)
    }

    @Test fun renameIsPrefilledAndSaved() {
        show(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-rename").performClick()
        rule.onNodeWithTag("folder-name-field").assertTextContains("Tools")
        rule.onNodeWithText("Rename folder").assertIsDisplayed()
        nameFolder("AI")
        assertEquals(listOf<GridEditEvent>(GridEditEvent.RenameFolder("f", "AI")), events)
        rule.onAllNodes(hasTestTag("folder-name-field")).assertCountEquals(0)
    }

    @Test fun menuClosesOnScrimAndEmitsNothing() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("item-menu-scrim").performTouchInput { click(topLeft + Offset(2f, 2f)) }
        rule.onAllNodes(hasTestTag("item-menu")).assertCountEquals(0)
        assertTrue(events.isEmpty())
    }

    @Test fun accessibilityEditActionOpensTheMenu() {
        show(content(a))
        val actions = rule.onNodeWithTag(phone.tileTag()).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        rule.runOnUiThread { actions.first { it.label == "Edit" }.action() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-menu").assertIsDisplayed()
    }

    @Test fun dragDoesNotPageThePager() {
        lateinit var pager: PagerState
        val c = content(AppItem("a", Cell(0, 0, 10, 12), phone))
        rule.setContent {
            pager = rememberPagerState { 2 }
            HorizontalPager(pager, gridSize) {
                GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize, pickerApps = entries)
            }
        }
        // A long press then a long sideways drag: the item is dragged, the pager stays on page 0.
        holdAndDrag(from = Offset(100f, 100f), to = Offset(10f, 100f))
        assertEquals(0, pager.currentPage)
        assertEquals(0f, pager.currentPageOffsetFraction, 0.001f)
    }

    // ---- app picker ----

    @Test fun longPressOnEmptyOpensThePickerAlphabetically() {
        show(content(a))
        holdAndDrag(from = Offset(250f, 300f))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.LongPressEmpty), events)
        rule.onNodeWithTag("app-picker").assertIsDisplayed()
        // Only the first rows fit on the 360 dp test page; the full order comes from pickerRows.
        val tops = listOf(mail, maps).map { rule.onNodeWithTag("picker-" + it.tileTag()).getBoundsInRoot().top.value }
        assertTrue("Mail above Maps", tops[0] < tops[1])
        assertEquals(listOf("Mail", "Maps", "Phone"), pickerRows(entries, "").map { it.label })
    }

    @Test fun longPressOnEmptyDoesNotOpenThePickerByItself() {
        rule.setContent {
            GridPage(content(a), apps, false, { _, _ -> }, {}, { events += it }, gridSize, pickerApps = entries)
        }
        holdAndDrag(from = Offset(250f, 300f))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.LongPressEmpty), events)
        rule.onAllNodes(hasTestTag("app-picker")).assertCountEquals(0)
    }

    @Test fun pickerFilterIsAPlainCaseInsensitiveContains() {
        show(content())
        holdAndDrag(from = Offset(250f, 300f))
        rule.onNodeWithTag("picker-filter").performTextInput("MAP")
        rule.onNodeWithTag("picker-" + maps.tileTag()).assertIsDisplayed()
        rule.onAllNodes(hasTestTag("picker-" + phone.tileTag())).assertCountEquals(0)
        rule.onAllNodes(hasTestTag("picker-" + mail.tileTag())).assertCountEquals(0)
    }

    /** Ticks [key]'s row, scrolling to it first: the 360 dp test page shows only a couple of rows. */
    private fun tick(key: AppKey) {
        rule.onNodeWithTag("picker-list").performScrollToNode(hasTestTag("picker-" + key.tileTag()))
        rule.onNodeWithTag("picker-" + key.tileTag()).performClick()
    }

    @Test fun tickingTwoAppsAndPressingAddAddsBoth() {
        val changes = mutableListOf<Boolean>()
        rule.setContent {
            GridPage(
                content(a), apps, false, { _, _ -> }, {}, { events += it }, gridSize,
                pickerApps = entries, pickerOpen = true, onPickerOpenChange = { changes += it },
            )
        }
        rule.onNodeWithTag("app-picker").assertIsDisplayed()
        tick(maps)
        tick(mail)
        rule.onNodeWithTag("picker-done").assertTextContains("Add (2)")
        rule.onNodeWithTag("picker-done").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.AddApps(listOf(maps, mail))), events)
        assertEquals(listOf(false), changes)
    }

    @Test fun addIsDisabledUntilSomethingIsTicked() {
        show(content(a))
        holdAndDrag(from = Offset(250f, 300f))
        rule.onNodeWithTag("picker-done").assertIsNotEnabled()
        tick(maps)
        rule.onNodeWithTag("picker-done").assertIsEnabled()
        tick(maps)
        rule.onNodeWithTag("picker-done").assertIsNotEnabled()
    }

    @Test fun ticksSurviveFilteringAndKeepTickOrder() {
        show(content(a))
        holdAndDrag(from = Offset(250f, 300f))
        events.clear()
        tick(phone)
        rule.onNodeWithTag("picker-filter").performTextInput("MAP")
        tick(maps)
        rule.onNodeWithTag("picker-filter").performTextClearance()
        rule.onNodeWithTag("picker-list").performScrollToNode(hasTestTag("picker-" + phone.tileTag()))
        rule.onNodeWithTag("picker-" + phone.tileTag()).assertIsOn()
        rule.onNodeWithTag("picker-done").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.AddApps(listOf(phone, maps))), events)
    }

    @Test fun addingMoreThanFitsSaysHowManyDidNot() {
        // 2 x 1 grid = 4 x 2 half-cells; the item on the right leaves one 2 x 2 spot.
        show(content(AppItem("a", Cell(2, 0), phone), columns = 2, rows = 1))
        holdAndDrag(from = Offset(20f, 100f))
        events.clear()
        tick(phone); tick(maps); tick(mail)
        rule.onNodeWithTag("picker-done").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.AddApps(listOf(phone, maps, mail))), events)
        rule.onNodeWithText("2 apps didn't fit: this page is full").assertIsDisplayed()
    }

    @Test fun pickerSaysFullWhenNoRoom() {
        // 2 x 1 grid = 4 x 2 half-cells; the item at x = 1..2 leaves only one-wide slivers.
        show(content(AppItem("a", Cell(1, 0), phone), columns = 2, rows = 1))
        holdAndDrag(from = Offset(20f, 100f))
        rule.onNodeWithTag("app-picker").assertIsDisplayed()
        events.clear()
        tick(maps)
        rule.onNodeWithTag("picker-done").performClick()
        assertTrue("nothing is placed: $events", events.isEmpty())
        rule.onNodeWithText("This page is full").assertIsDisplayed()
    }

    // ---- add folder ----

    private val folderChanges = mutableListOf<Boolean>()

    /** The page with Add folder open (as the home screen opens it from "This page"); closing it is reported. */
    private fun showAddFolder(c: GridContent) {
        rule.setContent {
            var open by remember { mutableStateOf(true) }
            GridPage(
                c, apps, false, { _, _ -> }, {}, { events += it }, gridSize, pickerApps = entries,
                folderAddOpen = open, onFolderAddOpenChange = { folderChanges += it; open = it },
            )
        }
    }

    private fun nameFolder(name: String) {
        rule.onNodeWithTag("folder-name-field").performTextClearance()
        rule.onNodeWithTag("folder-name-field").performTextInput(name)
        rule.onNodeWithTag("folder-name-save").performClick()
    }

    @Test fun addFolderNamesThenPicksTwo() {
        showAddFolder(content(a))
        rule.onNodeWithTag("folder-name-field").assertTextContains("Folder")
        nameFolder("Tools")
        rule.onNodeWithText("Choose apps for Tools").assertIsDisplayed()
        tick(maps)
        rule.onNodeWithTag("picker-done").assertTextContains("Done (1)").assertIsNotEnabled()
        tick(mail)
        rule.onNodeWithTag("picker-done").assertTextContains("Done (2)").assertIsEnabled().performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.AddFolder("Tools", listOf(maps, mail))), events)
        assertEquals(listOf(false), folderChanges)
        rule.onAllNodes(hasTestTag("app-picker")).assertCountEquals(0)
    }

    @Test fun blankFolderNameCannotBeSaved() {
        showAddFolder(content(a))
        rule.onNodeWithTag("folder-name-field").performTextClearance()
        rule.onNodeWithTag("folder-name-save").assertIsNotEnabled()
    }

    @Test fun cancelOrBackAddsNothing() {
        showAddFolder(content(a))
        rule.onNodeWithTag("folder-name-cancel").performClick()
        assertTrue(events.isEmpty())
        assertEquals(listOf(false), folderChanges)
        rule.onAllNodes(hasTestTag("folder-name-field")).assertCountEquals(0)
    }

    @Test fun backAtThePickerStepAddsNothing() {
        showAddFolder(content(a))
        nameFolder("Tools")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertTrue(events.isEmpty())
        assertEquals(listOf(false), folderChanges)
        rule.onAllNodes(hasTestTag("app-picker")).assertCountEquals(0)
    }

    @Test fun addFolderOnAFullPageSaysSoBeforeAskingForAName() {
        showAddFolder(content(AppItem("a", Cell(1, 0), phone), columns = 2, rows = 1))
        rule.onAllNodes(hasTestTag("folder-name-field")).assertCountEquals(0)
        rule.onNodeWithText("This page is full").assertIsDisplayed()
        assertEquals(listOf(false), folderChanges)
    }

    @Test fun doneOnAPageThatFilledUpSaysFull() {
        var c by mutableStateOf(content(AppItem("a", Cell(2, 0), phone), columns = 2, rows = 1))
        rule.setContent {
            var open by remember { mutableStateOf(true) }
            GridPage(
                c, apps, false, { _, _ -> }, {}, { events += it }, gridSize, pickerApps = entries,
                folderAddOpen = open, onFolderAddOpenChange = { folderChanges += it; open = it },
            )
        }
        nameFolder("Tools")
        tick(maps); tick(mail)
        c = content(AppItem("a", Cell(2, 0), phone), AppItem("b", Cell(0, 0), maps), columns = 2, rows = 1)
        rule.waitForIdle()
        rule.onNodeWithTag("picker-done").performClick()
        assertTrue("nothing is added: $events", events.isEmpty())
        rule.onNodeWithText("This page is full").assertIsDisplayed()
    }

    // ---- folder sheet ----

    private fun openFolderAndLongPress(c: GridContent, key: AppKey) {
        show(c)
        rule.onNodeWithContentDescription("Folder Tools, 2 apps").performClick()
        rule.onNode(hasTestTag(key.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNode(hasTestTag(key.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { up() }
        rule.waitForIdle()
    }

    private val three = FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps, mail))

    /** Opens the folder ([visibleCount] apps showing) and holds [key] in the sheet until its menu opens. */
    private fun holdInFolder(c: GridContent, key: AppKey, visibleCount: Int) {
        show(c)
        rule.onNodeWithContentDescription("Folder Tools, $visibleCount apps").performClick()
        rule.onNode(hasTestTag(key.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNode(hasTestTag(key.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test fun folderAppMenuOffersMovesExceptAtTheEnds() {
        holdInFolder(content(three), phone, 3)
        rule.onAllNodes(hasTestTag("menu-move-left")).assertCountEquals(0)
        rule.onNodeWithTag("menu-move-right").assertIsDisplayed()
        rule.onNodeWithTag("menu-remove-from-folder").assertIsDisplayed()
    }

    @Test fun lastAppHasNoMoveRight() {
        holdInFolder(content(three), mail, 3)
        rule.onNodeWithTag("menu-move-left").assertIsDisplayed()
        rule.onAllNodes(hasTestTag("menu-move-right")).assertCountEquals(0)
    }

    @Test fun moveLeftEmitsTheNewPosition() {
        holdInFolder(content(three), maps, 3)
        rule.onNodeWithTag("menu-move-left").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.MoveInFolder("f", maps, 0)), events)
    }

    @Test fun moveRightSkipsAHiddenApp() {
        val hidden = AppKey("com.hidden", "Main", 0)
        holdInFolder(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, hidden, maps))), phone, 2)
        rule.onNodeWithTag("menu-move-right").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.MoveInFolder("f", phone, 2)), events)
    }

    @Test fun folderAppsOfferMoveAndRemoveToTalkBack() {
        show(content(three))
        rule.onNodeWithContentDescription("Folder Tools, 3 apps").performClick()
        val node = rule.onNode(hasTestTag(maps.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet")))
        val actions = node.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Move left", "Move right", "Remove from folder"), actions.map { it.label })
        rule.runOnIdle { actions.first { it.label == "Move left" }.action() }
        assertEquals(listOf<GridEditEvent>(GridEditEvent.MoveInFolder("f", maps, 0)), events)
    }

    // ---- drag inside a folder ----

    private val launchedKeys = mutableListOf<AppKey>()

    private fun showLaunching(c: GridContent) {
        rule.setContent {
            GridPage(c, apps, false, { k, _ -> launchedKeys += k }, {}, { events += it }, gridSize, pickerApps = entries)
        }
        rule.onNodeWithContentDescription("Folder Tools, 3 apps").performClick()
    }

    private fun inSheet(key: AppKey) = rule.onNode(hasTestTag(key.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet")))

    /** Centre of [key]'s tile in the folder sheet's own coordinates. */
    private fun centreInSheet(key: AppKey): Offset {
        val sheet = rule.onNodeWithTag("folder-sheet").getBoundsInRoot()
        val b = inSheet(key).getBoundsInRoot()
        return Offset(((b.left + b.right) / 2 - sheet.left).value, ((b.top + b.bottom) / 2 - sheet.top).value)
    }

    /** Holds [from]'s tile, drags through the midpoint to each of [path] (sheet coordinates), and lifts. */
    private fun dragInSheet(from: AppKey, path: List<Offset> = emptyList()) {
        val start = centreInSheet(from)
        val sheet = rule.onNodeWithTag("folder-sheet")
        sheet.performTouchInput { down(start) }
        rule.mainClock.advanceTimeBy(800)
        var last = start
        for (to in path) {
            sheet.performTouchInput { moveTo((last + to) / 2f) }
            sheet.performTouchInput { moveTo(to) }
            last = to
        }
        sheet.performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test fun dragInFolderReordersApps() {
        showLaunching(content(three))
        dragInSheet(phone, listOf(centreInSheet(mail)))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.MoveInFolder("f", phone, 2)), events)
        assertTrue("a drag does not launch", launchedKeys.isEmpty())
        rule.onAllNodes(hasTestTag("menu-remove-from-folder")).assertCountEquals(0)
    }

    @Test fun holdWithoutMovingStillOpensTheMenu() {
        showLaunching(content(three))
        dragInSheet(maps)
        rule.onNodeWithTag("menu-remove-from-folder").assertIsDisplayed()
        assertTrue(events.isEmpty())
        assertTrue(launchedKeys.isEmpty())
    }

    @Test fun tapInFolderStillLaunches() {
        showLaunching(content(three))
        inSheet(maps).performClick()
        assertEquals(listOf(maps), launchedKeys)
    }

    @Test fun dragBackToItsOwnSlotChangesNothing() {
        showLaunching(content(three))
        val home = centreInSheet(maps)
        dragInSheet(maps, listOf(centreInSheet(mail), home))
        assertTrue("no move: $events", events.isEmpty())
    }

    @Test fun folderSheetLongPressOffersRemoveFromFolder() {
        openFolderAndLongPress(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))), maps)
        assertTrue("the long press did not launch", events.isEmpty())
        rule.onNodeWithTag("menu-remove-from-folder").assertIsDisplayed()
        rule.onNodeWithTag("menu-remove-from-folder").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.RemoveFromFolder("f", maps)), events)
    }

    @Test fun removeFromFolderOnAFullPageSaysSo() {
        // The folder fills the only 2 x 2 spot of a 2 x 1 grid: nowhere to put the app that comes out.
        openFolderAndLongPress(content(FolderItem("f", Cell(1, 0), "Tools", listOf(phone, maps)), columns = 2, rows = 1), maps)
        rule.onNodeWithTag("menu-remove-from-folder").performClick()
        assertTrue("the op is not even attempted: $events", events.isEmpty())
        rule.onNodeWithText("This page is full").assertIsDisplayed()
    }

    // ---- events to config ops ----

    private val config = RewindConfig(
        pages = listOf(Page("g", content(a, b))),
        homePageId = "g",
    )

    private fun RewindConfig.items() = (pages.single().content as GridContent).items

    @Test fun eventsMapToTheGridOps() {
        assertEquals(Cell(4, 4, 2, 2), GridEditEvent.Move("a", Cell(4, 4)).toOp("g")!!(config).items().first { it.id == "a" }.cell)
        assertEquals(listOf("b"), GridEditEvent.Remove("a").toOp("g")!!(config).items().map { it.id })
        assertTrue(GridEditEvent.MakeFolder("a", "b").toOp("g")!!(config).items().single() is FolderItem)
        assertEquals(Cell(2, 0, 2, 2), GridEditEvent.AddApp(mail, Cell(2, 0)).toOp("g")!!(config).items().last().cell)
        assertNull(GridEditEvent.LongPressEmpty.toOp("g"))
        assertNull(GridEditEvent.AppInfo(phone).toOp("g"))
    }

    /** Items without their ids (new items get fresh random ids), for comparing two configs. */
    private fun RewindConfig.shape() = items().map { when (it) { is AppItem -> it.copy(id = ""); is FolderItem -> it.copy(id = ""); is net.cybercoretech.rewind.model.WidgetItem -> it.copy(id = "") } }

    @Test fun newEventsMapToTheirOps() {
        val withFolder = config.copy(pages = listOf(Page("g", content(a, FolderItem("f", Cell(4, 4), "Tools", listOf(maps, mail, phone))))))
        assertEquals(config.placeApps("g", listOf(mail, maps)).shape(), GridEditEvent.AddApps(listOf(mail, maps)).toOp("g")!!(config).shape())
        assertEquals(config.addFolder("g", "AI", listOf(mail, maps)).shape(), GridEditEvent.AddFolder("AI", listOf(mail, maps)).toOp("g")!!(config).shape())
        assertEquals(withFolder.renameFolder("g", "f", "AI"), GridEditEvent.RenameFolder("f", "AI").toOp("g")!!(withFolder))
        assertEquals(withFolder.moveInFolder("g", "f", phone, 0), GridEditEvent.MoveInFolder("f", phone, 0).toOp("g")!!(withFolder))
        assertTrue(GridEditEvent.AddApps(listOf(mail)).toOp("g")!!(config).items().size == 3)
    }

    // ---- Per-folder options: cover gestures, menu, sorted moves ----

    private val cover = net.cybercoretech.rewind.model.FolderOptions(cover = true)

    private fun showInDrawerSwipe(c: GridContent, onUp: () -> Unit) {
        rule.setContent {
            androidx.compose.foundation.layout.Box(gridSize.drawerSwipe(onSwipeUp = onUp, onSwipeDown = {})) {
                GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize)
            }
        }
    }

    /** Swipes up 200 px from the middle of the folder at the bottom left (y 240..300). */
    private fun swipeUpFromFolder() {
        rule.onNodeWithTag("folder-f").performTouchInput {
            swipe(center, Offset(center.x, center.y - 200f), durationMillis = 200)
        }
        rule.waitForIdle()
    }

    @Test fun swipeUpOnCoverOpensTheFolder() {
        var drawer = 0
        showInDrawerSwipe(content(FolderItem("f", Cell(0, 8), "Tools", listOf(phone, maps), cover))) { drawer++ }
        swipeUpFromFolder()
        assertEquals(0, drawer)
        rule.onNodeWithTag("folder-sheet").assertExists()
    }

    @Test fun swipeUpOnPlainFolderStillReachesTheDrawer() {
        var drawer = 0
        showInDrawerSwipe(content(FolderItem("f", Cell(0, 8), "Tools", listOf(phone, maps)))) { drawer++ }
        swipeUpFromFolder()
        assertEquals(1, drawer)
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun openFolderMenuEntryOnlyForCover() {
        show(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps), cover)))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-open-folder").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
    }

    @Test fun plainFolderMenuHasNoOpenFolder() {
        show(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onAllNodes(hasTestTag("menu-open-folder")).assertCountEquals(0)
        rule.onNodeWithTag("menu-folder-options").assertExists()
    }

    @Test fun folderOptionsMenuSendsEvent() {
        show(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-folder-options").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.OpenFolderOptions("f")), events)
        rule.onAllNodes(hasTestTag("item-menu")).assertCountEquals(0)
    }

    @Test fun dragInSortedFolderSavesSortedOrderAndTurnsSortOff() {
        val hidden = AppKey("com.hidden", "Main", 0)
        // Saved Phone, hidden, Maps, Mail; sorted on show: Mail, Maps, Phone.
        val folder = FolderItem("f", Cell(0, 0), "Tools", listOf(phone, hidden, maps, mail), net.cybercoretech.rewind.model.FolderOptions(sortAz = true))
        show(content(folder))
        rule.onNodeWithContentDescription("Folder Tools, 3 apps").performClick()
        val node = rule.onNode(hasTestTag(phone.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet")))
        val moveLeft = node.fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move left" }
        rule.runOnIdle { moveLeft.action() }
        val expected = GridEditEvent.ReorderFolder("f", listOf(mail, phone, maps, hidden))
        assertEquals(listOf<GridEditEvent>(expected), events)
        val cfg = config.copy(pages = listOf(Page("g", content(folder))))
        val saved = expected.toOp("g")!!(cfg).items().single() as FolderItem
        assertEquals(listOf(mail, phone, maps, hidden), saved.apps)
        assertTrue(!saved.options.sortAz)
    }

    @Test fun holdingACoverFolderThenDraggingUpMovesIt() {
        show(content(FolderItem("f", Cell(0, 8), "Tools", listOf(phone, maps), cover)))
        holdAndDrag(from = Offset(30f, 270f), to = Offset(30f, 150f))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.Move("f", Cell(0, 4, 2, 2))), events)
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun gridMenuOffersChangeAndResetIcon() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onAllNodes(hasTestTag("menu-reset-icon")).assertCountEquals(0)
        rule.onNodeWithTag("menu-change-icon").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.ChangeIcon(phone)), events)
    }

    @Test fun gridMenuResetsACustomIcon() {
        rule.setContent { GridPage(content(a), apps, false, { _, _ -> }, {}, { events += it }, gridSize, customIcons = setOf(phone)) }
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-reset-icon").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.ResetIcon(phone)), events)
        assertEquals(net.cybercoretech.rewind.model.RewindConfig(pages = emptyList(), homePageId = "g"), GridEditEvent.ResetIcon(phone).toOp("g")!!(net.cybercoretech.rewind.model.RewindConfig(pages = emptyList(), homePageId = "g")))
    }

    // ---- Rename and Change icon on Grid pages ----

    @Test fun appMenuOffersRenameAndSavesIt() {
        show(content(a))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onAllNodes(hasTestTag("menu-reset-name")).assertCountEquals(0)
        rule.onNodeWithTag("menu-rename-app").performClick()
        rule.onNodeWithText("Rename app").assertIsDisplayed()
        rule.onNodeWithTag("folder-name-field").assertTextContains("Phone")
        nameFolder("Calls")
        assertEquals(listOf<GridEditEvent>(GridEditEvent.RenameApp("a", "Calls")), events)
    }

    @Test fun savingTheRealNameClearsIt() {
        show(content(a.copy(label = "Calls")))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-rename-app").performClick()
        nameFolder("Phone")
        assertEquals(listOf<GridEditEvent>(GridEditEvent.RenameApp("a", null)), events)
    }

    @Test fun renamedTileShowsItsNameAndResetNameClearsIt() {
        show(content(a.copy(label = "Calls")))
        rule.onNodeWithText("Calls").assertIsDisplayed()
        rule.onAllNodes(hasText("Phone")).assertCountEquals(0)
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-reset-name").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.RenameApp("a", null)), events)
    }

    @Test fun folderAppMenuOffersRenameAndChangeIcon() {
        openFolderAndLongPress(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))), maps)
        rule.onNodeWithTag("menu-change-icon").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.ChangeIcon(maps)), events)
    }

    @Test fun folderAppRenameIsSaved() {
        openFolderAndLongPress(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))), maps)
        rule.onNodeWithTag("menu-rename-app").performClick()
        nameFolder("Directions")
        assertEquals(listOf<GridEditEvent>(GridEditEvent.RenameInFolder("f", maps, "Directions")), events)
    }

    @Test fun folderAppNameShowsInTheSheetAndCanBeReset() {
        openFolderAndLongPress(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps), labels = listOf(net.cybercoretech.rewind.model.FolderLabel(maps, "Directions")))), maps)
        rule.onNode(hasText("Directions") and hasAnyAncestor(hasTestTag("folder-sheet")), useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("menu-reset-name").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.RenameInFolder("f", maps, null)), events)
    }

    @Test fun folderMenuOffersChangeIconAndResetOnlyWhenSet() {
        show(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onAllNodes(hasTestTag("menu-folder-reset-icon")).assertCountEquals(0)
        rule.onNodeWithTag("menu-folder-change-icon").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.ChangeFolderIcon("f")), events)
    }

    @Test fun folderMenuResetsItsIcon() {
        val icon = net.cybercoretech.rewind.model.FolderIcon(net.cybercoretech.rewind.model.ICON_REWIND, "games")
        show(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps), net.cybercoretech.rewind.model.FolderOptions(icon = icon))))
        holdAndDrag(from = Offset(30f, 30f))
        rule.onNodeWithTag("menu-folder-reset-icon").performClick()
        assertEquals(listOf<GridEditEvent>(GridEditEvent.ResetFolderIcon("f")), events)
    }

    @Test fun talkBackReadsTheTileName() {
        show(content(a.copy(label = "Calls")))
        val node = rule.onNode(hasTestTag(phone.tileTag())).fetchSemanticsNode()
        assertTrue(node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().contains("Calls"))
    }

    @Test fun renameAndFolderIconEventsMapToTheirOps() {
        val cfg = net.cybercoretech.rewind.model.RewindConfig(
            pages = listOf(net.cybercoretech.rewind.model.Page("g", content(a, FolderItem("f", Cell(2, 0), "Tools", listOf(maps, mail))))), homePageId = "g",
        )
        val renamed = GridEditEvent.RenameApp("a", "Calls").toOp("g")!!(cfg)
        assertEquals("Calls", ((renamed.pages[0].content as GridContent).items[0] as AppItem).label)
        val inFolder = GridEditEvent.RenameInFolder("f", maps, "Go").toOp("g")!!(cfg)
        assertEquals("Go", ((inFolder.pages[0].content as GridContent).items[1] as FolderItem).labelOf(maps))
        val icon = net.cybercoretech.rewind.model.FolderIcon(net.cybercoretech.rewind.model.ICON_REWIND, "games")
        val withIcon = cfg.setFolderIcon("g", "f", icon)
        assertEquals(null, ((GridEditEvent.ResetFolderIcon("f").toOp("g")!!(withIcon).pages[0].content as GridContent).items[1] as FolderItem).options.icon)
        assertEquals(null, GridEditEvent.ChangeFolderIcon("f").toOp("g"))
    }

    @Test fun homeDropsAPendingInFolderRename() {
        var signal by mutableStateOf(0)
        rule.setContent {
            GridPage(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))), apps, false, { _, _ -> }, {}, { events += it }, gridSize, closeFolderSignal = signal)
        }
        rule.onNodeWithContentDescription("Folder Tools, 2 apps").performClick()
        rule.onNode(hasTestTag(maps.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNode(hasTestTag(maps.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { up() }
        rule.waitForIdle()
        rule.onNodeWithTag("menu-rename-app").performClick()
        rule.onNodeWithTag("folder-name-field").assertExists()
        signal = 1
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Folder Tools, 2 apps").performClick()
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("folder-name-field")).assertCountEquals(0)
    }

    // ---- Layout lock ----

    private var unlocks = 0
    private fun showLocked(c: GridContent) = rule.setContent {
        GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize, locked = true, onUnlock = { unlocks++ })
    }

    @Test fun lockedAppMenuIsAppInfoAndUnlock() {
        showLocked(content(a))
        holdAndDrag(from = Offset(30f, 30f))
        for (t in listOf("menu-remove", "menu-rename-app", "menu-change-icon")) rule.onAllNodes(hasTestTag(t)).assertCountEquals(0)
        rule.onNodeWithTag("menu-app-info").assertExists()
        rule.onNodeWithTag("menu-unlock").performClick()
        assertEquals(1, unlocks)
        assertTrue(events.isEmpty())
    }

    @Test fun lockedFolderMenuIsOpenAndUnlock() {
        showLocked(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))))
        holdAndDrag(from = Offset(30f, 30f))
        for (t in listOf("menu-remove", "menu-rename", "menu-folder-options", "menu-folder-change-icon")) rule.onAllNodes(hasTestTag(t)).assertCountEquals(0)
        rule.onNodeWithTag("menu-open-folder").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
    }

    @Test fun lockedHoldAndDragMovesNothing() {
        showLocked(content(a))
        holdAndDrag(from = Offset(30f, 30f), to = Offset(150f, 150f))
        assertTrue("no edit: $events", events.none { it is GridEditEvent.Move || it is GridEditEvent.MakeFolder })
    }

    @Test fun lockedFolderSheetHasNoMoves() {
        showLocked(content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps))))
        rule.onNodeWithContentDescription("Folder Tools, 2 apps").performClick()
        rule.onNode(hasTestTag(maps.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNode(hasTestTag(maps.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).performTouchInput { up() }
        rule.waitForIdle()
        for (t in listOf("menu-move-left", "menu-move-right", "menu-remove-from-folder", "menu-rename-app", "menu-change-icon")) rule.onAllNodes(hasTestTag(t)).assertCountEquals(0)
        rule.onNodeWithTag("menu-unlock").assertExists()
    }
}
