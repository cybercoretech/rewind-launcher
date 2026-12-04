package net.cybercoretech.rewind.theme.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import net.cybercoretech.rewind.theme.PageTransition
import net.cybercoretech.rewind.theme.ScrollerStyle

/** True when the system animator duration scale is 0 (animations off). */
fun systemReducedMotion(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** [configFlag] or the system setting, re-read whenever the activity resumes. */
@Composable
fun rememberReducedMotion(configFlag: Boolean): Boolean {
    val context = LocalContext.current
    var system by remember { mutableStateOf(systemReducedMotion(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { system = systemReducedMotion(context) }
    return configFlag || system
}

fun RewindThemeState.pageTransition(): PageTransition =
    if (reducedMotion) PageTransition.SLIDE else pack.motion.page

fun RewindThemeState.scrollerStyle(): ScrollerStyle =
    if (reducedMotion) ScrollerStyle.BLOCK else pack.motion.scroller

fun RewindThemeState.cursorBlinks(): Boolean = !reducedMotion && pack.motion.cursor
