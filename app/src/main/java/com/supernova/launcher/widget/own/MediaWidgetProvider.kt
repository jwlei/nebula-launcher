package com.supernova.launcher.widget.own

import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
import com.supernova.launcher.notification.SupernovaNotificationListener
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

    companion object {

        fun draw(context: Context, manager: AppWidgetManager, widgetId: Int) {
            MediaWatch.ensure(context)
            val settings = OwnSettings.media.of(context, widgetId)
            val size = OwnViews.size(manager, widgetId)
            val allowed = SupernovaNotificationListener.isEnabled(context)
            val now = MediaWatch.now.takeIf { allowed }
            val views = RemoteViews(context.packageName, R.layout.widget_media)

            val art = now?.art?.takeIf { settings.art != MediaSettings.Art.HIDDEN }
            val backdrop = art?.takeIf { settings.art == MediaSettings.Art.BACKGROUND }
            // Over its own picture the text is white whatever the theme.
            val text = if (backdrop != null) {
                views.setInt(R.id.widgetMediaRoot, "setBackgroundResource", 0)
                WidgetTheme.Text(context.getColor(R.color.widgetText), context.getColor(R.color.widgetTextSecondary))
            } else {
                OwnViews.ground(context, views, R.id.widgetMediaRoot, settings.panel)
            }
            pictures(context, views, size, backdrop, art?.takeIf { backdrop == null })

            views.setTextViewText(R.id.widgetMediaTitle, now?.title ?: context.getString(R.string.widget_media_nothing))
            val under = when {
                !allowed -> context.getString(R.string.widget_media_allow)
                else -> now?.artist.orEmpty()
            }
            views.setTextViewText(R.id.widgetMediaArtist, under)
            OwnViews.show(views, R.id.widgetMediaArtist, under.isNotEmpty())
            views.setTextColor(R.id.widgetMediaTitle, text.main)
            views.setTextColor(R.id.widgetMediaArtist, text.secondary)

            val skip = now != null && settings.skip && size.widthDp >= SKIP_FROM_DP
            OwnViews.show(views, R.id.widgetMediaPlay, now != null)
            OwnViews.show(views, R.id.widgetMediaPrevious, skip)
            OwnViews.show(views, R.id.widgetMediaNext, skip)
            val playIcon = if (now?.playing == true) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            views.setImageViewResource(R.id.widgetMediaPlay, playIcon)
            BUTTONS.forEach { (view, button) ->
                views.setInt(view, "setColorFilter", text.main)
                val tap = OwnViews.broadcast(context, MediaWidgetProvider::class.java, button.action, widgetId)
                views.setOnClickPendingIntent(view, tap)
            }
            val open = when {
                !allowed -> {
                    val access = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    OwnViews.activity(context, widgetId, access)
                }
                else -> now?.open ?: idle(context, widgetId)
            }
            views.setOnClickPendingIntent(R.id.widgetMediaOpen, open)
            manager.updateAppWidget(widgetId, views)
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
        val open: PendingIntent?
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
    // thread, any number of times.
    fun ensure(context: Context) {
        val app = context.applicationContext
        main.post {
            val wanted = OwnWidget.MEDIA.any(app) || OwnWidget.GLANCE.any(app)
            if (manager != null || !wanted || !SupernovaNotificationListener.isEnabled(app)) return@post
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

    fun press(context: Context, button: Button) {
        ensure(context)
        main.post {
            val controls = controller?.transportControls ?: return@post
            when (button) {
                Button.PLAY -> if (now?.playing == true) controls.pause() else controls.play()
                Button.PREVIOUS -> controls.skipToPrevious()
                Button.NEXT -> controls.skipToNext()
            }
        }
    }

    private fun stop() {
        manager?.let { runCatching { it.removeOnActiveSessionsChangedListener(sessions) } }
        manager = null
        detach()
        publish()
    }

    private fun adopt(found: List<MediaController>) {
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
        val playing = active?.playbackState?.state == PlaybackState.STATE_PLAYING
        val named = active != null && (title.isNotBlank() || artist.isNotBlank())
        val art = picture?.let(::fingerprint)
        val next = if (named) listOf(title, artist, playing, art, active?.sessionToken) else null
        if (next == shown) return
        shown = next
        now = if (named) Now(title, artist, picture?.let(::bounded), playing, active?.sessionActivity) else null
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
