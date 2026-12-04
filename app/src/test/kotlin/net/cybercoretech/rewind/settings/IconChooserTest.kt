package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.IconChoice
import org.junit.Assert.assertEquals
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
}
