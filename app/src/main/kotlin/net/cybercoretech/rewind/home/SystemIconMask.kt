package net.cybercoretech.rewind.home

import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.core.graphics.drawable.toDrawable

/** The phone's adaptive icon shape, for folders set to Match icons. */
object SystemIconMask {
    /** A copy of the system icon mask in its 100 × 100 space, or null when it can't be read. */
    fun read(): Path? = runCatching {
        Path(AdaptiveIconDrawable(Color.BLACK.toDrawable(), Color.BLACK.toDrawable()).iconMask)
    }.getOrNull()?.takeUnless { it.isEmpty }

    /** Whether [a] and [b] trace the same outline (a fresh read is a new Path even when the shape hasn't changed). */
    fun sameShape(a: Path?, b: Path?): Boolean = when {
        a == null || b == null -> a == null && b == null
        else -> a.approximate(0.5f).contentEquals(b.approximate(0.5f))
    }
}
