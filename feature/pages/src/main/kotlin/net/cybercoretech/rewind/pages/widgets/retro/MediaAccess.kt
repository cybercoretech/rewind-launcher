package net.cybercoretech.rewind.pages.widgets.retro

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.app.ActivityOptions
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.staticCompositionLocalOf
import net.cybercoretech.rewind.apps.notifications.PreviewListenerService

/** What the Cassette player shows: no notification access, nothing to play, or a tape. */
sealed interface CassetteReading {
    data object NoAccess : CassetteReading
    data object NoTape : CassetteReading
    data class Tape(val title: String, val artist: String, val playing: Boolean) : CassetteReading
}

/**
 * The phone's media, as the Cassette player uses it. [watch] reports the current reading at once and on every change
 * until the returned stop is called; the controls act on the session it last reported.
 */
interface MediaAccess {
    fun watch(onChange: (CassetteReading) -> Unit): () -> Unit
    fun play()
    fun pause()
    fun previous()
    fun next()
    /** Opens the playing app (its session's own screen, else its launcher entry). */
    fun openPlayer()
}

/** A media source for tests and previews; null means the phone's own ([AndroidMediaAccess]). */
val LocalRetroMedia = staticCompositionLocalOf<MediaAccess?> { null }

/**
 * Media sessions through Rewind's notification access (the same grant as badges: no permission of its own). The
 * session shown is the one playing, else the most recent. Without access the system throws, read as [CassetteReading.NoAccess].
 */
class AndroidMediaAccess(private val context: Context) : MediaAccess {
    private val component = ComponentName(context, PreviewListenerService::class.java)
    private var current: MediaController? = null

    override fun watch(onChange: (CassetteReading) -> Unit): () -> Unit {
        val manager = context.getSystemService(MediaSessionManager::class.java) ?: run { onChange(CassetteReading.NoTape); return {} }
        val handler = Handler(Looper.getMainLooper())
        val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
        var sessions: List<MediaController> = emptyList()
        fun pick() {
            current = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
            onChange(current?.let(::readingOf) ?: CassetteReading.NoTape)
        }
        fun track(list: List<MediaController>?) {
            callbacks.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
            callbacks.clear()
            sessions = list.orEmpty()
            sessions.forEach { c ->
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) = pick()
                    override fun onMetadataChanged(metadata: MediaMetadata?) = pick()
                    override fun onSessionDestroyed() { sessions = sessions - c; pick() }
                }
                c.registerCallback(cb, handler)
                callbacks[c] = cb
            }
            pick()
        }
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { track(it) }
        try {
            manager.addOnActiveSessionsChangedListener(listener, component, handler)
            track(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            onChange(CassetteReading.NoAccess)
            return {}
        }
        return {
            runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
            callbacks.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
            callbacks.clear()
            current = null
        }
    }

    private fun readingOf(c: MediaController): CassetteReading.Tape {
        val m = c.metadata
        val title = m?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: ""
        val artist = m?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
        val state = c.playbackState?.state
        return CassetteReading.Tape(title, artist, state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING)
    }

    override fun play() { runCatching { current?.transportControls?.play() } }
    override fun pause() { runCatching { current?.transportControls?.pause() } }
    override fun previous() { runCatching { current?.transportControls?.skipToPrevious() } }
    override fun next() { runCatching { current?.transportControls?.skipToNext() } }
    override fun openPlayer() {
        val c = current ?: return
        // The player is usually in the background: lend it Rewind's right to start an activity (Android 14+), as
        // opening a notification does, or the system drops the start without an error.
        runCatching { c.sessionActivity!!.send(context, 0, null, null, null, null, backgroundStartOptions()) }.recoverCatching {
            context.startActivity(context.packageManager.getLaunchIntentForPackage(c.packageName)!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** Options that let a PendingIntent Rewind sends start an activity from the background (Android 14+); null before. */
internal fun backgroundStartOptions(): Bundle? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            .toBundle()
    } else {
        null
    }
