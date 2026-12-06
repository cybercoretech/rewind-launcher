package net.cybercoretech.rewind.pages.list

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import java.time.ZoneOffset
import java.time.ZonedDateTime
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BadgeContent
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.badges.BadgeEnv
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ListBadgeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val messages = AppKey("com.messages", "com.messages.Main", 0)
    private val apps = mapOf(messages to AppEntry(messages, "Messages", ProfileKind.PERSONAL))

    private fun show(count: Int, settings: BadgeSettings = BadgeSettings(), showIcons: Boolean = false) = rule.setContent {
        RewindTheme(BuiltInPacks.PLAIN, plainFont = false, reducedMotion = false) {
            CompositionLocalProvider(LocalBadges provides BadgeEnv(settings) { if (it == messages) count else 0 }) {
                Box(Modifier.fillMaxWidth().height(500.dp)) {
                    ListPage(
                        content = ListContent(listOf(messages)),
                        apps = apps,
                        visible = apps.values.toList(),
                        previews = emptyMap(),
                        onLaunch = { _, _ -> },
                        onSwipeAction = { _, _ -> },
                        clock = { ZonedDateTime.of(2026, 12, 4, 9, 5, 0, 0, ZoneOffset.UTC) },
                        swipeDirs = setOf(SwipeDir.RIGHT),
                        showIcons = showIcons,
                    )
                }
            }
        }
    }

    @Test fun aRowShowsACountChip() {
        show(7)
        rule.onNodeWithTag("row-badge", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("7", useUnmergedTree = true).assertExists()
        val name = rule.onNodeWithText("Messages", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val chip = rule.onNodeWithTag("row-badge", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("chip ${chip.left} after name ${name.right}", chip.left >= name.right)
    }

    @Test fun growsAtOneShowsADot() {
        show(1)
        rule.onNodeWithTag("row-badge", useUnmergedTree = true).assertExists()
        rule.onAllNodesWithText("1", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun dotContentAlwaysShowsADot() {
        show(7, BadgeSettings(content = BadgeContent.DOT))
        rule.onNodeWithTag("row-badge", useUnmergedTree = true).assertExists()
        rule.onAllNodesWithText("7", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun noChipWithoutACount() {
        show(0)
        rule.onAllNodesWithTag("row-badge", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun noChipWhenBadgesAreOff() {
        show(7, BadgeSettings(enabled = false))
        rule.onAllNodesWithTag("row-badge", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun theRowAnnouncesTheCount() {
        show(7)
        rule.onNodeWithTag("row-com.messages/com.messages.Main/0").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "7 notifications"),
        )
    }

    @Test fun badgeSitsOnTheIconWhenIconsAreOn() {
        show(7, showIcons = true)
        val icon = rule.onNodeWithTag("row-icon", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val chip = rule.onNodeWithTag("row-badge", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val name = rule.onNodeWithText("Messages", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("chip ${chip.left}..${chip.right} on icon ${icon.left}..${icon.right}", chip.left < icon.right && chip.right > icon.left)
        assertTrue("chip top ${chip.top} at the icon's top ${icon.top}..${icon.bottom}", chip.top < icon.bottom)
        assertTrue("chip before the name", chip.left < name.left)
    }
}
