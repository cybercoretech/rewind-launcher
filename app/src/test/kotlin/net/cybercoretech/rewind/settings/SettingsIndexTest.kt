package net.cybercoretech.rewind.settings

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsIndexTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private fun search(q: String) = searchSettings(q) { context.getString(it) }.map { it.id }

    @Test fun idsAreUnique() {
        assertEquals(SETTINGS_INDEX.size, SETTINGS_INDEX.map { it.id }.toSet().size)
    }

    @Test fun gridFindsDesktopGridAndGridLabelsAndDrawerStyle() {
        val hits = search("grid")
        assertTrue(hits.toString(), hits.containsAll(listOf("grid", "grid-labels", "drawer-style")))
        assertTrue(hits.indexOf("grid") < hits.indexOf("drawer-style"))
    }

    @Test fun sectionTitleMatchesEveryRowInIt() {
        assertEquals(listOf("swipe-up", "swipe-down"), search("gestures"))
    }

    @Test fun emptyQueryFindsNothing() {
        assertEquals(emptyList<String>(), search(""))
    }
}
