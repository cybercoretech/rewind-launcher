package net.cybercoretech.rewind.pages.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.search.Section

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
    Column(
        modifier.testTag("letter-popup")
            .background(Color(0xE61B1B22), RoundedCornerShape(16.dp)).padding(vertical = 8.dp),
    ) {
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
                Text(app.label, color = Color.White, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (section.apps.size > shown.size) {
            Text(
                "+${section.apps.size - shown.size} more",
                color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
    }
}
