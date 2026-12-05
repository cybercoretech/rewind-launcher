package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.IconChoice
import org.junit.Assert.assertEquals
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class IconChooserTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val picks = mutableListOf<IconChoice>()

    private fun show(choice: IconChoice) = rule.setContent {
        IconChooser(installed = listOf(IconPack("com.x.pack", "X Pack")), choice = choice, onPick = { picks += it }, onClose = {})
    }

    @Test fun externalPackRowsAndPick() {
        show(IconChoice.Rewind)
        rule.onNodeWithTag("icons-pack-com.x.pack").performClick()
        assertEquals(listOf<IconChoice>(IconChoice.External("com.x.pack")), picks)
    }

    @Test fun rewindAndSystemRowsPickAndShowSelection() {
        show(IconChoice.System)
        rule.onNodeWithTag("icons-system").assertIsSelected()
        rule.onNodeWithTag("icons-rewind").performClick()
        assertEquals(listOf<IconChoice>(IconChoice.Rewind), picks)
    }

    // ---- previews ----

    private fun k(n: String) = AppKey("com.$n", "Main", 0)

    private class RecordingIcons : IconLoader {
        val asked = mutableSetOf<IconChoice>()
        override fun load(key: AppKey, sizePx: Int) = null
        override fun preview(choice: IconChoice): IconLoader { asked += choice; return IconLoader.None }
    }

    @Test fun everyRowShowsTheSameApps() {
        val rec = RecordingIcons()
        val apps = listOf(k("a"), k("b"), k("c"))
        rule.setContent {
            IconChooser(installed = listOf(IconPack("com.x.pack", "X Pack")), choice = IconChoice.Rewind, onPick = {}, onClose = {}, previewApps = apps, icons = rec)
        }
        for (row in listOf("icons-rewind", "icons-system", "icons-pack-com.x.pack")) {
            rule.onAllNodes(hasTestTag("icon-preview") and hasAnyAncestor(hasTestTag("$row-preview")), useUnmergedTree = true).assertCountEquals(3)
        }
        assertEquals(setOf(IconChoice.Rewind, IconChoice.Retro80, IconChoice.Retro90, IconChoice.System, IconChoice.External("com.x.pack")), rec.asked)
    }

    @Test fun rowsWithoutAppsStillPick() {
        rule.setContent { IconChooser(installed = emptyList(), choice = IconChoice.Rewind, onPick = { picks += it }, onClose = {}, previewApps = emptyList()) }
        rule.onAllNodes(hasTestTag("icon-preview"), useUnmergedTree = true).assertCountEquals(0)
        rule.onNodeWithTag("icons-system").performClick()
        assertEquals(listOf<IconChoice>(IconChoice.System), picks)
    }

    private fun cfg(home: Page, dock: List<AppKey>) = RewindConfig(pages = listOf(home), homePageId = home.id, dock = dock)

    @Test fun previewAppsFromAGridHome() {
        val grid = Page("g", GridContent(items = listOf(
            AppItem("1", Cell(0, 0), k("a1")),
            FolderItem("f", Cell(2, 0), "F", listOf(k("f1"), k("f2"))),
            AppItem("2", Cell(4, 0), k("a2")),
        )))
        val all = setOf("d1", "d2", "a1", "a2", "f1", "f2").map(::k).toSet()
        assertEquals(listOf("d1", "d2", "a1", "a2", "f1").map(::k), previewApps(cfg(grid, listOf(k("d1"), k("d2"))), all))
    }

    @Test fun previewAppsFromAListHome() {
        val list = Page("l", ListContent(listOf(k("l1"), k("l2"))))
        val all = setOf("d1", "l1", "l2").map(::k).toSet()
        assertEquals(listOf("d1", "l1", "l2").map(::k), previewApps(cfg(list, listOf(k("d1"))), all))
    }

    @Test fun previewAppsSkipHiddenAndRepeats() {
        val list = Page("l", ListContent(listOf(k("d1"), k("h"), k("l1"))))
        val visible = setOf("d1", "l1").map(::k).toSet()
        assertEquals(listOf("d1", "l1").map(::k), previewApps(cfg(list, listOf(k("d1"), k("h"))), visible))
    }

    @Test fun closingTheChooserEndsPreviews() {
        var ended = 0
        val loader = object : IconLoader {
            override fun load(key: AppKey, sizePx: Int) = null
            override fun endPreviews() { ended++ }
        }
        var open by androidx.compose.runtime.mutableStateOf(true)
        rule.setContent {
            if (open) IconChooser(installed = emptyList(), choice = IconChoice.Rewind, onPick = {}, onClose = {}, previewApps = listOf(k("a")), icons = loader)
        }
        assertEquals(0, ended)
        open = false
        rule.waitForIdle()
        assertEquals(1, ended)
    }

    @Test fun retroRowsAreListed() {
        show(IconChoice.Rewind)
        rule.onNodeWithTag("icons-retro80").performClick()
        rule.onNodeWithTag("icons-retro90").performClick()
        assertEquals(listOf<IconChoice>(IconChoice.Retro80, IconChoice.Retro90), picks)
    }
}
