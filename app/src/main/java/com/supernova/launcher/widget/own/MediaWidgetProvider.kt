package com.supernova.launcher.widget.own

import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.RemoteViews
import androidx.core.graphics.get
import androidx.core.graphics.scale
import com.supernova.launcher.R
import com.supernova.launcher.data.appLabel
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.widget.LookInk
import com.supernova.launcher.widget.WidgetIntents
import com.supernova.launcher.widget.WidgetTheme

// Nebula: the Media player widget: what is playing, its picture, and play,
// previous and next. It reads the phone's media sessions, which Android
// shows only to an app with notification access (the same access the badges
// use); without it the widget asks for it.
class MediaWidgetProvider : OwnWidgetProvider(OwnWidget.MEDIA) {

    override fun received(context: Context, intent: Intent) {
        MediaWatch.Button.entries.firstOrNull { it.action == intent.action }?.let { MediaWatch.press(context, it) }
    }

    override val redrawOn = setOf(ACTION_LOOK)

    override fun onDisabled(context: Context) = MediaWatch.release(context)

    companion object {

        fun draw(context: Context, manager: AppWidgetManager, widgetId: Int) {
            MediaWatch.ensure(context)
            val settings = OwnSettings.media.of(context, widgetId)
            val size = OwnViews.size(manager, widgetId)
            val allowed = SupernovaNotificationListener.isEnabled(context)
            val now = MediaWatch.now.takeIf { allowed }
            // Nebula: with nothing playing, the player last heard, to resume.
            val last = if (allowed && now == null) LastPlayer.of(context) else null
            val views = RemoteViews(context.packageName, R.layout.widget_media)

            val art = now?.art?.takeIf { settings.art != MediaSettings.Art.HIDDEN }
            val backdrop = art?.takeIf { settings.art == MediaSettings.Art.BACKGROUND }
            // Over its own picture the text is white whatever the theme, but
            // for a colour picked for it.
            val text = if (backdrop != null) {
                views.setInt(R.id.widgetMediaRoot, "setBackgroundResource", 0)
                val white = context.getColor(R.color.widgetText)
                val faint = context.getColor(R.color.widgetTextSecondary)
                LookInk.on(context, widgetId, WidgetTheme.Text(white, faint))
            } else {
                OwnViews.ground(context, views, R.id.widgetMediaRoot, settings.panel, widgetId)
            }
            pictures(context, views, size, backdrop, art?.takeIf { backdrop == null })

            views.setTextViewText(R.id.widgetMediaTitle, now?.title ?: context.getString(R.string.widget_media_nothing))
            val under = under(context, allowed, now, last?.first)
            views.setTextViewText(R.id.widgetMediaArtist, under)
            OwnViews.show(views, R.id.widgetMediaArtist, under.isNotEmpty())
            views.setTextColor(R.id.widgetMediaTitle, text.main)
            views.setTextColor(R.id.widgetMediaArtist, text.secondary)

            val skip = now != null && settings.skip && size.widthDp >= SKIP_FROM_DP
            OwnViews.show(views, R.id.widgetMediaPlay, now != null || last != null)
            progress(views, now, text)
            OwnViews.show(views, R.id.widgetMediaPrevious, skip)
            OwnViews.show(views, R.id.widgetMediaNext, skip)
            val playing = now?.playing == true
            val playIcon = if (playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            views.setImageViewResource(R.id.widgetMediaPlay, playIcon)
            // Nebula: read out as what a tap does now, as the icon shows it.
            val playSays = if (playing) R.string.widget_media_pause else R.string.widget_media_resume
            views.setContentDescription(R.id.widgetMediaPlay, context.getString(playSays))
            BUTTONS.forEach { (view, button) ->
                views.setInt(view, "setColorFilter", text.main)
                val tap = OwnViews.broadcast(context, MediaWidgetProvider::class.java, button.action, widgetId)
                views.setOnClickPendingIntent(view, tap)
            }
            views.setOnClickPendingIntent(R.id.widgetMediaOpen, opens(context, widgetId, allowed, now, last?.second))
            manager.updateAppWidget(widgetId, views)
            MediaTicker.follow()
        }

        // Nebula: the bar alone, moved to where the track is now, on every
        // Media widget: one number put into what they show (a partial
        // update). Whether there is more to come (MediaTicker).
        fun step(context: Context): Boolean {
            val progress = MediaWatch.now?.takeIf { it.playing }?.progress
            val ids = if (progress != null) OwnWidget.MEDIA.ids(context) else IntArray(0)
            if (progress == null || ids.isEmpty()) return false
            val at = android.os.SystemClock.elapsedRealtime()
            val views = RemoteViews(context.packageName, R.layout.widget_media)
            views.setProgressBar(R.id.widgetMediaProgress, MediaProgress.MAX, progress.at(at, playing = true), false)
            AppWidgetManager.getInstance(context).partiallyUpdateAppWidget(ids, views)
            return progress.moves(at)
        }

        // What a tap on the widget opens: notification access while it has
        // none, else the player, the one last heard, or the idle choice.
        private fun opens(
            context: Context,
            widgetId: Int,
            allowed: Boolean,
            now: MediaWatch.Now?,
            lastOpen: Intent?
        ): PendingIntent = if (!allowed) {
            WidgetIntents.opens(context, "media/$widgetId", Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } else {
            // Nebula: the player opens behind its lock (WidgetIntents.opens).
            now?.open?.let { WidgetIntents.sends(context, "media/$widgetId", it) }
                ?: lastOpen?.let { WidgetIntents.opens(context, "media/$widgetId", it) } ?: idle(context, widgetId)
        }

        // The playing thing's picture: filling the widget, dimmed for the
        // text over it, or small beside the title. Either may be null.
        private fun pictures(
            context: Context,
            views: RemoteViews,
            size: OwnViews.Size,
            backdrop: Bitmap?,
            thumb: Bitmap?
        ) {
            val density = context.resources.displayMetrics.density
            OwnViews.show(views, R.id.widgetMediaBackdrop, backdrop != null)
            if (backdrop != null) {
                val corner = context.resources.getDimension(R.dimen.widget_corner_radius)
                val scale = minOf(1f, BACKDROP_MAX_PX / (size.widthDp * density))
                val width = (size.widthDp * density * scale).toInt()
                val height = (size.heightDp * density * scale).toInt()
                val picture = WidgetBitmaps.filled(backdrop, width, height, corner * scale, SCRIM)
                views.setImageViewBitmap(R.id.widgetMediaBackdrop, picture)
            }
            OwnViews.show(views, R.id.widgetMediaArt, thumb != null)
            if (thumb != null) {
                val side = (THUMB_DP * density).toInt()
                val picture = WidgetBitmaps.filled(thumb, side, side, side * THUMB_ROUND)
                views.setImageViewBitmap(R.id.widgetMediaArt, picture)
            }
        }

        // Under the title: the access to allow, the artist, or the player
        // that play resumes.
        private fun under(context: Context, allowed: Boolean, now: MediaWatch.Now?, last: String?): String = when {
            !allowed -> context.getString(R.string.widget_media_allow)
            last != null ->
                context.getString(R.string.widget_media_last, context.packageManager.appLabel(last) ?: last)
            else -> now?.artist.orEmpty()
        }

        // Nebula: how far into the track, where the player says how long it
        // is. Worked out at each drawing (MediaProgress), and moved on
        // between them while the home screen is in front (step).
        private fun progress(views: RemoteViews, now: MediaWatch.Now?, text: WidgetTheme.Text) {
            val progress = now?.progress
            OwnViews.show(views, R.id.widgetMediaProgress, progress != null)
            if (progress == null) return
            val played = progress.at(android.os.SystemClock.elapsedRealtime(), now?.playing == true)
            views.setProgressBar(R.id.widgetMediaProgress, MediaProgress.MAX, played, false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widgetMediaProgress, "setProgressTintList", ColorStateList.valueOf(text.main)
                )
                views.setColorStateList(
                    R.id.widgetMediaProgress, "setProgressBackgroundTintList", ColorStateList.valueOf(text.secondary)
                )
            }
        }

        private val BUTTONS = listOf(
            R.id.widgetMediaPlay to MediaWatch.Button.PLAY,
            R.id.widgetMediaPrevious to MediaWatch.Button.PREVIOUS,
            R.id.widgetMediaNext to MediaWatch.Button.NEXT
        )

        // A tap with nothing to open: the widget looked at again.
        private fun idle(context: Context, widgetId: Int): PendingIntent =
            OwnViews.broadcast(context, MediaWidgetProvider::class.java, ACTION_LOOK, widgetId)

        private const val ACTION_LOOK = "com.jwlei.nebula.widget.MEDIA_LOOK"


        private const val THUMB_DP = 56
        private const val THUMB_ROUND = 0.18f
        private const val SKIP_FROM_DP = 200
        private const val BACKDROP_MAX_PX = 640f
        private const val SCRIM = 0x73000000
    }
}

// Whether a widget that shows what is playing is up.
private fun wanted(context: Context): Boolean = OwnWidget.MEDIA.any(context) || OwnWidget.GLANCE.any(context)

// Nebula: what is playing, for the Media player and At a glance widgets,
// followed while the app runs: the phone's media sessions, the one playing
// first. Every use is behind the notification access check, and losing the
// access mid-way simply ends the watch.
object MediaWatch {

    class Now(
        val title: String,
        val artist: String,
        // A copy no larger than ART_MAX_PX, never the session's own.
        val art: Bitmap?,
        val playing: Boolean,
        // The player's own screen, where it offers one.
        val open: PendingIntent?,
        // Nebula: how far into the track, when the player says.
        val progress: MediaProgress? = null
    )

    enum class Button(val action: String) {
        PLAY("com.jwlei.nebula.widget.MEDIA_PLAY"),
        PREVIOUS("com.jwlei.nebula.widget.MEDIA_PREVIOUS"),
        NEXT("com.jwlei.nebula.widget.MEDIA_NEXT")
    }

    @Volatile
    var now: Now? = null
        private set

    private val main = Handler(Looper.getMainLooper())
    private var manager: MediaSessionManager? = null
    private var controller: MediaController? = null
    private var shown: List<Any?>? = null

    // The application itself, which lives as long as this does.
    private var app: Application? = null

    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { adopt(it.orEmpty().filterNotNull()) }

    private val changes = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() {
            detach()
            publish()
        }
    }

    // Starts the watch if a widget needs it and it isn't running. From any
    // thread, any number of times. One that lost its access hears no more,
    // not even with the access given back, so it ends first.
    fun ensure(context: Context) {
        val app = context.applicationContext
        main.post {
            val allowed = SupernovaNotificationListener.isEnabled(app)
            if (manager != null && !allowed) stop()
            if (manager != null || !allowed || !wanted(app)) return@post
            this.app = app as? Application
            val listener = ComponentName(app, SupernovaNotificationListener::class.java)
            val found = app.getSystemService(MediaSessionManager::class.java) ?: return@post
            try {
                found.addOnActiveSessionsChangedListener(sessions, listener, main)
                manager = found
                adopt(found.getActiveSessions(listener))
            } catch (_: SecurityException) {
                stop()
            }
        }
    }

    // The private apps changed (OwnWidgets.followPrivate): the player shown
    // may be one now, and one left out may no longer be.
    fun lookAgain() {
        main.post {
            val app = app ?: return@post
            val listener = ComponentName(app, SupernovaNotificationListener::class.java)
            try {
                manager?.let { adopt(it.getActiveSessions(listener)) }
            } catch (_: SecurityException) {
                stop()
            }
        }
    }

    // Nebula: ends the watch once no widget needs it, the last one removed.
    // From any thread.
    fun release(context: Context) {
        val app = context.applicationContext
        main.post { if (manager != null && !wanted(app)) stop() }
    }

    fun press(context: Context, button: Button) {
        ensure(context)
        val app = context.applicationContext
        main.post {
            val controls = controller?.transportControls
            when {
                // Nebula: nothing playing, so play resumes the last player.
                controls == null -> if (button == Button.PLAY) LastPlayer.resume(app) else Unit
                button == Button.PLAY -> if (now?.playing == true) controls.pause() else controls.play()
                button == Button.PREVIOUS -> controls.skipToPrevious()
                else -> controls.skipToNext()
            }
        }
    }

    private fun stop() {
        manager?.let { runCatching { it.removeOnActiveSessionsChangedListener(sessions) } }
        manager = null
        detach()
        publish()
    }

    private fun adopt(all: List<MediaController>) {
        // A private app's player is not shown, nor kept as the last one.
        val private = app?.let { com.supernova.launcher.ui.PrivateApps.packages(it) }.orEmpty()
        val found = all.filterNot { it.packageName in private }
        val next = found.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: found.firstOrNull()
        if (next?.sessionToken != controller?.sessionToken) {
            detach()
            controller = next?.also { it.registerCallback(changes, main) }
        }
        publish()
    }

    private fun detach() {
        controller?.let { runCatching { it.unregisterCallback(changes) } }
        controller = null
    }

    // Players report their state as often as every second: the widgets are
    // drawn again only when something they show has changed.
    private fun publish() {
        val active = controller
        val metadata = active?.let { runCatching { it.metadata }.getOrNull() }
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val picture = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val state = active?.playbackState
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val named = active != null && (title.isNotBlank() || artist.isNotBlank())
        val art = picture?.let(::fingerprint)
        // Nebula: the bar moves on its own; only a seek or a new length redraws.
        val progress = state?.let {
            val length = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            MediaProgress.of(length, it.position, it.lastPositionUpdateTime, it.playbackSpeed)
        }
        val next = if (named) {
            listOf(title, artist, playing, art, active?.sessionToken, progress?.durationMs, progress?.anchor(playing))
        } else {
            null
        }
        if (next == shown) return
        shown = next
        // Nebula: the player to resume once it stops.
        active?.packageName?.takeIf { named }?.let { pkg -> app?.let { LastPlayer.remember(it, pkg) } }
        now = if (named) {
            Now(title, artist, picture?.let(::bounded), playing, active?.sessionActivity, progress)
        } else {
            null
        }
        app?.let {
            OwnWidget.MEDIA.redraw(it)
            OwnWidget.GLANCE.redraw(it)
        }
    }

    // Size and a sparse sample of pixels: enough to tell covers apart.
    private fun fingerprint(bitmap: Bitmap): Long {
        var hash = bitmap.width * HASH_STEP + bitmap.height
        for (i in 0 until SAMPLES) {
            val x = (bitmap.width - 1) * (i % SAMPLE_SIDE) / (SAMPLE_SIDE - 1)
            val y = (bitmap.height - 1) * (i / SAMPLE_SIDE) / (SAMPLE_SIDE - 1)
            hash = hash * HASH_STEP + runCatching { bitmap[x, y] }.getOrDefault(0)
        }
        return hash
    }

    private fun bounded(source: Bitmap): Bitmap {
        val scale = ART_MAX_PX.toFloat() / maxOf(source.width, source.height)
        val width = (source.width * minOf(1f, scale)).toInt().coerceAtLeast(1)
        val height = (source.height * minOf(1f, scale)).toInt().coerceAtLeast(1)
        // Always a copy: the player may reuse or free its own.
        return source.scale(width, height).let {
            if (it === source) source.copy(Bitmap.Config.ARGB_8888, false) else it
        }
    }

    private const val ART_MAX_PX = 480
    private const val SAMPLE_SIDE = 4
    private const val HASH_STEP = 31L
    private const val SAMPLES = SAMPLE_SIDE * SAMPLE_SIDE
}
