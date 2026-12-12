package net.cybercoretech.rewind.pages.list

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.DropTarget
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.drag.DropRefusal
import net.cybercoretech.rewind.pages.drag.HomeDragState
import net.cybercoretech.rewind.pages.drag.Hover
import net.cybercoretech.rewind.pages.drag.LocalHomeDrag
import net.cybercoretech.rewind.pages.modules.ModulesPage
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** A list page answers drags from the home screen with a favourites slot, or a refusal. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ListDropTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val a = key("a")
    private val b = key("b")
    private val c = key("c")
    private val incoming = key("new")
    private val entries = listOf(a, b, c, incoming).map { AppEntry(it, it.packageName.removePrefix("com."), ProfileKind.PERSONAL) }
    private val apps = entries.associateBy { it.key }
    private val drag = HomeDragState()
    private val src = DragSource.Grid("g", "x")
    private val clock = { ZonedDateTime.of(2026, 12, 11, 9, 0, 0, 0, ZoneId.of("UTC")) }

    private fun show(refusal: (AppKey) -> DropRefusal? = { null }, draggedKey: (DragSource) -> AppKey? = { incoming }) {
        rule.setContent {
            CompositionLocalProvider(LocalHomeDrag provides drag) {
                ListPage(
                    content = ListContent(listOf(a, b, c)), apps = apps, visible = entries, previews = emptyMap(),
                    onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> }, clock = clock,
                    pageId = "l", refusal = refusal, draggedKey = draggedKey,
                )
            }
        }
        rule.runOnIdle { drag.settle("l") }
    }

    private fun rowBounds(k: AppKey) = rule.onNodeWithTag(k.rowTag()).fetchSemanticsNode().boundsInRoot

    private fun hoverAt(p: Offset) {
        rule.runOnIdle {
            if (drag.active) drag.move(p) else drag.start(src, p) {}
            Snapshot.sendApplyNotifications()
        }
        rule.waitForIdle()
    }

    @Test fun hoverBetweenRowsAcceptsThatSlot() {
        show()
        val r = rowBounds(a)
        hoverAt(Offset(r.center.x, r.bottom - 2f)) // bottom half of row 0
        assertEquals(Hover.Accept(DropTarget.ListFavourite("l", 1)), drag.hover)
        rule.onNodeWithTag("list-drop-marker").assertExists()
    }

    @Test fun hoverTopHalfOfFirstRowIsTheStart() {
        show()
        val r = rowBounds(a)
        hoverAt(Offset(r.center.x, r.top + 2f))
        assertEquals(Hover.Accept(DropTarget.ListFavourite("l", 0)), drag.hover)
    }

    @Test fun hoverBelowLastRowIsTheEnd() {
        show()
        val r = rowBounds(c)
        hoverAt(Offset(r.center.x, r.bottom + 40f))
        assertEquals(Hover.Accept(DropTarget.ListFavourite("l", 3)), drag.hover)
    }

    @Test fun fullListRefuses() {
        show(refusal = { DropRefusal.FULL })
        val r = rowBounds(a)
        hoverAt(r.center)
        assertEquals(Hover.Refuse(DropRefusal.FULL), drag.hover)
        rule.onNodeWithTag("list-drop-marker").assertDoesNotExist()
    }

    @Test fun folderItemRefused() {
        show(draggedKey = { null })
        hoverAt(rowBounds(a).center)
        assertEquals(Hover.Refuse(DropRefusal.NOT_HERE), drag.hover)
    }

    @Test fun modulesPageRefuses() {
        rule.setContent {
            CompositionLocalProvider(LocalHomeDrag provides drag) {
                ModulesPage(
                    ModulesConfig(), entries, IconLoader.None, { _, _ -> }, {}, {}, {}, {}, null, {}, pageId = "m",
                )
            }
        }
        rule.runOnIdle { drag.settle("m") }
        hoverAt(Offset(50f, 50f))
        assertEquals(Hover.Refuse(DropRefusal.NOT_HERE), drag.hover)
    }
}
