package net.cybercoretech.rewind.pages

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.theme.PanelStyle
import net.cybercoretech.rewind.theme.ui.RewindTheme

/**
 * The title of a sheet or menu in the pack's display font. Beveled panels draw their own title bar (pass the title
 * to `PackPanel` as well), so this draws nothing there.
 */
@Composable
fun PanelTitle(title: String, modifier: Modifier = Modifier, size: TextUnit = 18.sp) {
    val theme = RewindTheme.current
    if (theme.pack.surface.panel == PanelStyle.BEVEL) return
    Text(
        title,
        modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
        color = theme.tokens.surfaceText, fontFamily = theme.display, fontWeight = FontWeight.SemiBold, fontSize = size,
    )
}
