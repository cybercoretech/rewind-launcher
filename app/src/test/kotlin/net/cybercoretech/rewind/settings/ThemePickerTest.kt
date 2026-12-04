package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class ThemePickerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val packs = listOf("plain", "phosphor", "neon-grid", "beveled").map { BuiltInPacks.PLAIN.copy(id = it, name = it) }
    private val picked = mutableListOf<String>()

    private fun show(selected: String) = rule.setContent {
        ThemePicker(packs = packs, selectedId = selected, onPick = { picked += it }, onClose = {})
    }

    private val isPackCard = SemanticsMatcher("tag starts with pack-") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("pack-") == true
    }

    @Test fun listsFourPacksPlainFirstAndMarksSelected() {
        show("neon-grid")
        val tags = rule.onAllNodes(isPackCard).fetchSemanticsNodes().map { it.config[SemanticsProperties.TestTag] }
        assertEquals(listOf("pack-plain", "pack-phosphor", "pack-neon-grid", "pack-beveled"), tags)
        val state = rule.onNodeWithTag("pack-neon-grid").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Selected", state)
        assertEquals(null, rule.onNodeWithTag("pack-plain").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
    }

    @Test fun pickAppliesPackId() {
        show("neon-grid")
        rule.onNodeWithTag("pack-beveled").performClick()
        assertEquals(listOf("beveled"), picked)
    }
}
