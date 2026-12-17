// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/edit/ItemMenu.kt
// Adapted: shortcut rows and drag, Hide, swipe-up action picker, glass surface and theme tokens removed. The menu
// is now a plain list of [MenuAction] rows over a scrim, so the page and the folder sheet share it.
package net.cybercoretech.rewind.pages.grid.edit

import net.cybercoretech.rewind.theme.ui.comfortTarget
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers

/** One row of the menu. [hint] is a second line that also becomes part of the row's accessibility description. */
class MenuAction(val label: String, val tag: String, val hint: String? = null, val onClick: () -> Unit)

/** The long-press menu of a grid item: its [title] and one row per action, over a scrim. Back or the scrim close it. */
@Composable
fun ItemMenu(
    title: String,
    actions: List<MenuAction>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)
    val closeLabel = stringResource(R.string.grid_menu_close)
    val tokens = RewindTheme.current.tokens
    Box(modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().testTag("item-menu-scrim").background(tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        PackPanel(Modifier.testTag("item-menu").padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(vertical = 12.dp)) {
                PanelTitle(title)
                actions.forEach { action ->
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(action.tag)
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = listOfNotNull(action.label, action.hint).joinToString(". ")
                            }
                            .clickable(onClick = action.onClick)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(action.label, color = tokens.surfaceText, fontSize = 16.sp)
                        action.hint?.let { Text(it, color = tokens.surfaceText.copy(alpha = 0.75f), fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}
