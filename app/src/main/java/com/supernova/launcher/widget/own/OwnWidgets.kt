package com.supernova.launcher.widget.own

import android.app.Activity
import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import com.supernova.launcher.LauncherActivity
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.runLogged
import com.supernova.launcher.widget.HostedBox
import com.supernova.launcher.widget.LookInk
import com.supernova.launcher.widget.WidgetTheme
import java.time.LocalDate
import java.util.concurrent.Executors

// Nebula: the widgets Nebula brings beside the Clock and Calendar: Media
// player, Battery, At a glance, Photo frame and Screen time. Each is an
// ordinary widget (it works in any launcher), set from its page in Settings
// (OwnWidgetSettings), and drawn on one background thread: a drawing reads
// the calendar, app usage or a picture file.
enum class OwnWidget(
    val provider: Class<out AppWidgetProvider>,
    val settings: SettingsOf<*>,
    private val draw: (Context, AppWidgetManager, Int) -> Unit
) {
    MEDIA(MediaWidgetProvider::class.java, OwnSettings.media, MediaWidgetProvider::draw),
    BATTERY(BatteryWidgetProvider::class.java, OwnSettings.battery, BatteryWidgetProvider::draw),
    GLANCE(GlanceWidgetProvider::class.java, OwnSettings.glance, GlanceWidgetProvider::draw),
    PHOTO(PhotoWidgetProvider::class.java, OwnSettings.photo, PhotoWidgetProvider::draw),
    SCREEN_TIME(ScreenTimeWidgetProvider::class.java, OwnSettings.screenTime, ScreenTimeWidgetProvider::draw);

    // As LauncherItem.widgetProvider holds it.
    fun component(context: Context): String = ComponentName(context, provider).flattenToString()

    fun ids(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, provider))

    fun any(context: Context): Boolean = ids(context).isNotEmpty()

    // Every widget of the kind again, from any thread.
    fun redraw(context: Context) {
        val app = context.applicationContext
        OwnWidgets.run { ids(app).forEach { drawNow(app, AppWidgetManager.getInstance(app), it) } }
    }

    fun redraw(context: Context, widgetId: Int) {
        val app = context.applicationContext
        OwnWidgets.run { drawNow(app, AppWidgetManager.getInstance(app), widgetId) }
    }

    // On the drawing thread already (OwnWidgetProvider).
    internal fun drawNow(context: Context, manager: AppWidgetManager, widgetId: Int) {
        runLogged("draw the $name widget") { draw(context, manager, widgetId) }
    }

    companion object {
        fun of(context: Context, provider: String?): OwnWidget? =
            provider?.let { name -> entries.firstOrNull { it.component(context) == name } }
    }
}

object OwnWidgets {

    private val drawing = Executors.newSingleThreadExecutor { Thread(it, "nebula-widgets") }

    internal fun run(work: () -> Unit) = drawing.execute { runLogged("update a widget") { work() } }

    fun redrawAll(context: Context) = OwnWidget.entries.forEach { it.redraw(context) }

    // The private apps as the widgets were last drawn for them; null before
    // the first look, which draws them once.
    private var drawnFor: Set<String>? = null

    // From the launcher, with each change of settings: the widgets that name
    // an app are drawn again once the private apps change. At a glance names
    // only what is playing, and is drawn when that does (MediaWatch).
    fun followPrivate(context: Context, prefs: LauncherPrefs) {
        if (prefs.lockedApps == drawnFor) return
        drawnFor = prefs.lockedApps
        MediaWatch.lookAgain()
        OwnWidget.MEDIA.redraw(context)
        OwnWidget.SCREEN_TIME.redraw(context)
    }

    // As the notification listener connects or disconnects: access was given or
    // taken away. The widgets that ask for it are drawn again here, as with
    // nothing playing before or after the watch has nothing new to draw.
    fun accessChanged(context: Context) {
        MediaWatch.ensure(context)
        OwnWidget.MEDIA.redraw(context)
        OwnWidget.GLANCE.redraw(context)
    }

    // From the app's start: what only a running app can be told. The battery's
    // level is sent to no one who isn't listening, and Screen time moves on
    // with every return to the home screen. Without it the widgets still
    // follow the alarm and the half hour, by alarms of their own that never
    // wake the phone (OwnViews.wake).
    fun start(app: Application) {
        val battery = object : BroadcastReceiver() {
            private var last = -1 to false
            override fun onReceive(context: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                // Not whether it is plugged in: a phone can say so first and
                // that it charges a moment later.
                val charging = BatteryWidgetProvider.Level.charging(intent)
                if (last == level to charging) return
                last = level to charging
                OwnWidget.BATTERY.redraw(app)
                OwnWidget.GLANCE.redraw(app)
            }
        }
        runLogged("watch the battery for the widgets") {
            app.registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            private var drawnAt = 0L
            // Nebula: a new day is drawn at once, however soon after the last.
            private var drawnOn: LocalDate? = null
            // Nebula: and so is usage access given or taken away since.
            private var drawnGranted: Boolean? = null
            override fun onActivityResumed(activity: Activity) {
                if (activity !is LauncherActivity) return
                MediaTicker.homeShown(app)
                val now = SystemClock.elapsedRealtime()
                val today = LocalDate.now()
                val granted = ScreenTime.granted(app)
                if (now - drawnAt < HOME_REDRAW_MS && today == drawnOn && granted == drawnGranted) return
                drawnAt = now
                drawnOn = today
                drawnGranted = granted
                OwnWidget.SCREEN_TIME.redraw(app)
                MediaWatch.ensure(app)
            }

            // Nebula: the widgets' alarms go as the app is force stopped: the
            // first screen of it sets them again, by a drawing. The battery's
            // broadcast above does it for the others.
            private var alarmsSet = false
            override fun onActivityCreated(activity: Activity, state: Bundle?) {
                if (alarmsSet) return
                alarmsSet = true
                OwnWidget.PHOTO.redraw(app)
                if (activity !is LauncherActivity) OwnWidget.SCREEN_TIME.redraw(app)
                run { com.supernova.launcher.widget.CalendarWidgetProvider.refreshAll(app) }
            }
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) {
                if (activity is LauncherActivity) MediaTicker.homeLeft()
            }
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        MediaWatch.ensure(app)
    }

    private const val HOME_REDRAW_MS = 60_000L
}

// What every one of them does as a widget: drawn on an update and a resize,
// its settings gone with it, and whatever it hears handled off the main
// thread.
abstract class OwnWidgetProvider(private val kind: OwnWidget) : AppWidgetProvider() {

    // The broadcasts, beside the widget's own, that mean "draw again".
    protected open val redrawOn: Set<String> = emptySet()

    final override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        OwnWidgets.run {
            try {
                super.onReceive(app, intent)
                handle(app, intent)
            } finally {
                pending?.finish()
            }
        }
    }

    private fun handle(context: Context, intent: Intent) {
        if (intent.action in redrawOn) {
            val manager = AppWidgetManager.getInstance(context)
            kind.ids(context).forEach { kind.drawNow(context, manager, it) }
        }
        received(context, intent)
    }

    // A broadcast of the widget's own (a button).
    protected open fun received(context: Context, intent: Intent) = Unit

    protected open fun deleted(context: Context, widgetIds: IntArray) = Unit

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) =
        appWidgetIds.forEach { kind.drawNow(context, manager, it) }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        options: Bundle
    ) = kind.drawNow(context, manager, appWidgetId)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetSettings.remove(context, appWidgetIds)
        deleted(context, appWidgetIds)
    }
}

// What their drawings share.
internal object OwnViews {

    class Size(val widthDp: Int, val heightDp: Int)

    // The widget's box, portrait: the narrowest it gets and the tallest.
    // On Nebula's home screen less Android's widget padding (HostedBox).
    fun size(context: Context, manager: AppWidgetManager, widgetId: Int): Size {
        val options = manager.getAppWidgetOptions(widgetId)
        val room = HostedBox.room(context, widgetId)
        val width = HostedBox.inside(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), room.acrossDp)
        val height = HostedBox.inside(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT), room.downDp)
        return Size(width ?: DEFAULT_DP, height ?: DEFAULT_DP)
    }

    // On the widgets' panel, or straight on the wallpaper: the background,
    // and the text colours that read on it. Nebula: the system's palette in
    // another launcher, as SystemLook decides; the text colour picked for
    // the widget over either (LookInk).
    fun ground(context: Context, views: RemoteViews, rootId: Int, panel: Boolean, widgetId: Int): WidgetTheme.Text {
        val text = SystemLook.ground(context, views, rootId, panel, widgetId) ?: plain(context, views, rootId, panel)
        return LookInk.on(context, widgetId, text)
    }

    private fun plain(context: Context, views: RemoteViews, rootId: Int, panel: Boolean): WidgetTheme.Text {
        views.setInt(rootId, "setBackgroundResource", if (panel) R.drawable.bg_widget_panel else 0)
        if (panel) WidgetTheme.applyPanel(context, views, rootId)
        return if (panel) WidgetTheme.onPanel(context) else WidgetTheme.onWallpaper(context)
    }

    fun show(views: RemoteViews, viewId: Int, shown: Boolean) =
        views.setViewVisibility(viewId, if (shown) android.view.View.VISIBLE else android.view.View.GONE)

    // A tap that comes back to the widget's own provider.
    fun broadcast(context: Context, provider: Class<*>, action: String, widgetId: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, widgetId,
            Intent(context, provider).setAction(action).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    // "3 h 12 min", or "12 min" under an hour.
    fun duration(context: Context, ms: Long): String {
        val (hours, minutes) = ScreenTime.hoursAndMinutes(ms)
        return if (hours > 0) {
            context.getString(R.string.widget_duration_h_min, hours, minutes)
        } else {
            context.getString(R.string.widget_duration_min, minutes)
        }
    }

    // Nebula: the action broadcast to the widget's provider at atMs. Each
    // widget its own, so two widgets' wake-ups never replace each other.
    // Inexact, which needs no permission, but in a window: a plain set()
    // may come long after the moment.
    fun wake(context: Context, provider: Class<*>, action: String, widgetId: Int, atMs: Long) {
        val tap = broadcast(context, provider, action, widgetId)
        context.getSystemService(AlarmManager::class.java)?.setWindow(AlarmManager.RTC, atMs, WAKE_WINDOW_MS, tap)
    }

    // The wake-ups of widgets gone.
    fun unwake(context: Context, provider: Class<*>, action: String, widgetIds: IntArray) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        widgetIds.forEach { alarms.cancel(broadcast(context, provider, action, it)) }
    }

    private const val DEFAULT_DP = 110
    // A minute; newer Androids may widen it to a few.
    const val WAKE_WINDOW_MS = 60_000L
}
