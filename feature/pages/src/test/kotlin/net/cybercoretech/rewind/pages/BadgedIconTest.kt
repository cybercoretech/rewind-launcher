package net.cybercoretech.rewind.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.BadgeSize
import net.cybercoretech.rewind.model.BadgeType
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.Corner
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.pages.grid.FolderTile
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.badges.BadgeEnv
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BadgedIconTest {
    @get:Rule val rule = createComposeRule()

    private val messages = AppKey("com.messages", "com.messages.Main", 0)
    private val workMessages = AppKey("com.messages", "com.messages.Main", 10)
    private val camera = AppKey("com.camera", "com.camera.Main", 0)
    private val size: Dp = 56.dp

    private fun counts(vararg pairs: Pair<AppKey, Int>): (AppKey) -> Int = pairs.toMap().let { m -> { m[it] ?: 0 } }

    private fun show(settings: BadgeSettings = BadgeSettings(), countOf: (AppKey) -> Int, content: @Composable () -> Unit) =
        rule.setContent {
            RewindTheme(BuiltInPacks.PLAIN, plainFont = false, reducedMotion = false) {
                CompositionLocalProvider(LocalBadges provides BadgeEnv(settings, countOf)) {
                    Box(Modifier.padding(40.dp)) { content() }
                }
            }
        }

    @Composable
    private fun Tile(key: AppKey, label: String = "Messages", showLabel: Boolean = false) =
        AppIcon(key, label, size, showLabel, available = true, icons = IconLoader.None, onTap = {})

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot().let {
        Rect(it.left.value, it.top.value, it.right.value, it.bottom.value)
    }

    @Test fun aDockIconShowsItsCount() {
        show(countOf = counts(messages to 7)) { Tile(messages) }
        rule.onNodeWithText("7", useUnmergedTree = true).assertExists()
        val tile = bounds("badge-host")
        val badge = bounds("badge")
        val overhang = 0.32f * size.value * 0.3f + 1f
        assertTrue("$badge in $tile", badge.right <= tile.right + overhang && badge.top >= tile.top - overhang)
    }

    @Test fun noBadgeWhenTheAppHasNoCount() {
        show(countOf = counts()) { Tile(messages) }
        rule.onAllNodesWithTag("badge", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun noBadgeWhenBadgesAreOff() {
        show(BadgeSettings(enabled = false), counts(messages to 7)) { Tile(messages) }
        rule.onAllNodesWithTag("badge", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun aWorkTwinDoesNotShowThePersonalCount() {
        show(countOf = counts(messages to 7)) {
            Row { Box(Modifier.width(100.dp)) { Tile(messages) }; Tile(workMessages) }
        }
        rule.onAllNodesWithTag("badge", useUnmergedTree = true).assertCountEquals(1)
        assertTrue(bounds("badge").left < 100f + 40f)
    }

    /** Shows the Messages tile with 7 waiting under settings read from [settings] on every recomposition. */
    private fun showLive(settings: () -> BadgeSettings) = show(countOf = counts(messages to 7)) {
        CompositionLocalProvider(LocalBadges provides BadgeEnv(settings(), counts(messages to 7))) { Tile(messages) }
    }

    @Test fun theCornerMovesTheBadge() {
        var current by mutableStateOf(Corner.TOP_LEFT)
        showLive { BadgeSettings(corner = current) }
        for (corner in Corner.entries) {
            current = corner
            rule.waitForIdle()
            val tile = bounds("badge-host")
            val c = bounds("badge").center
            val left = corner == Corner.TOP_LEFT || corner == Corner.BOTTOM_LEFT
            val top = corner == Corner.TOP_LEFT || corner == Corner.TOP_RIGHT
            assertEquals("$corner x", left, c.x < tile.center.x)
            assertEquals("$corner y", top, c.y < tile.center.y)
        }
    }

    @Test fun aBottomCornerBadgeStaysOnTheTile() {
        show(BadgeSettings(size = BadgeSize.LARGE, corner = Corner.BOTTOM_LEFT), counts(messages to 7)) { Tile(messages, showLabel = true) }
        val badge = bounds("badge")
        val label = rule.onNodeWithText("Messages", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("badge bottom ${badge.bottom} vs label top ${label.top.value}", badge.bottom <= label.top.value + 0.5f)
    }

    private fun assertCornerIgnored(type: BadgeType) {
        var corner by mutableStateOf(Corner.TOP_LEFT)
        showLive { BadgeSettings(type = type, corner = corner) }
        val first = bounds("badge")
        corner = Corner.BOTTOM_RIGHT
        rule.waitForIdle()
        assertEquals(first, bounds("badge"))
    }

    @Test fun theRingIgnoresTheCorner() = assertCornerIgnored(BadgeType.RING)

    @Test fun theUnderBarIgnoresTheCorner() = assertCornerIgnored(BadgeType.UNDERBAR)

    @Test fun theRibbonFollowsTheCorner() {
        var corner by mutableStateOf(Corner.TOP_LEFT)
        showLive { BadgeSettings(type = BadgeType.RIBBON, corner = corner) }
        val tile = bounds("badge-host")
        assertTrue(bounds("badge").center.x < tile.center.x)
        corner = Corner.BOTTOM_RIGHT
        rule.waitForIdle()
        assertTrue(bounds("badge").center.x > tile.center.x)
    }

    @Test fun aFolderShowsItsAppsTotal() {
        val apps = listOf(AppEntry(messages, "Messages", ProfileKind.PERSONAL), AppEntry(camera, "Camera", ProfileKind.PERSONAL))
        val folder = FolderItem("f", Cell(0, 0), "Social", listOf(messages, camera))
        show(countOf = counts(messages to 3, camera to 4)) {
            FolderTile(folder = folder, visible = apps, iconSize = size, showLabel = true, icons = IconLoader.None, onTap = {})
        }
        rule.onNodeWithText("7", useUnmergedTree = true).assertExists()
    }

    @Test fun screenReadersHearTheCount() {
        show(countOf = counts(messages to 7)) { Tile(messages) }
        rule.onNodeWithTag(messages.tileTag()).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Messages, 7 notifications")),
        )
    }

    @Test fun aDotIsAnnouncedAsNew() {
        show(countOf = counts(messages to 1)) { Tile(messages) }
        rule.onNodeWithTag(messages.tileTag()).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Messages, new notifications")),
        )
    }

    @Test fun aLabelledTileAnnouncesTheCountAsItsState() {
        show(countOf = counts(messages to 7)) { Tile(messages, showLabel = true) }
        rule.onNodeWithTag(messages.tileTag()).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "7 notifications"),
        )
    }
}
