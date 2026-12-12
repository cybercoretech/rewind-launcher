package net.cybercoretech.rewind.home

import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable

/** The phone's adaptive icon shape, for folders set to Match icons. */
object SystemIconMask {
    /** A copy of the system icon mask in its 100 × 100 space, or null when it can't be read. */
    fun read(): Path? = runCatching {
        Path(AdaptiveIconDrawable(ColorDrawable(Color.BLACK), ColorDrawable(Color.BLACK)).iconMask)
    }.getOrNull()?.takeUnless { it.isEmpty }
}
