package net.cybercoretech.rewind.settings

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.icons.drawGlyph
import net.cybercoretech.rewind.theme.ui.icons.renderFramed
import net.cybercoretech.rewind.theme.ui.R as ThemeR

private val GLYPH_SIZE = 48.dp

/**
 * The theme picker: one card per pack, each drawn in that pack (its name in its display font, five colour swatches and
 * a framed phone glyph). Stateless: [onPick] reports the pack id, [onClose] (or Back) leaves.
 */
@Composable
fun ThemePicker(
    packs: List<ThemePack>,
    selectedId: String,
    onPick: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val text = RewindTheme.current.tokens.surfaceText
    Column(
        modifier.fillMaxSize().testTag("theme-picker").background(RewindTheme.current.tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_theme),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("theme-close").heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        for (pack in packs) PackCard(pack, pack.id == selectedId) { onPick(pack.id) }
    }
}

/** One card, inside its own theme so the colours, fonts and frame are the pack's own. */
@Composable
private fun PackCard(pack: ThemePack, selected: Boolean, onClick: () -> Unit) {
    RewindTheme(pack, plainFont = false, reducedMotion = true) {
        val t = RewindTheme.current.tokens
        val selectedText = stringResource(R.string.pack_selected)
        val shape = RoundedCornerShape(12.dp)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("pack-${pack.id}")
                .background(t.surface, shape)
                .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) t.accent else t.surfaceText.copy(alpha = 0.4f)), shape)
                .semantics { if (selected) stateDescription = selectedText }
                .clickable(role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 72.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PhoneGlyph(pack)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pack.name, color = t.surfaceText, fontFamily = RewindTheme.current.display, fontSize = 18.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (swatch in listOf(t.background, t.surface, t.text, t.accent, t.accentAlt)) Swatch(swatch, t.surfaceText)
                }
                if (selected) Text(selectedText, color = t.surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun Swatch(color: Color, outline: Color) {
    Box(Modifier.size(22.dp).background(color, RoundedCornerShape(4.dp)).border(1.dp, outline.copy(alpha = 0.5f), RoundedCornerShape(4.dp)))
}

/** The phone glyph in the pack's frame, drawn the way the launcher draws a glyph icon (not through ThemedIcons). */
@Composable
private fun PhoneGlyph(pack: ThemePack) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { GLYPH_SIZE.roundToPx() }
    val bitmap = remember(pack, px) {
        val glyph = context.getDrawable(ThemeR.drawable.rw_glyph_phone) ?: return@remember null
        val stops = pack.icons.glyph.map(AndroidColor::parseColor)
        renderFramed(pack.icons, px) { canvas, rect -> drawGlyph(canvas, rect, glyph, stops, pack.icons.scanlines) }.asImageBitmap()
    }
    // Decorative: the card's text already names the pack.
    if (bitmap != null) Image(bitmap, contentDescription = null, modifier = Modifier.size(GLYPH_SIZE))
    else Box(Modifier.size(GLYPH_SIZE))
}
