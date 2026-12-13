package net.cybercoretech.rewind.pages.widgets

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.model.builtin
import net.cybercoretech.rewind.model.isBuiltin
import net.cybercoretech.rewind.pages.widgets.retro.RetroWidgetView
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.theme.ui.RewindTheme
import kotlin.math.abs

/**
 * A widget: Rewind's own ([RetroWidgetView]), or another app's, drawn through [LocalWidgetViews]. An unbound ref (restored from a backup) shows
 * "Tap to set up again" ([onSetUp]); a missing provider, no host, or a provider that throws shows
 * "Widget unavailable" with Remove ([onRemove]). [visible] false (the page is out of sight) hides the view, so the
 * provider gets no updates. The provider is told its size when the view is created and when the size changes.
 * Long-press is the caller's: the grid's edit gestures and the strip's menu watch above this.
 */
@Composable
fun WidgetFrame(
    ref: WidgetRef,
    visible: Boolean,
    onSetUp: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ref.isBuiltin) {
        val kind = ref.builtin
        // A kind from a newer Rewind: shown as unavailable, kept in the layout.
        if (kind == null) Notice(stringResource(R.string.widget_unavailable), "widget-unavailable", modifier, action = stringResource(R.string.widget_remove) to onRemove)
        else RetroWidgetView(kind, visible, modifier)
        return
    }
    val views = LocalWidgetViews.current
    var failed by remember(ref.appWidgetId) { mutableStateOf(false) }
    when {
        !ref.bound -> Notice(stringResource(R.string.widget_set_up_again), "widget-setup", modifier, onTap = onSetUp)
        views == null || failed || !runCatching { views.hasProvider(ref.appWidgetId) }.getOrDefault(false) ->
            Notice(stringResource(R.string.widget_unavailable), "widget-unavailable", modifier, action = stringResource(R.string.widget_remove) to onRemove)
        else -> {
            val density = LocalDensity.current
            var size by remember { mutableStateOf<DpSize?>(null) }
            // The size last told to the provider: never twice for one size.
            val sent = remember(ref.appWidgetId) { arrayOfNulls<DpSize>(1) }
            AndroidView(
                modifier = modifier.onSizeChanged { with(density) { size = DpSize(it.width.toDp(), it.height.toDp()) } },
                factory = { ctx ->
                    WidgetTouchFrame(ctx).also { frame ->
                        runCatching { views.createView(ctx, ref.appWidgetId) }
                            .onSuccess { frame.addView(it, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)) }
                            .onFailure { failed = true }
                    }
                },
                update = { frame ->
                    frame.visibility = if (visible) View.VISIBLE else View.INVISIBLE
                    val s = size
                    val child = frame.getChildAt(0)
                    if (s != null && child != null && sent[0] != s) {
                        sent[0] = s
                        runCatching { views.setSize(child, s) }.onFailure { failed = true }
                    }
                },
            )
        }
    }
}

/** A themed frame with a line of text: tapping it calls [onTap], or a button row calls [action]. */
@Composable
private fun Notice(text: String, tag: String, modifier: Modifier, onTap: (() -> Unit)? = null, action: Pair<String, () -> Unit>? = null) {
    val tokens = RewindTheme.current.tokens
    val shape = RoundedCornerShape(12.dp)
    // The caller's modifier may carry its own test tag, so this state's tag sits on the inner node.
    Box(modifier) { Column(
        Modifier.fillMaxSize().background(tokens.surface.copy(alpha = 0.85f), shape).border(1.dp, tokens.accent.copy(alpha = 0.6f), shape)
            .then(if (onTap != null) Modifier.clickable(onClick = onTap).semantics { role = Role.Button } else Modifier)
            .testTag(tag).padding(8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = tokens.surfaceText, fontSize = 14.sp, textAlign = TextAlign.Center)
        action?.let { (label, onClick) ->
            Box(
                Modifier.heightIn(min = 48.dp).testTag("widget-remove").clickable(onClick = onClick).semantics { role = Role.Button }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = tokens.accent, fontSize = 14.sp) }
        }
    } }
}

/**
 * Holds a widget view and gives a horizontal swipe back to the pager: once a move is past the touch slop and more
 * sideways than up or down, the widget is cancelled and the rest of the gesture is left unhandled, so Compose's
 * pager (which skips handled events) can take it.
 */
@SuppressLint("ViewConstructor")
class WidgetTouchFrame(context: Context) : FrameLayout(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var released = false

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = ev.x; downY = ev.y; released = false }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - downX)
                if (dx > slop && dx > abs(ev.y - downY)) released = true
            }
        }
        return released
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) released = false
        if (released) return false
        return super.dispatchTouchEvent(ev)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = false
}

/** What a dragged widget looks like under the finger: an outline of its size. */
@Composable
fun WidgetGhost(size: androidx.compose.ui.unit.Dp) {
    val tokens = RewindTheme.current.tokens
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.size(size).background(tokens.surface.copy(alpha = 0.5f), shape).border(2.dp, tokens.accent, shape))
}
