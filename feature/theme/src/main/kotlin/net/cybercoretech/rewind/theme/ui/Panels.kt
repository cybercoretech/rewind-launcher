package net.cybercoretech.rewind.theme.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.theme.PanelStyle

private val CORNER = 16.dp
private val BEVEL = 2.dp
private val TITLE_BAR = 28.dp

private fun mix(a: Color, b: Color) = Color((a.red + b.red) / 2f, (a.green + b.green) / 2f, (a.blue + b.blue) / 2f)

/** Sheet, menu and drawer chrome in the active pack's panel style. */
@Composable
fun PackPanel(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = RewindTheme.current
    val t = theme.tokens
    when (theme.pack.surface.panel) {
        PanelStyle.FLAT -> Column(modifier.background(t.surface, RoundedCornerShape(CORNER)), content = content)
        PanelStyle.GLOW -> Column(
            modifier
                .background(t.surface, RoundedCornerShape(CORNER))
                .border(BorderStroke(1.dp, t.accent.copy(alpha = 0.6f)), RoundedCornerShape(CORNER)),
            content = content,
        )
        PanelStyle.BEVEL -> {
            val light = mix(t.surface, Color.White)
            val dark = mix(t.surface, Color.Black)
            Column(
                modifier
                    .background(t.surface)
                    .drawBehind {
                        val e = BEVEL.toPx()
                        val w = size.width
                        val h = size.height
                        // Light on the top and left edges, dark on the bottom and right edges.
                        drawLine(light, Offset(0f, e / 2), Offset(w, e / 2), strokeWidth = e)
                        drawLine(light, Offset(e / 2, 0f), Offset(e / 2, h), strokeWidth = e)
                        drawLine(dark, Offset(0f, h - e / 2), Offset(w, h - e / 2), strokeWidth = e)
                        drawLine(dark, Offset(w - e / 2, 0f), Offset(w - e / 2, h), strokeWidth = e)
                    }
                    .padding(BEVEL),
            ) {
                if (title != null) {
                    Box(
                        Modifier.fillMaxWidth().height(TITLE_BAR).background(t.accentAlt).padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(title, color = t.text, fontFamily = theme.display, modifier = Modifier.semantics { heading() })
                    }
                }
                content()
            }
        }
    }
}
