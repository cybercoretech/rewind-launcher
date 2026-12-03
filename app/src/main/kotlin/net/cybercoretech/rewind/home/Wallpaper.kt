package net.cybercoretech.rewind.home

import android.content.ActivityNotFoundException
import android.content.Intent

/**
 * Starts the system wallpaper chooser through [start]. False when nothing on the device handles it, so the
 * caller can say so instead of crashing.
 */
fun openWallpaperChooser(title: CharSequence, start: (Intent) -> Unit): Boolean = try {
    start(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), title))
    true
} catch (_: ActivityNotFoundException) {
    false
}
