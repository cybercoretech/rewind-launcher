package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.theme.ui.RewindTheme

/**
 * The Cassette reading, kept current only while [watch] (the widget is in sight, Rewind is started, access is on and
 * it is not a picker preview). Nothing is asked of the phone otherwise.
 */
@Composable
internal fun rememberCassette(media: MediaAccess, watch: Boolean): CassetteReading {
    val state = remember(media) { mutableStateOf<CassetteReading>(CassetteReading.NoTape) }
    DisposableEffect(media, watch) {
        if (!watch) return@DisposableEffect onDispose { }
        val stop = media.watch { state.value = it }
        onDispose { stop() }
    }
    return state.value
}

/**
 * A tape in the theme: shell in the accent, reels in the second accent (turning while playing, unless reduced motion
 * or out of sight), the title and artist on its label, and previous, play/pause and next under it (beside it in a
 * short tile). A tap on the tape opens the playing app. [preview]: a still sample tape for the picker.
 */
@Composable
internal fun CassetteWidget(reading: CassetteReading, media: MediaAccess, active: Boolean, interactive: Boolean, preview: Boolean) {
    val theme = RewindTheme.current
    val t = theme.tokens
    val shell = t.widgetInk(t.accent)
    val reelInk = t.widgetInk(t.accentAlt)
    val tape = if (preview) CassetteReading.Tape(stringResource(R.string.cassette_sample), "", playing = false) else reading as? CassetteReading.Tape
    val playing = tape?.playing == true
    val angle = if (reelsTurn(playing, active, theme.reducedMotion, preview)) {
        val turn = rememberInfiniteTransition(label = "reels")
        turn.animateFloat(0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "reel").value
    } else 0f
    val untitled = stringResource(R.string.cassette_untitled)
    val nowPlaying = tape?.let {
        val what = if (it.artist.isEmpty()) it.title.ifEmpty { untitled } else "${it.title.ifEmpty { untitled }}, ${it.artist}"
        stringResource(if (it.playing) R.string.cassette_cd else R.string.cassette_cd_paused, what)
    }
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .drawBehind {
                val s = 2.dp.toPx()
                drawRoundRect(shell, Offset(s / 2, s / 2), Size(size.width - s, size.height - s), CornerRadius(10.dp.toPx()), style = Stroke(s))
            }
            .then(
                if (tape != null) Modifier.clickable(enabled = interactive && !preview, role = Role.Button) { media.openPlayer() }
                    .semantics { contentDescription = nowPlaying.orEmpty() }
                else Modifier,
            )
            .padding(6.dp),
    ) {
        val compact = maxHeight < 100.dp
        val button = minOf(48.dp, if (compact) maxHeight else maxHeight / 3, maxWidth / 5)
        // A short, narrow tile keeps the label and buttons and leaves the reels out.
        val showReels = !compact || maxWidth >= 300.dp
        val labelSize = with(LocalDensity.current) { (if (compact) maxHeight * 0.22f else maxHeight * 0.12f).coerceAtMost(18.dp).toSp() }
        val label: @Composable (Modifier) -> Unit = { m ->
            Column(m.then(if (tape != null) Modifier.clearAndSetSemantics { } else Modifier)) {
                Text(
                    tape?.title?.ifEmpty { "—" } ?: stringResource(R.string.cassette_no_tape),
                    color = t.surfaceText, fontFamily = theme.display, fontSize = labelSize, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (!tape?.artist.isNullOrEmpty()) Text(tape!!.artist, color = t.surfaceText, fontSize = labelSize * 0.8f, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val reels: @Composable (Modifier) -> Unit = { m -> Canvas(m) { drawReels(angle, reelInk, shell, t.surfaceText) } }
        val controls: @Composable () -> Unit = {
            val enabled = interactive && !preview && tape != null
            RetroButton(ControlGlyph.PREVIOUS, stringResource(R.string.cassette_previous), enabled, button) { media.previous() }
            if (playing) RetroButton(ControlGlyph.PAUSE, stringResource(R.string.cassette_pause), enabled, button) { media.pause() }
            else RetroButton(ControlGlyph.PLAY, stringResource(R.string.cassette_play), enabled, button) { media.play() }
            RetroButton(ControlGlyph.NEXT, stringResource(R.string.cassette_next), enabled, button) { media.next() }
        }
        if (compact) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showReels) reels(Modifier.fillMaxHeight().aspectRatio(1.6f))
                label(Modifier.weight(1f))
                controls()
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                label(Modifier.fillMaxWidth().padding(horizontal = 6.dp))
                reels(Modifier.fillMaxWidth().weight(1f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { controls() }
            }
        }
    }
}

/** Whether the reels turn: only while playing, in sight, without reduced motion, and never in a preview. */
internal fun reelsTurn(playing: Boolean, active: Boolean, reducedMotion: Boolean, preview: Boolean): Boolean =
    playing && active && !reducedMotion && !preview

/** The tape window: two reels with three spokes each, turned by [angle], and the tape running between them. */
private fun DrawScope.drawReels(angle: Float, reel: Color, frame: Color, tape: Color) {
    val r = min(size.height * 0.42f, size.width * 0.18f)
    val cy = size.height / 2
    val lx = size.width / 2 - r * 1.6f
    val rx = size.width / 2 + r * 1.6f
    val s = (r * 0.14f).coerceAtLeast(2f)
    drawRoundRect(frame, Offset(lx - r * 1.3f, cy - r * 1.25f), Size(rx - lx + r * 2.6f, r * 2.5f), CornerRadius(r * 0.5f), style = Stroke(s * 0.7f))
    drawLine(tape, Offset(lx, cy + r), Offset(rx, cy + r), strokeWidth = s * 0.8f)
    for (cx in listOf(lx, rx)) {
        drawCircle(reel, r, Offset(cx, cy), style = Stroke(s))
        drawCircle(reel, r * 0.28f, Offset(cx, cy))
        for (k in 0 until 3) {
            val a = (angle + k * 120f) * PI / 180
            drawLine(reel, Offset(cx, cy), Offset(cx + (cos(a) * r * 0.85f).toFloat(), cy + (sin(a) * r * 0.85f).toFloat()), strokeWidth = s)
        }
    }
}
