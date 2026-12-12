// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/edit/EditOverlay.kt
// Adapted: EditBar (Remove/Uninstall targets, Settings, Done), EditSession and the glass/tokens styling removed.
// Kept: the drag layer, a ghost under the finger plus an outline where the drop would land.
package net.cybercoretech.rewind.pages.grid.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.pages.grid.rect
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** Semantic error colour: a refused drop is red under every pack. */
private val Refused = Color(0xFFFF6B6B)
private val GHOST_SIZE = 56.dp

/**
 * The drag layer: the dragged item's [ghost] centred on [pointer] and an outline for what a drop would do. A
 * [DropResult.Move] outlines its cell, [DropResult.MakeFolder] outlines the [targetRect], and a snap back to a
 * different cell outlines it in red; no outline when the item would simply stay where it is.
 */
@Composable
internal fun DragLayer(
    pointer: Offset,
    result: DropResult?,
    subW: Float,
    subH: Float,
    targetRect: (String) -> Rect?,
    ghost: @Composable (Dp) -> Unit,
    ownCell: Cell,
    /** False inside the home screen's drag, where PageHost draws the ghost above every page. */
    showGhost: Boolean = true,
) {
    val density = LocalDensity.current
    val accent = RewindTheme.current.tokens.accent
    val outline: Triple<Rect, Color, String>? = when (result) {
        is DropResult.Move -> Triple(result.cell.rect(subW, subH), accent, "drop-preview")
        is DropResult.MakeFolder -> targetRect(result.targetId)?.let { Triple(it, accent, "drop-folder-target") }
        is DropResult.SnapBack -> if (result.cell == ownCell) null else Triple(result.cell.rect(subW, subH), Refused, "drop-refused")
        null -> null
    }
    outline?.let { (r, color, tag) ->
        Box(
            Modifier.offset { IntOffset(r.left.toInt(), r.top.toInt()) }
                .size(with(density) { r.width.toDp() }, with(density) { r.height.toDp() })
                .background(color.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                .border(1.dp, color, RoundedCornerShape(16.dp))
                .clearAndSetSemantics { testTag = tag },
        )
    }
    if (!showGhost) return
    val ghostPx = with(density) { GHOST_SIZE.toPx() }
    Box(
        Modifier.offset { IntOffset((pointer.x - ghostPx / 2).toInt(), (pointer.y - ghostPx / 2).toInt()) }
            .size(GHOST_SIZE).alpha(0.9f).clearAndSetSemantics { testTag = "drag-ghost" },
    ) { ghost(GHOST_SIZE) }
}
