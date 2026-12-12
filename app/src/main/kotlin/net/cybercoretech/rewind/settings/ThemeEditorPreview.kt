package net.cybercoretech.rewind.settings

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.theme.IndicatorStyle
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.icons.drawGlyph
import net.cybercoretech.rewind.theme.ui.icons.renderFramed
import net.cybercoretech.rewind.theme.ui.packBackdrop
import net.cybercoretech.rewind.theme.ui.R as ThemeR

private val PREVIEW_GLYPHS = listOf(ThemeR.drawable.rw_glyph_phone, ThemeR.drawable.rw_glyph_browser, ThemeR.drawable.rw_glyph_books, ThemeR.drawable.rw_glyph_bank)

/**
 * A small home screen drawn in [draft], even when it fails the readability rules (the strongest scrim is used then):
 * the clock, text lines, an accent bar, icons, a panel, the page indicator and the dock. Transparent behind the scrim,
 * so the real wallpaper shows through on the phone. TalkBack announces it as "Preview of <name>".
 */
@Composable
fun ThemeEditorPreview(draft: ThemePack, plainFont: Boolean, reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.editor_preview, draft.name)
    RewindTheme(draft, plainFont = plainFont, reducedMotion = reducedMotion, allowInvalid = true) {
        val theme = RewindTheme.current
        val t = theme.tokens
        Box(modifier.fillMaxWidth().testTag("theme-preview").packBackdrop(theme).semantics { contentDescription = label }) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("12:45", color = t.text, fontFamily = theme.display, fontSize = 32.sp)
                Box(Modifier.testTag("preview-text").width(120.dp).height(8.dp).background(t.text, RoundedCornerShape(4.dp)))
                Box(Modifier.width(80.dp).height(8.dp).background(t.textMuted, RoundedCornerShape(4.dp)))
                Box(Modifier.testTag("preview-accent").width(48.dp).height(8.dp).background(t.accent, RoundedCornerShape(4.dp)))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { for (g in PREVIEW_GLYPHS) FramedGlyph(theme.pack, g, 40.dp) }
                PackPanel(Modifier.fillMaxWidth(), title = draft.name) {
                    Text("Aa Bb 123", Modifier.padding(10.dp), color = t.surfaceText, fontFamily = theme.body, fontSize = 15.sp)
                }
                Indicator(theme.pack.indicator)
                Row(
                    Modifier.fillMaxWidth().background(t.surface.copy(alpha = 0.85f), RoundedCornerShape(12.dp)).padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) { for (g in PREVIEW_GLYPHS.reversed()) FramedGlyph(theme.pack, g, 32.dp) }
            }
        }
    }
}

@Composable
private fun Indicator(style: IndicatorStyle) {
    val t = RewindTheme.current.tokens
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        when (style) {
            IndicatorStyle.COUNTER -> Text("2 / 3", color = t.text, fontFamily = RewindTheme.current.display, fontSize = 13.sp)
            else -> for (i in 0 until 3) {
                val shape = if (style == IndicatorStyle.LED) RoundedCornerShape(2.dp) else CircleShape
                Box(Modifier.padding(horizontal = 3.dp).size(if (style == IndicatorStyle.LED) 10.dp else 8.dp)
                    .background(if (i == 1) t.accent else t.textMuted.copy(alpha = 0.6f), shape))
            }
        }
    }
}

/** A glyph in the pack's frame, drawn the way the launcher draws a glyph icon. */
@Composable
private fun FramedGlyph(pack: ThemePack, glyphRes: Int, size: Dp) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bitmap = remember(pack.icons, glyphRes, px) {
        val glyph = context.getDrawable(glyphRes) ?: return@remember null
        val stops = pack.icons.glyph.map(AndroidColor::parseColor)
        renderFramed(pack.icons, px) { canvas, rect -> drawGlyph(canvas, rect, glyph, stops, pack.icons.scanlines) }.asImageBitmap()
    }
    if (bitmap != null) Image(bitmap, contentDescription = null, modifier = Modifier.size(size)) else Box(Modifier.size(size))
}
