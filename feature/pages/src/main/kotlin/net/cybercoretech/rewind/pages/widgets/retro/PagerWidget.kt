package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** The Pager's entries: the in-memory previews, followed only while [active] (a preview reads them once). */
@Composable
internal fun rememberPagerEntries(active: Boolean, host: RetroHost): List<PagerEntry> {
    // Read the flow inside the producer, not during composition (Compose lint); one empty frame at most.
    val previews by produceState(emptyMap(), active) {
        value = NotificationPreviews.previews.value
        if (active) NotificationPreviews.previews.collect { value = it }
    }
    return pagerEntries(previews, host)
}

/**
 * A beeper: a screen in the theme's background and text colours with the app and "1/3" over the sender and the
 * start of the message (one line in a short tile, up to three when taller), and Newer and Older beside it. A tap on
 * the screen opens that notification; a new newest message brings the screen back to it.
 */
@Composable
internal fun PagerWidget(entries: List<PagerEntry>, host: RetroHost, interactive: Boolean) {
    val theme = RewindTheme.current
    val t = theme.tokens
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(entries.firstOrNull()?.sbnKey) { index = 0 }
    val i = index.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val e = entries.getOrNull(i)
    val shape = RoundedCornerShape(6.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Arrows up to 48 dp, but never more than a fifth of the width each: the message needs the room.
        val button = minOf(48.dp, maxHeight, maxWidth / 5)
        val tall = maxHeight >= 90.dp
        val headSize = with(LocalDensity.current) { minOf(maxHeight * 0.2f, 14.dp).toSp() }
        val bodySize = with(LocalDensity.current) { minOf(maxHeight * (if (tall) 0.15f else 0.22f), 16.dp).toSp() }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val spoken = e?.let {
                if (it.sender.isEmpty()) stringResource(R.string.pager_cd_no_sender, it.app, it.text, i + 1, entries.size)
                else stringResource(R.string.pager_cd, it.app, it.sender, it.text, i + 1, entries.size)
            }
            Box(
                Modifier.weight(1f).fillMaxHeight().background(t.background, shape).border(1.dp, t.widgetInk(t.accent), shape)
                    .then(
                        if (e != null) Modifier.clickable(enabled = interactive, role = Role.Button) { host.openNotification(e.sbnKey) }
                            .semantics { contentDescription = spoken.orEmpty() }
                        else Modifier,
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = if (e == null) Alignment.Center else Alignment.CenterStart,
            ) {
                if (e == null) {
                    Text(stringResource(R.string.pager_none), color = t.text, fontFamily = theme.display, fontSize = bodySize)
                } else {
                    Column(Modifier.clearAndSetSemantics { }) {
                        Text("${e.app.uppercase()}  ${i + 1}/${entries.size}", color = t.text, fontFamily = theme.display, fontSize = headSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (e.sender.isEmpty()) e.text else "${e.sender}: ${e.text}",
                            color = t.text, fontFamily = theme.body, fontSize = bodySize,
                            maxLines = if (tall) 3 else 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            RetroButton(ControlGlyph.UP, stringResource(R.string.pager_newer), interactive && i > 0, button) { index = i - 1 }
            RetroButton(ControlGlyph.DOWN, stringResource(R.string.pager_older), interactive && i < entries.size - 1, button) { index = i + 1 }
        }
    }
}
