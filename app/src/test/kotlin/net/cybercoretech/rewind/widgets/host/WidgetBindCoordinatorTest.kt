// Vendored from Ghostdeck app/src/test/kotlin/net/cybercoretech/ghostdeck/widgets/host/WidgetBindCoordinatorTest.kt @ 9f5b23f (branch feat/m2-widgets).
package net.cybercoretech.rewind.widgets.host

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.UserHandle
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.testutil.FakeHostOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetBindCoordinatorTest {
    private val user: UserHandle = android.os.Process.myUserHandle()
    private val entry = ProviderEntry(ComponentName("com.example", "com.example.W"), user, "W", "Example", 0, minWidthDp = 180, minHeightDp = 110)
    private val target = WidgetTarget(pageId = "g", rebindItemId = null)

    private class Manager(var binds: Boolean = true, var configure: Boolean = false) : WidgetManagerOps {
        override fun bindIfAllowed(id: Int, user: UserHandle, provider: ComponentName) = binds
        override fun needsConfigure(id: Int) = configure
        override fun userSerial(user: UserHandle) = 0L
    }

    private val host = FakeHostOps()
    private val manager = Manager()
    private val flow = WidgetBindFlow(host, manager)
    private val bindIntents = mutableListOf<Intent>()
    private val configured = mutableListOf<Int>()
    private val added = mutableListOf<Triple<WidgetRef, ProviderEntry, WidgetTarget>>()
    private var commit: ((Boolean) -> Unit)? = null
    private var launchThrows = false
    private val failures = mutableListOf<String>()

    private fun coordinator() = WidgetBindCoordinator(
        flow,
        launchBind = { if (launchThrows) throw android.content.ActivityNotFoundException() else bindIntents += it },
        launchConfigure = { if (launchThrows) throw SecurityException() else configured += it },
        addWidget = { ref, e, t, done -> added += Triple(ref, e, t); commit = done },
        onFailed = { failures += it },
    )

    @Test fun permissionThenConfigureThenDoneAddsForTheTarget() {
        manager.binds = false
        manager.configure = true
        val c = coordinator()
        c.start(entry, target)
        assertEquals(AppWidgetManager.ACTION_APPWIDGET_BIND, bindIntents.single().action)
        assertTrue(c.busy)
        manager.binds = true
        c.onBindResult(true)
        assertEquals(listOf(100), configured)
        c.onConfigureResult(true)
        val (ref, e, t) = added.single()
        assertEquals(100, ref.appWidgetId)
        assertEquals(entry, e)
        assertEquals(target, t)
        assertTrue("the id is protected until the save is done", c.busy && flow.inFlightId == 100)
        commit!!(true)
        assertNull(flow.inFlightId)
        assertFalse(c.busy)
        assertTrue(host.deleted.isEmpty())
    }

    @Test fun anAddThatDidNotSaveGivesTheIdBack() {
        val c = coordinator()
        c.start(entry, target)
        commit!!(false)
        assertEquals(listOf(100), host.deleted)
        assertFalse(c.busy)
    }

    @Test fun aSecondBindIsRefusedWhileOneIsInFlight() {
        manager.binds = false
        val c = coordinator()
        c.start(entry, target)
        c.start(entry, target)
        assertEquals("the pending id was not cancelled for a new one", 1, bindIntents.size)
        assertTrue(host.deleted.isEmpty())
    }

    @Test fun deniedPermissionDeletesTheId() {
        manager.binds = false
        val c = coordinator()
        c.start(entry, target)
        c.onBindResult(false)
        assertEquals(listOf(100), host.deleted)
        assertFalse(c.busy)
        assertTrue(added.isEmpty())
    }

    @Test fun aLaunchThatThrowsCancelsAndSaysSo() {
        manager.binds = false
        launchThrows = true
        val c = coordinator()
        c.start(entry, target)
        assertEquals(listOf(100), host.deleted)
        assertFalse(c.busy)
        assertEquals(1, failures.size)
    }

    @Test fun aResultAfterProcessDeathIsIgnored() {
        val c = coordinator()
        c.onBindResult(true)
        c.onConfigureResult(true)
        assertTrue(added.isEmpty() && host.deleted.isEmpty() && failures.isEmpty())
    }

    /** Review Focus 2: the bind dialog answered after the activity was recreated still lands the widget. */
    @Test fun coordinatorSurvivesRecreation() {
        manager.binds = false
        val first = coordinator()
        first.start(entry, target)
        val saved = first.pending
        manager.binds = true
        val second = coordinator().also { it.restore(saved) }
        assertTrue(second.busy)
        second.onBindResult(true)
        assertEquals(entry to target, added.single().second to added.single().third)
    }

    @Test fun cellsRoundUpAndStayAtLeastOne() {
        assertEquals(3 to 2, entry.cells(cellWidthDp = 72f, cellHeightDp = 90f))
        assertEquals(1 to 1, entry.copy(minWidthDp = 0, minHeightDp = 0).cells(72f, 90f))
    }
}
