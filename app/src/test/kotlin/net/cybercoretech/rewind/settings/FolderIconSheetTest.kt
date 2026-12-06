package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderIcon
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.FolderOptions
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class FolderIconSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val folder = FolderItem("f", Cell(0, 0), "Games", listOf(AppKey("a", "A", 0), AppKey("b", "B", 0)))
    private val picks = mutableListOf<FolderIcon>()
    private var resets = 0

    private fun show(f: FolderItem = folder) = rule.setContent {
        FolderIconSheet(
            folder = f, packs = listOf(IconPack("com.pack", "Pack")), iconNames = { listOf("joystick", "camera") },
            icons = IconLoader.None, onPick = { picks += it }, onReset = { resets++ }, onClose = {},
        )
    }

    @Test fun picksAGlyph() {
        show()
        rule.onNodeWithTag("fi-grid").performScrollToKey("games")
        rule.onNodeWithTag("fi-icon-games").performClick()
        assertEquals(listOf(FolderIcon(ICON_REWIND, "games")), picks)
    }

    @Test fun picksAPackIcon() {
        show()
        rule.onNodeWithTag("fi-source-com.pack").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("fi-icon-joystick")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("fi-icon-joystick").performClick()
        assertEquals(listOf(FolderIcon("com.pack", "joystick")), picks)
    }

    @Test fun hasNoOwnIconAndResetOnlyWhenSet() {
        show()
        rule.onNodeWithTag("ci-source-own").assertDoesNotExist()
        rule.onNodeWithTag("fi-source-own").assertDoesNotExist()
        rule.onNodeWithTag("fi-reset").assertDoesNotExist()
    }

    @Test fun resetsAChosenIcon() {
        show(folder.copy(options = FolderOptions(icon = FolderIcon(ICON_REWIND, "games"))))
        rule.onNodeWithTag("fi-reset").performClick()
        assertEquals(1, resets)
    }
}
