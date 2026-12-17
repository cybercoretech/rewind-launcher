package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.FOLDER_PALETTE
import net.cybercoretech.rewind.model.Hsv
import net.cybercoretech.rewind.model.hexToHsv
import net.cybercoretech.rewind.model.hsvToHex
import net.cybercoretech.rewind.model.isHexColor
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** Palette cells per row. */
private const val PALETTE_COLUMNS = 6

/**
 * Picks any colour: a Palette tab (taps only, opens first) and a Square tab (saturation × brightness square and a hue
 * bar), both writing one `#rrggbb` shown in an editable hex field. [preview] draws a folder in the colour being picked;
 * Use hands the colour to [onUse] (only while the hex is valid); Cancel or Back calls [onClose].
 */
@Composable
fun ColourChooserSheet(initial: String, preview: @Composable (String) -> Unit, onUse: (String) -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val tokens = RewindTheme.current.tokens
    val text = tokens.surfaceText
    var hex by rememberSaveable { mutableStateOf(initial.lowercase()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Kept apart from the hex so greys (no hue) don't reset the hue bar.
    var hue by rememberSaveable { mutableFloatStateOf(hexToHsv(initial)?.h ?: 0f) }
    val valid = isHexColor(hex)
    val hsv = hexToHsv(hex) ?: Hsv(hue, 1f, 1f)
    fun pick(newHex: String) {
        hex = newHex
        hexToHsv(newHex)?.takeIf { it.s > 0f }?.let { hue = it.h }
    }
    Column(
        Modifier.fillMaxSize().testTag("colour-chooser").background(tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.colour_chooser_title), Modifier.semantics { heading() },
            color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { preview(if (valid) hex else initial) }
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            listOf(R.string.colour_chooser_palette to "cc-tab-palette", R.string.colour_chooser_square to "cc-tab-square").forEachIndexed { i, (label, tag) ->
                Box(
                    Modifier.weight(1f).heightIn(min = comfortTarget).testTag(tag)
                        .selectable(selected = tab == i, role = Role.Tab) { tab = i }
                        .drawBehind { if (tab == i) drawLine(tokens.accent, Offset(0f, size.height - 2f), Offset(size.width, size.height - 2f), 4f) },
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(label), color = text, fontSize = 16.sp) }
            }
        }
        if (tab == 0) {
            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FOLDER_PALETTE.chunked(PALETTE_COLUMNS).forEachIndexed { row, colours ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colours.forEachIndexed { col, c ->
                            val i = row * PALETTE_COLUMNS + col
                            val selected = hex.equals(c, ignoreCase = true)
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).heightIn(min = comfortTarget).testTag("cc-cell-$i")
                                    .background(colourOf(c), RoundedCornerShape(8.dp))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) tokens.accent else text.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .selectable(selected = selected, role = Role.RadioButton) { pick(c) }
                                    .semantics { contentDescription = c },
                            )
                        }
                        repeat(PALETTE_COLUMNS - colours.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // The square takes the width left beside the 48 dp hue bar; the bar is as tall as the square.
                val side = maxWidth - 48.dp - 12.dp
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColourSquare(hue, hsv.s, hsv.v, Modifier.size(side)) { s, v -> hex = hsvToHex(Hsv(hue, s, v)) }
                    HueBar(hue, Modifier.width(48.dp).height(side)) { h -> hue = h; hex = hsvToHex(Hsv(h, hsv.s, hsv.v)) }
                }
            }
        }
        val hexLabel = stringResource(R.string.colour_chooser_hex)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(32.dp).background(if (valid) colourOf(hex) else Color.Transparent, CircleShape).border(1.dp, text.copy(alpha = 0.4f), CircleShape))
            BasicTextField(
                value = hex,
                onValueChange = { pick(it.trim()) },
                singleLine = true,
                textStyle = TextStyle(color = text, fontSize = 18.sp),
                cursorBrush = SolidColor(text),
                modifier = Modifier.weight(1f).heightIn(min = comfortTarget)
                    .border(1.dp, if (valid) text.copy(alpha = 0.4f) else tokens.accent, RoundedCornerShape(6.dp))
                    .padding(12.dp).testTag("cc-hex").semantics { contentDescription = hexLabel },
            )
        }
        if (!valid) Text(stringResource(R.string.colour_chooser_invalid), color = tokens.accent, fontSize = 14.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            Text(
                stringResource(R.string.colour_chooser_cancel),
                Modifier.testTag("cc-cancel").heightIn(min = comfortTarget).clickable(role = Role.Button, onClick = onClose).padding(12.dp),
                color = text, fontSize = 16.sp,
            )
            Text(
                stringResource(R.string.colour_chooser_use),
                Modifier.testTag("cc-use").heightIn(min = comfortTarget)
                    .clickable(enabled = valid, role = Role.Button) { onUse(hex.lowercase()) }.padding(12.dp),
                color = if (valid) tokens.accent else text.copy(alpha = 0.4f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * The "More colours" row after the swatches: selected (showing [current]) when the colour isn't a swatch; a tap opens
 * [ColourChooserSheet].
 */
@Composable
internal fun MoreSwatch(current: String?, selected: Boolean, tag: String, onOpen: () -> Unit) {
    val text = RewindTheme.current.tokens.surfaceText
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(tag)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onOpen)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Box(
            Modifier.size(20.dp).background(current?.takeIf(::isHexColor)?.let(::colourOf) ?: Color.Transparent, CircleShape)
                .border(1.dp, text.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (current == null) Text("+", color = text, fontSize = 14.sp) }
        Text(stringResource(R.string.colour_more), color = text, fontSize = 16.sp)
    }
}

/** Saturation left to right, brightness top to bottom, for [hue]; a tap or drag sets both. */
@Composable
private fun ColourSquare(hue: Float, s: Float, v: Float, modifier: Modifier, onPick: (Float, Float) -> Unit) {
    val pure = colourOf(hsvToHex(Hsv(hue, 1f, 1f)))
    val desc = stringResource(R.string.colour_chooser_square)
    fun at(x: Float, y: Float, w: Int, h: Int) = onPick((x / w).coerceIn(0f, 1f), (1f - y / h).coerceIn(0f, 1f))
    Box(
        modifier.testTag("cc-square")
            .semantics { contentDescription = desc; stateDescription = hsvToHex(Hsv(hue, s, v)) }
            .pointerInput(hue) { detectTapGestures { at(it.x, it.y, size.width, size.height) } }
            .pointerInput(hue) { detectDragGestures { change, _ -> at(change.position.x, change.position.y, size.width, size.height) } }
            .drawBehind {
                drawRect(Brush.horizontalGradient(listOf(Color.White, pure)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val dot = Offset(s * size.width, (1 - v) * size.height)
                drawCircle(Color.White, 10.dp.toPx(), dot, style = Stroke(3.dp.toPx()))
                drawCircle(Color.Black, 12.dp.toPx(), dot, style = Stroke(1.dp.toPx()))
            },
    )
}

/** Hue from top (0°) to bottom (360°); adjustable by TalkBack swipes as well as touch. */
@Composable
private fun HueBar(hue: Float, modifier: Modifier, onHue: (Float) -> Unit) {
    val desc = stringResource(R.string.colour_chooser_hue)
    fun at(y: Float, h: Int) = onHue((y / h * 360f).coerceIn(0f, 360f))
    Box(
        modifier.testTag("cc-hue")
            .semantics {
                contentDescription = desc
                progressBarRangeInfo = ProgressBarRangeInfo(hue, 0f..360f, steps = 35)
                setProgress { onHue(it.coerceIn(0f, 360f)); true }
            }
            .pointerInput(Unit) { detectTapGestures { at(it.y, size.height) } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> at(change.position.y, size.height) } }
            .drawBehind {
                drawRect(Brush.verticalGradient((0..6).map { colourOf(hsvToHex(Hsv(it * 60f, 1f, 1f))) }))
                val y = hue / 360f * size.height
                drawLine(Color.White, Offset(0f, y), Offset(size.width, y), 4.dp.toPx())
                drawLine(Color.Black, Offset(0f, y - 3.dp.toPx()), Offset(size.width, y - 3.dp.toPx()), 1.dp.toPx())
            },
    )
}

private fun colourOf(hex: String) = Color(0xFF000000L or hex.substring(1).toLong(16))
