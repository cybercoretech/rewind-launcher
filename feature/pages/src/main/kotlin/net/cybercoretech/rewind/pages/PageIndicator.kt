package net.cybercoretech.rewind.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val DOT = 6.dp

/** One dot per page, the current one highlighted. Plain styling; themes come later. */
@Composable
fun PageIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier.testTag("page-indicator").padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val isCurrent = i == current
            Row(
                Modifier
                    .testTag("page-dot-$i")
                    .semantics { selected = isCurrent }
                    .size(DOT)
                    .background(Color.White.copy(alpha = if (isCurrent) 0.95f else 0.35f), CircleShape),
            ) {}
        }
    }
}
