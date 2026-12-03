package net.cybercoretech.rewind.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.theme.IndicatorStyle
import net.cybercoretech.rewind.theme.ui.RewindTheme

private val DOT = 6.dp
private val LED_WIDTH = 10.dp
private val LED_HEIGHT = 4.dp

/** The page position in the pack's [style]: dots, LED bars or a `002/003` counter. */
@Composable
fun PageIndicator(count: Int, current: Int, style: IndicatorStyle = IndicatorStyle.DOTS, modifier: Modifier = Modifier) {
    val theme = RewindTheme.current
    val t = theme.tokens
    if (style == IndicatorStyle.COUNTER) {
        Text(
            "%03d/%03d".format(current + 1, count),
            modifier.testTag("page-indicator").padding(vertical = 6.dp),
            color = t.text, fontFamily = theme.display, style = homeShadow(),
        )
        return
    }
    Row(modifier.testTag("page-indicator").padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val isCurrent = i == current
            val look = if (style == IndicatorStyle.LED) {
                Modifier.size(LED_WIDTH, LED_HEIGHT)
                    .then(if (isCurrent) Modifier.shadow(6.dp, ambientColor = t.glow, spotColor = t.glow) else Modifier)
                    .background(if (isCurrent) t.accent else t.textMuted.copy(alpha = 0.4f))
            } else {
                Modifier.size(DOT).background(t.text.copy(alpha = if (isCurrent) 0.95f else 0.35f), CircleShape)
            }
            Row(Modifier.testTag("page-dot-$i").semantics { selected = isCurrent }.then(look)) {}
        }
    }
}
