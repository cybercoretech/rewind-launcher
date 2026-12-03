// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/edit/ItemMenu.kt
// Adapted: shortcut rows and drag, Hide, swipe-up action picker, glass surface and theme tokens removed. The menu
// is now a plain list of [MenuAction] rows over a scrim, so the page and the folder sheet share it.
package net.cybercoretech.rewind.pages.grid.edit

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
    Box(modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().testTag("item-menu-scrim").background(Color.Black.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        Column(
            Modifier.testTag("item-menu").padding(24.dp).fillMaxWidth()
                .background(Color(0xFF1B1B20), RoundedCornerShape(24.dp)).padding(vertical = 12.dp),
        ) {
            Text(
                title,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
            )
            actions.forEach { action ->
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(action.tag)
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = listOfNotNull(action.label, action.hint).joinToString(". ")
                        }
                        .clickable(onClick = action.onClick)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(action.label, color = Color.White, fontSize = 16.sp)
                    action.hint?.let { Text(it, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp) }
                }
            }
        }
    }
}
