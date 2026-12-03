package net.cybercoretech.rewind.pages.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.search.Section
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** The most apps one popup lists; a section longer than this shows a "+n more" line that cannot be lifted on. */
internal const val POPUP_MAX_APPS = 8

internal fun AppKey.popupTag(): String = "popup-$packageName/$className/$userSerial"

/**
 * The apps of one section, shown beside the thumb while the finger is down. It is not interactive itself: the
 * scroller owns the gesture, and on lift looks up which row (by window bounds, reported through [onRowBounds]
 * and [onRowGone]) the finger is on.
 */
@Composable
fun LetterPopup(
    section: Section,
    onRowBounds: (AppKey, android.graphics.Rect) -> Unit,
    onRowGone: (AppKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = section.apps.take(POPUP_MAX_APPS)
    val theme = RewindTheme.current
    val textColor = theme.tokens.surfaceText
    PackPanel(modifier.testTag("letter-popup")) {
        Column(Modifier.padding(vertical = 8.dp)) {
            for (app in shown) {
                DisposableEffect(app.key) { onDispose { onRowGone(app.key) } }
                Row(
                    Modifier.testTag(app.key.popupTag())
                        .widthIn(min = 160.dp)
                        .onGloballyPositioned {
                            val b = it.boundsInWindow()
                            onRowBounds(app.key, android.graphics.Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt()))
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(app.label, color = textColor, fontFamily = theme.display, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (section.apps.size > shown.size) {
                Text(
                    "+${section.apps.size - shown.size} more",
                    color = textColor.copy(alpha = 0.75f), fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        }
    }
}

internal fun AppKey.fullTag(): String = "full-$packageName/$className/$userSerial"

/**
 * The whole section as a tappable, vertically scrollable list: what a big section turns into when the finger
 * lifts off the scrubbing popup. A tap on an app reports it with its window bounds.
 */
@Composable
fun SectionList(section: Section, onLaunch: (AppKey, android.graphics.Rect?) -> Unit, modifier: Modifier = Modifier) {
    val textColor = RewindTheme.current.tokens.surfaceText
    PackPanel(modifier) {
        LazyColumn(Modifier.testTag("full-list").padding(vertical = 8.dp)) {
            items(section.apps, key = { it.key.fullTag() }) { app ->
                val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
                Text(
                    app.label, color = textColor, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().testTag(app.key.fullTag())
                        .onGloballyPositioned { coords[0] = it }
                        .clickable(role = Role.Button) {
                            val b = coords[0]?.takeIf { it.isAttached }?.boundsInWindow()
                            onLaunch(app.key, b?.let { android.graphics.Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) })
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
    }
}
