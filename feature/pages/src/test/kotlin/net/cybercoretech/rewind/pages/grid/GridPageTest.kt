package net.cybercoretech.rewind.pages.grid

import net.cybercoretech.rewind.theme.ui.folders.LocalFolderLook
import net.cybercoretech.rewind.model.FolderPreview
import net.cybercoretech.rewind.model.FolderOpen
import net.cybercoretech.rewind.model.FolderLook
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Context
import android.graphics.Rect as AndroidRect
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.height
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.pages.tileTag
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
class GridPageTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val maps = AppKey("com.maps", "Main", 0)
    private val mail = AppKey("com.mail", "Main", 0)
    private val work = AppKey("com.work", "Main", 10)
    private val apps = listOf(
        AppEntry(phone, "Phone", ProfileKind.PERSONAL),
        AppEntry(maps, "Maps", ProfileKind.PERSONAL),
        AppEntry(mail, "Mail", ProfileKind.PERSONAL),
    ).associateBy { it.key }

    // A 300 x 360 dp area at density 1: a 5 x 6 grid has 60 x 60 cells, 30 x 30 half-cells.
    private val gridSize = Modifier.size(300.dp, 360.dp)

    private fun content(vararg items: net.cybercoretech.rewind.model.GridItem) = GridContent(5, 6, items.toList())

    @Test fun itemsDrawnAtTheirCells() {
        val c = content(AppItem("a", Cell(4, 2, 2, 2), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        val b = rule.onNodeWithTag(phone.tileTag()).getBoundsInRoot()
        assertEquals(120f, b.left.value, 1f)
        assertEquals(60f, b.top.value, 1f)
        assertEquals(60f, b.width.value, 1f)
        assertEquals(60f, b.height.value, 1f)
    }

    @Test fun halfCellItemsSitBetweenColumns() {
        val c = content(AppItem("a", Cell(1, 1, 2, 2), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        val b = rule.onNodeWithTag(phone.tileTag()).getBoundsInRoot()
        assertEquals(30f, b.left.value, 1f)
        assertEquals(30f, b.top.value, 1f)
    }

    @Test fun labelsShownByDefault() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithText("Phone").assertIsDisplayed()
    }

    @Test fun labelsHiddenWhenSetToOff() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize, showLabels = false) }
        rule.onAllNodesWithText("Phone").assertCountEquals(0)
        // Still named for screen readers.
        rule.onNodeWithContentDescription("Phone").assertExists()
    }

    @Test fun tapLaunches() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        var launched: Pair<AppKey, AndroidRect?>? = null
        rule.setContent { GridPage(c, apps, false, { k, r -> launched = k to r }, {}, {}, gridSize) }
        rule.onNodeWithTag(phone.tileTag()).performClick()
        assertEquals(phone, launched?.first)
        assertNotNull(launched?.second)
    }

    @Test fun folderOpensSheet() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps)))
        var opened: String? = null
        var launched: AppKey? = null
        rule.setContent { GridPage(c, apps, false, { k, _ -> launched = k }, { opened = it }, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 2 apps").performClick()
        assertEquals("f", opened)
        rule.onNodeWithTag("folder-sheet").assertIsDisplayed()
        rule.onNode(hasText("Tools") and hasAnyAncestor(hasTestTag("folder-sheet"))).assertIsDisplayed()
        rule.onNodeWithText("Maps").performClick()
        assertEquals(maps, launched)
        rule.onAllNodesWithText("Maps").assertCountEquals(0) // sheet closed
    }

    @Test fun folderSheetClosesOnScrimTap() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone)))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 1 app").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        rule.onNodeWithTag("folder-scrim").performTouchInput { click(topLeft + androidx.compose.ui.geometry.Offset(2f, 2f)) }
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun unavailableAppsHiddenSlotKept() {
        val c = content(
            AppItem("a", Cell(0, 0), work), // profile paused: not in `apps`
            AppItem("b", Cell(2, 0), phone),
        )
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onAllNodesWithText("Work").assertCountEquals(0)
        rule.onAllNodesWithTagCount(work.tileTag(), 0)
        val b = rule.onNodeWithTag(phone.tileTag()).getBoundsInRoot()
        assertEquals(60f, b.left.value, 1f) // the neighbour did not reflow into the empty slot
        assertEquals(0f, b.top.value, 1f)
    }

    private val inSheet = hasAnyAncestor(hasTestTag("folder-sheet"))

    @Test fun unavailableFolderAppsHiddenFromSheet() {
        val c = content(FolderItem("f", Cell(0, 0), "Mixed", listOf(work, phone)))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Mixed, 1 app").performClick()
        rule.onAllNodes(hasTestTag(phone.tileTag()) and inSheet).assertCountEquals(1)
        rule.onAllNodes(hasTestTag(work.tileTag())).assertCountEquals(0)
    }

    @Test fun folderWithOnlyHiddenAppsStillDrawsAsFolder() {
        val c = content(FolderItem("f", Cell(0, 0), "Work", listOf(work)))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Work, 0 apps").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        rule.onAllNodes(SemanticsMatcher("an app tile") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("item-") == true } and inSheet).assertCountEquals(0)
    }

    @Test fun backClosesFolder() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone)))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 1 app").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun folderRemovedWhileOpenClosesAndDoesNotReopen() {
        val folder = FolderItem("f", Cell(0, 0), "Tools", listOf(phone))
        var c by mutableStateOf(content(folder))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 1 app").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        c = content()
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
        c = content(folder)
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun folderPreviewCapsAtFour() {
        val extra = (1..5).map { AppKey("com.extra$it", "Main", 0) }
        val all = apps + extra.associateWith { AppEntry(it, "Extra", ProfileKind.PERSONAL) }
        val c = content(FolderItem("f", Cell(0, 0), "Many", extra))
        rule.setContent { GridPage(c, all, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onAllNodes(hasTestTag("folder-preview-icon"), useUnmergedTree = true).assertCountEquals(4)
        rule.onNodeWithContentDescription("Folder Many, 5 apps").assertExists()
    }

    @Test fun longPressEmptyEmitsInsidePager() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        val events = mutableListOf<GridEditEvent>()
        rule.setContent {
            val pager = rememberPagerState { 2 }
            HorizontalPager(pager, gridSize) { GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize) }
        }
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(androidx.compose.ui.geometry.Offset(250f, 300f)) }
        assertEquals(listOf<GridEditEvent>(GridEditEvent.LongPressEmpty), events)
    }

    @Test fun openFolderSurvivesRecreation() {
        val restoration = StateRestorationTester(rule)
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone)))
        restoration.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 1 app").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag("folder-sheet").assertExists()
    }

    @Test fun leavingThePageClosesFolder() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone)))
        var active by mutableStateOf(true)
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize, active = active) }
        rule.onNodeWithContentDescription("Folder Tools, 1 app").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        active = false
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun homeSignalClosesFolder() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone)))
        var signal by mutableIntStateOf(0)
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize, closeFolderSignal = signal) }
        rule.onNodeWithContentDescription("Folder Tools, 1 app").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        signal++
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun smallTileHasA48dpTouchAreaWithoutChangingDrawnBounds() {
        val c = content(AppItem("a", Cell(2, 2, 1, 1), phone)) // 30 dp drawn
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        val node = rule.onNodeWithTag(phone.tileTag())
        val drawn = node.getBoundsInRoot()
        assertEquals(30f, drawn.width.value, 1f)
        assertEquals(30f, drawn.height.value, 1f)
        val touch = node.fetchSemanticsNode().touchBoundsInRoot
        val density = rule.density.density
        assertTrue("touch width ${touch.width / density}", touch.width / density >= 47.5f)
        assertTrue("touch height ${touch.height / density}", touch.height / density >= 47.5f)
    }

    @Test fun overlappingTouchAreasPreferDrawnTile() {
        // A (phone) at 60..90 is listed AFTER B (maps) at 90..120, so A is topmost in z-order and its 48 dp touch
        // area (to x = 99) overlaps B's drawn bounds. A tap at x = 95 is inside B's drawn bounds: B must win.
        val c = content(AppItem("b", Cell(3, 2, 1, 1), maps), AppItem("a", Cell(2, 2, 1, 1), phone))
        val launched = mutableListOf<AppKey>()
        rule.setContent { GridPage(c, apps, false, { k, _ -> launched += k }, {}, {}, gridSize) }
        rule.onNodeWithTag("page-grid").performTouchInput { click(androidx.compose.ui.geometry.Offset(95f, 75f)) }
        assertEquals(listOf(maps), launched)
    }

    @Test fun tapInExpandedAreaOutsideEveryDrawnTileLaunchesTheTile() {
        // x = 55 is 5 dp left of A (60..90) and inside A's 48 dp area; no tile is drawn there.
        val c = content(AppItem("b", Cell(3, 2, 1, 1), maps), AppItem("a", Cell(2, 2, 1, 1), phone))
        val launched = mutableListOf<AppKey>()
        rule.setContent { GridPage(c, apps, false, { k, _ -> launched += k }, {}, {}, gridSize) }
        rule.onNodeWithTag("page-grid").performTouchInput { click(androidx.compose.ui.geometry.Offset(55f, 75f)) }
        assertEquals(listOf(phone), launched)
    }

    @Test fun scrimIsLabelledAsAButton() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone)))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 1 app").performClick()
        rule.onNodeWithContentDescription("Close folder").assertHasClickAction()
    }

    @Test fun longPressOnEmptyCellEmitsEvent() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        val events = mutableListOf<GridEditEvent>()
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize) }
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(androidx.compose.ui.geometry.Offset(250f, 300f)) }
        assertEquals(listOf<GridEditEvent>(GridEditEvent.LongPressEmpty), events)
    }

    @Test fun longPressOnAnIconEmitsNothing() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        val events = mutableListOf<GridEditEvent>()
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize) }
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(androidx.compose.ui.geometry.Offset(20f, 20f)) }
        assertTrue(events.isEmpty())
    }

    @Test fun swipeOverIconsStillPagesThePager() {
        val c = content(AppItem("a", Cell(0, 0, 10, 12), phone))
        lateinit var pager: androidx.compose.foundation.pager.PagerState
        rule.setContent {
            pager = rememberPagerState { 2 }
            HorizontalPager(pager, gridSize) { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        }
        rule.onNodeWithTag(phone.tileTag()).performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
    }
    // ---- folder look ----

    private val many = (1..10).map { AppKey("com.app$it", "Main", 0) }
    private val manyApps = many.mapIndexed { i, k -> AppEntry(k, "App ${i + 1}", ProfileKind.PERSONAL) }.associateBy { it.key }

    private fun showLook(look: FolderLook, c: GridContent, shown: Map<AppKey, AppEntry> = manyApps, onLaunch: () -> Unit = {}, blur: ((Int) -> Unit)? = null) =
        rule.setContent {
            CompositionLocalProvider(LocalFolderLook provides look, LocalWindowBlur provides blur) {
                GridPage(c, shown, false, { _, _ -> onLaunch() }, {}, {}, gridSize)
            }
        }

    private fun previews() = rule.onAllNodesWithTag("folder-preview-icon", useUnmergedTree = true)

    @Test fun previewShowsAtMostItsCount() {
        showLook(FolderLook(preview = FolderPreview.GRID_3), content(FolderItem("f", Cell(0, 0), "Two", many.take(2))))
        previews().assertCountEquals(2)
    }

    @Test fun previewCountsPerStyle() {
        var look by mutableStateOf(FolderLook(preview = FolderPreview.GRID_3))
        val c = content(FolderItem("f", Cell(0, 0), "Ten", many))
        rule.setContent { CompositionLocalProvider(LocalFolderLook provides look) { GridPage(c, manyApps, false, { _, _ -> }, {}, {}, gridSize) } }
        previews().assertCountEquals(9)
        look = FolderLook(preview = FolderPreview.STACK); rule.waitForIdle()
        previews().assertCountEquals(3)
        look = FolderLook(preview = FolderPreview.FIRST); rule.waitForIdle()
        previews().assertCountEquals(1)
        look = FolderLook(); rule.waitForIdle()
        previews().assertCountEquals(4)
    }

    @Test fun previewSkipsHiddenApps() {
        val visible = manyApps - many[0]
        showLook(FolderLook(preview = FolderPreview.FIRST), content(FolderItem("f", Cell(0, 0), "Two", many.take(2))), shown = visible)
        previews().assertCountEquals(1)
        rule.onNodeWithTag("folder-f").assert(hasContentDescription("1 app", substring = true))
    }

    @Test fun clearFolderStillTappable() {
        showLook(FolderLook(opacity = 0), content(FolderItem("f", Cell(0, 0), "Tools", many.take(2))))
        rule.onNodeWithTag("folder-f").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
    }

    @Test fun fullScreenFolderFillsThePage() {
        showLook(FolderLook(open = FolderOpen.FULL_SCREEN), content(FolderItem("f", Cell(0, 0), "Tools", many.take(2))))
        rule.onNodeWithTag("folder-f").performClick()
        val sheet = rule.onNodeWithTag("folder-sheet").getBoundsInRoot()
        val root = rule.onRoot().getBoundsInRoot()
        assertEquals(root.width.value, sheet.width.value, 1f)
    }

    @Test fun blurOnlyWhileOpen() {
        showLook(FolderLook(blur = true), content(FolderItem("f", Cell(0, 0), "Tools", many.take(2))), blur = {})
        rule.onNodeWithTag("page-grid").assert(SemanticsMatcher.keyNotDefined(GridBlurred))
        rule.onNodeWithTag("folder-f").performClick()
        rule.onNodeWithTag("page-grid").assert(SemanticsMatcher.keyIsDefined(GridBlurred))
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("page-grid").assert(SemanticsMatcher.keyNotDefined(GridBlurred))
    }

    @Test fun blurClearsWhenFolderCloses() {
        val radii = mutableListOf<Int>()
        showLook(FolderLook(blur = true), content(FolderItem("f", Cell(0, 0), "Tools", many.take(2))), blur = { radii += it })
        rule.onNodeWithTag("folder-f").performClick()
        rule.onNodeWithTag(many[0].tileTag()).performClick()
        rule.waitForIdle()
        assertEquals(listOf(48, 0), radii)
        rule.onNodeWithTag("page-grid").assert(SemanticsMatcher.keyNotDefined(GridBlurred))
    }

    @Test fun circlePreviewStaysInsideTheCircle() {
        showLook(FolderLook(shape = net.cybercoretech.rewind.model.FolderShape.CIRCLE), content(FolderItem("f", Cell(0, 0), "Four", many.take(4))))
        val icons = previews().fetchSemanticsNodes().map { it.boundsInRoot }
        val face = icons.reduce { a, b -> a.copy(left = minOf(a.left, b.left), top = minOf(a.top, b.top), right = maxOf(a.right, b.right), bottom = maxOf(a.bottom, b.bottom)) }
        val tile = rule.onNodeWithTag("folder-f").fetchSemanticsNode().boundsInRoot
        // The folder face is centred in the tile; a circle of diameter d holds a centred square of side d / sqrt 2.
        val d = minOf(tile.width, tile.height) * 0.6f  // iconSize is 60 % of the cell (IconFraction)
        val half = d / 2f / kotlin.math.sqrt(2f)
        assertTrue("preview ${face.width} wide, inner square ${half * 2}", face.width <= half * 2 + 1f && face.height <= half * 2 + 1f)
    }

    @Test fun noBlurWhenOff() {
        val radii = mutableListOf<Int>()
        showLook(FolderLook(), content(FolderItem("f", Cell(0, 0), "Tools", many.take(2))), blur = { radii += it })
        rule.onNodeWithTag("folder-f").performClick()
        rule.onNodeWithTag("page-grid").assert(SemanticsMatcher.keyNotDefined(GridBlurred))
        assertEquals(emptyList<Int>(), radii)
    }


    // ---- Per-folder options ----

    private class RecordingIcons : net.cybercoretech.rewind.pages.IconLoader {
        val keys = java.util.concurrent.ConcurrentLinkedQueue<AppKey>()
        override fun load(key: AppKey, sizePx: Int): androidx.compose.ui.graphics.ImageBitmap? { keys += key; return null }
    }

    private val fruit = listOf(AppKey("com.banana", "Main", 0), AppKey("com.apple", "Main", 0), AppKey("com.cherry", "Main", 0))
    private val fruitApps = listOf("banana", "Apple", "cherry").mapIndexed { i, l -> AppEntry(fruit[i], l, ProfileKind.PERSONAL) }.associateBy { it.key }

    private fun showOptions(
        c: GridContent,
        shown: Map<AppKey, AppEntry> = manyApps,
        look: FolderLook = FolderLook(),
        icons: net.cybercoretech.rewind.pages.IconLoader = net.cybercoretech.rewind.pages.IconLoader.None,
        launched: MutableList<AppKey> = mutableListOf(),
    ) = rule.setContent {
        CompositionLocalProvider(LocalFolderLook provides look) {
            GridPage(c, shown, false, { k, _ -> launched += k }, {}, {}, gridSize, icons = icons)
        }
    }

    private fun folderOf(apps: List<AppKey>, opts: net.cybercoretech.rewind.model.FolderOptions, id: String = "f", title: String = "Four", cell: Cell = Cell(0, 0)) =
        FolderItem(id, cell, title, apps, opts)

    @Test fun folderShapeOverrideWins() {
        showOptions(content(folderOf(many.take(4), net.cybercoretech.rewind.model.FolderOptions(shape = net.cybercoretech.rewind.model.FolderShape.CIRCLE))))
        val icons = previews().fetchSemanticsNodes().map { it.boundsInRoot }
        val width = icons.maxOf { it.right } - icons.minOf { it.left }
        val tile = rule.onNodeWithTag("folder-f").fetchSemanticsNode().boundsInRoot
        val d = minOf(tile.width, tile.height) * 0.6f
        val inner = d / kotlin.math.sqrt(2f)
        assertTrue("preview $width wide, inner square $inner", width <= inner + 1f)
    }

    @Test fun hideLabelHidesOnlyThatFolder() {
        showOptions(content(
            folderOf(many.take(2), net.cybercoretech.rewind.model.FolderOptions(hideLabel = true), id = "h", title = "Hidden"),
            folderOf(many.drop(2).take(2), net.cybercoretech.rewind.model.FolderOptions(), id = "s", title = "Shown", cell = Cell(2, 0)),
        ))
        rule.onNodeWithText("Hidden").assertDoesNotExist()
        rule.onNodeWithText("Shown").assertExists()
        rule.onNodeWithTag("folder-h").assert(hasContentDescription("Hidden", substring = true))
    }

    @Test fun sortIgnoresCase() {
        showOptions(content(folderOf(fruit, net.cybercoretech.rewind.model.FolderOptions(sortAz = true))), shown = fruitApps)
        rule.onNodeWithTag("folder-f").performClick()
        fun left(label: String) = rule.onNode(hasText(label) and hasAnyAncestor(hasTestTag("folder-sheet")), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.center.let { it.y to it.x }
        // Reading order: row first, then column (the sheet wraps to 2 columns on the test screen).
        val at = listOf("Apple", "banana", "cherry").map(::left)
        assertEquals("positions $at", at.sortedWith(compareBy({ it.first }, { it.second })), at)
        assertEquals("positions $at", 3, at.distinct().size)
    }

    @Test fun sortedPreviewUsesSortedOrder() {
        val rec = RecordingIcons()
        showOptions(
            content(folderOf(fruit, net.cybercoretech.rewind.model.FolderOptions(sortAz = true))), shown = fruitApps,
            look = FolderLook(preview = FolderPreview.FIRST), icons = rec,
        )
        rule.waitUntil(5_000) { rec.keys.isNotEmpty() }
        rule.waitForIdle()
        assertEquals(setOf(AppKey("com.apple", "Main", 0)), rec.keys.toSet())
    }

    @Test fun coverTapLaunchesFirstApp() {
        val launched = mutableListOf<AppKey>()
        showOptions(content(folderOf(many.take(3), net.cybercoretech.rewind.model.FolderOptions(cover = true))), launched = launched)
        rule.onNodeWithTag("folder-cover-mark", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("folder-f").performClick()
        assertEquals(listOf(many[0]), launched)
        rule.onNodeWithTag("folder-sheet").assertDoesNotExist()
    }

    @Test fun coverFirstAppSkipsHidden() {
        val launched = mutableListOf<AppKey>()
        showOptions(content(folderOf(many.take(3), net.cybercoretech.rewind.model.FolderOptions(cover = true))), shown = manyApps - many[0], launched = launched)
        rule.onNodeWithTag("folder-f").performClick()
        assertEquals(listOf(many[1]), launched)
    }

    @Test fun coverWithEveryAppHiddenActsAsAFolder() {
        val launched = mutableListOf<AppKey>()
        showOptions(content(folderOf(many.take(2), net.cybercoretech.rewind.model.FolderOptions(cover = true))), shown = manyApps - many[0] - many[1], launched = launched)
        rule.onNodeWithTag("folder-cover-mark", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("folder-f").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        assertTrue(launched.isEmpty())
    }

    @Test fun coverSpeaksAsAFolder() {
        showOptions(content(folderOf(many.take(3), net.cybercoretech.rewind.model.FolderOptions(cover = true))))
        val node = rule.onNodeWithTag("folder-f").fetchSemanticsNode()
        assertTrue(node.config[SemanticsProperties.ContentDescription].joinToString().contains("Four"))
        assertEquals("Open App 1", node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].label)
        val open = node.config[androidx.compose.ui.semantics.SemanticsActions.CustomActions].first { it.label == "Open folder" }
        rule.runOnIdle { open.action() }
        rule.onNodeWithTag("folder-sheet").assertExists()
    }

    // ---- A folder's chosen icon ----

    private class ChosenIcons(private val result: androidx.compose.ui.graphics.ImageBitmap?) : net.cybercoretech.rewind.pages.IconLoader {
        val asked = java.util.concurrent.ConcurrentLinkedQueue<net.cybercoretech.rewind.model.FolderIcon>()
        override fun load(key: AppKey, sizePx: Int): androidx.compose.ui.graphics.ImageBitmap? = null
        override fun folderIcon(icon: net.cybercoretech.rewind.model.FolderIcon, sizePx: Int): androidx.compose.ui.graphics.ImageBitmap? { asked += icon; return result }
    }

    private val games = net.cybercoretech.rewind.model.FolderIcon(net.cybercoretech.rewind.model.ICON_REWIND, "games")
    private fun folderIconShown() = rule.onAllNodes(hasTestTag("folder-icon"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun folderWithIconShowsItInsteadOfPreviews() {
        val loader = ChosenIcons(androidx.compose.ui.graphics.ImageBitmap(8, 8))
        showOptions(content(folderOf(many.take(4), net.cybercoretech.rewind.model.FolderOptions(icon = games))), icons = loader)
        rule.waitUntil(5_000) { folderIconShown() }
        assertEquals(games, loader.asked.first())
        previews().assertCountEquals(0)
    }

    @Test fun folderIconMissingFallsBackToPreviews() {
        val loader = ChosenIcons(null)
        showOptions(content(folderOf(many.take(4), net.cybercoretech.rewind.model.FolderOptions(icon = games))), icons = loader)
        rule.waitUntil(5_000) { previews().fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("folder-icon", useUnmergedTree = true).assertDoesNotExist()
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun coverFolderWithIconShowsTheIconAndTapOpensFirstApp() {
        val launched = mutableListOf<AppKey>()
        val loader = ChosenIcons(androidx.compose.ui.graphics.ImageBitmap(8, 8))
        showOptions(content(folderOf(many.take(3), net.cybercoretech.rewind.model.FolderOptions(cover = true, icon = games))), icons = loader, launched = launched)
        rule.waitUntil(5_000) { folderIconShown() }
        rule.onNodeWithTag("folder-cover-mark", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("folder-f").performClick()
        assertEquals(listOf(many[0]), launched)
    }

    @Test fun labelScaleChangesLabelSize() {
        val c = content(AppItem("a", Cell(0, 0), many[0]))
        var scale by androidx.compose.runtime.mutableStateOf(net.cybercoretech.rewind.pages.HomeScale())
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(net.cybercoretech.rewind.pages.LocalHomeScale provides scale) {
                GridPage(c, manyApps, false, { _, _ -> }, {}, {}, gridSize)
            }
        }
        val before = run {
            val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            rule.onNodeWithText("App 1", useUnmergedTree = true).fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
            layouts.first().layoutInput.style.fontSize.value
        }
        scale = net.cybercoretech.rewind.pages.HomeScale(label = 1.15f)
        rule.waitForIdle()
        val after = run {
            val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            rule.onNodeWithText("App 1", useUnmergedTree = true).fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
            layouts.first().layoutInput.style.fontSize.value
        }
        assertTrue("label grew: $before -> $after", after > before)
    }

}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagCount(tag: String, n: Int) =
    onAllNodes(hasTestTag(tag)).assertCountEquals(n)
