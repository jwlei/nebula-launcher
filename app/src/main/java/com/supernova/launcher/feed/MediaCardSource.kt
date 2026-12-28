package com.supernova.launcher.feed

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.widget.own.ArtPrint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// Now-playing card. getActiveSessions works for us because the notification
// listener component is ours; the same enabled check the badges flow uses
// gates every call, and a SecurityException (access revoked mid-session)
// simply hides the card. Nebula: without the access the state says so, for the
// empty page to ask for it; the feed shows no card for that. Dormant while hidden: the sessions listener and the
// controller callback exist only between onShown and onHidden.
class MediaCardSource(private val context: Context) : CardSource<MediaCardSource.MediaState> {

    sealed class MediaState {
        object NeedsAccess : MediaState()

        // Equal when nothing shown changed, so the state flow drops the repeat
        // and the feed isn't rebuilt for it (publish reuses the artwork copy).
        data class Playing(
            val title: String,
            val artist: String,
            // Bounded copy (<= ART_MAX_PX on the long edge), never the session's
            // original bitmap.
            val artwork: Bitmap?,
            val isPlaying: Boolean,
            val controller: MediaController
        ) : MediaState()
    }

    override val state = MutableStateFlow<MediaState?>(null)

    private val handler = Handler(Looper.getMainLooper())
    private var manager: MediaSessionManager? = null
    private var controller: MediaController? = null
    private var shown = false

    private val listenerComponent by lazy {
        ComponentName(context, SupernovaNotificationListener::class.java)
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
            adoptController(sessions.orEmpty().filterNotNull())
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(playbackState: PlaybackState?) = publish()

        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()

        override fun onSessionDestroyed() {
            // The manager will usually follow up with a sessions-changed call;
            // drop the dead controller immediately so no control can target it.
            detachController()
            publish()
        }
    }

    override fun onShown() {
        if (shown) return
        shown = true
        if (!SupernovaNotificationListener.isEnabled(context)) {
            state.value = MediaState.NeedsAccess
            return
        }
        val sessionManager = context.getSystemService(MediaSessionManager::class.java) ?: return
        manager = sessionManager
        try {
            sessionManager.addOnActiveSessionsChangedListener(
                sessionsListener, listenerComponent, handler
            )
            adoptController(sessionManager.getActiveSessions(listenerComponent))
        } catch (_: SecurityException) {
            // Access revoked since the isEnabled check; behave as if disabled.
            teardown()
            state.value = MediaState.NeedsAccess
        }
    }

    override fun onHidden() {
        if (!shown) return
        shown = false
        teardown()
    }

    // Nebula: the home screen away with the feed open (FeedController): nothing
    // is heard meanwhile, and what is shown stays. Back, it is read again.
    private var paused = false

    fun pause() {
        val sessionManager = manager?.takeIf { shown && !paused } ?: return
        paused = true
        runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsListener) }
        controller?.let { runCatching { it.unregisterCallback(controllerCallback) } }
    }

    fun resume() {
        val sessionManager = manager?.takeIf { shown && paused } ?: return
        paused = false
        // The same player keeps its controller, so the same card is no news.
        runCatching { controller?.registerCallback(controllerCallback, handler) }
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, handler)
            adoptController(sessionManager.getActiveSessions(listenerComponent))
        } catch (_: SecurityException) {
            teardown()
            state.value = MediaState.NeedsAccess
        }
    }

    // Nebula: notification access is granted (or taken back) in the system's
    // settings, with the feed still open behind them: on the way back the source
    // restarts if access changed, so the card shows without reopening the feed.
    fun refresh() {
        if (!shown) return
        if (SupernovaNotificationListener.isEnabled(context) == (manager != null)) return
        onHidden()
        onShown()
    }

    private fun teardown() {
        manager?.let {
            runCatching { it.removeOnActiveSessionsChangedListener(sessionsListener) }
        }
        manager = null
        paused = false
        detachController()
        state.value = null
    }

    private fun adoptController(all: List<MediaController>) {
        if (!shown) return
        // Nebula: a private app's player has no card.
        val private = com.supernova.launcher.ui.PrivateApps.packages(context)
        val sessions = all.filterNot { it.packageName in private }
        // Prefer the session that is actually playing; else the first one
        // with anything to show.
        val next = sessions.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: sessions.firstOrNull()
        if (next?.sessionToken != controller?.sessionToken) {
            detachController()
            controller = next?.also { it.registerCallback(controllerCallback, handler) }
        }
        publish()
    }

    private fun detachController() {
        controller?.let { runCatching { it.unregisterCallback(controllerCallback) } }
        controller = null
    }

    private fun publish() {
        val active = controller
        if (!shown || active == null) {
            state.value = null
            return
        }
        val metadata = runCatching { active.metadata }.getOrNull()
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        // A session with no metadata at all renders as an empty card; skip it.
        if (title.isBlank() && artist.isBlank()) {
            state.value = null
            return
        }
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        state.value = MediaState.Playing(
            title = title,
            artist = artist,
            artwork = art?.let(::artworkFor),
            isPlaying = active.playbackState?.state == PlaybackState.STATE_PLAYING,
            controller = active
        )
    }

    // Every callback brings the artwork as a new bitmap, even when the
    // picture is the same, and a new scaled copy would make each state
    // unequal to the last; players that report their state every second
    // would rebuild the feed as often. The same picture keeps its copy.
    private var artFingerprint: Long? = null
    private var artCopy: Bitmap? = null

    private fun artworkFor(source: Bitmap): Bitmap {
        val fingerprint = ArtPrint.of(source)
        artCopy?.let { if (fingerprint == artFingerprint) return it }
        return bounded(source).also {
            artFingerprint = fingerprint
            artCopy = it
        }
    }
}

// Session artwork can be full-resolution album art; the card draws it at
// 56dp, so cap the copy we hold.
private fun bounded(source: Bitmap): Bitmap {
    val longEdge = maxOf(source.width, source.height)
    if (longEdge <= ART_MAX_PX) return source
    val scale = ART_MAX_PX.toFloat() / longEdge
    return Bitmap.createScaledBitmap(
        source,
        (source.width * scale).toInt().coerceAtLeast(1),
        (source.height * scale).toInt().coerceAtLeast(1),
        true
    )
}

private const val ART_MAX_PX = 256
