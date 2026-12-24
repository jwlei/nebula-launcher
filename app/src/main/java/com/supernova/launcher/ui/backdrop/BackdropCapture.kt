package com.supernova.launcher.ui.backdrop

import android.accessibilityservice.AccessibilityService
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.Window
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.ui.HomeWallpaperColors

// Nebula: takes the picture of the wallpaper that Backdrop blurs. A launcher
// can't read the wallpaper, so the accessibility service screenshots the
// screen with this activity's window hidden for those frames: the screen
// blinks once. The status and navigation bars are in the screenshot; what
// they draw is taken off the wallpaper again (BarFill).
//
// auto (the home screen): taken by itself when the picture is missing or
// taken at another screen size, on a home screen with nothing open over it.
// A new wallpaper is not taken by itself where Nebula may post a
// notification: WallpaperNotice asks, and its tap brings the home screen
// back with now(). Settings passes auto = false and takes it only when
// asked (now()), over its own window, which shows the wallpaper.
// One function per step of taking it, and per event that may call for one.
@Suppress("TooManyFunctions")
class BackdropCapture(
    private val activity: ComponentActivity,
    private val homeIsClear: () -> Boolean,
    private val auto: Boolean = true
) : DefaultLifecycleObserver {

    // Asked for (now()): kept until a picture is taken, through any resume.
    private var forced = false
    // Dialogs over the window (the Style sheet) hidden with it, and the dim
    // each had behind it.
    private var over: List<Window> = emptyList()
    private var dims = FloatArray(0)
    // The wallpaper changed while this activity was up.
    private var changed = false
    private var busy = false
    private var tries = 0
    private val restore = Runnable { show() }
    private val run = Runnable { capture() }
    // What the wallpaper last reported: a live one reports the colours it
    // has over and over, or others as it plays, and neither is another
    // wallpaper (ColorReports).
    private var reported = ColorReports<WallpaperColors>()
    // The live wallpaper there was as the home screen came up, if its colours
    // could be read then: the ones the home screen wears (LiveColors).
    internal var playing: String? = null
        private set
    // Every report has the picture's age asked again, as a wallpaper set
    // anew is told by its id whatever its colours.
    private val wallpaperChanged = WallpaperManager.OnColorsChangedListener { colors, which ->
        if (which and WallpaperManager.FLAG_SYSTEM != 0) {
            if (auto && reported.changed(colors, LiveWallpaper.name(activity))) changed = true
            soon()
        }
    }

    // After each picture this one takes: Settings redraws its rows.
    var onTaken: () -> Unit = {}

    init {
        activity.lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        // The colours the wallpaper has now, and what plays it if it is a
        // live one, to tell a report of another wallpaper by. Only the home
        // screen acts on one (auto), so Settings reads neither.
        if (auto) {
            val colors = HomeWallpaperColors.read(activity)
            val live = LiveWallpaper.name(activity)
            reported = ColorReports(colors, live)
            playing = live.takeIf { colors != null }
        }
        WallpaperManager.getInstance(activity)
            .addOnColorsChangedListener(wallpaperChanged, Handler(Looper.getMainLooper()))
    }

    override fun onDestroy(owner: LifecycleOwner) {
        WallpaperManager.getInstance(activity).removeOnColorsChangedListener(wallpaperChanged)
    }

    // After the way back in has settled: an app's closing animation would
    // be in the picture.
    override fun onResume(owner: LifecycleOwner) {
        if (auto) Backdrop.forgetScreen()
        soon()
    }

    // The screen was turned, or a foldable opened or closed, with the home
    // screen in front: no resume follows, and the picture is of the screen as
    // it was. It stands in, filling the screen (PictureFit), until the turn
    // has settled and a new one is taken. Turned back, the one from before is
    // there still.
    fun onTurned() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        Backdrop.turnedTo(activity)
        soon(TURN_MS)
    }

    // Take the picture as soon as the window is clear, whatever there is,
    // with over (dialogs on this window) hidden as well.
    fun now(over: List<Window> = emptyList()) {
        this.over = over
        forced = true
        tries = 0
        soon(NOW_MS)
    }

    private fun soon(delay: Long = SETTLE_MS) {
        val decor = activity.window.decorView
        decor.removeCallbacks(run)
        decor.postDelayed(run, delay)
    }

    private fun capture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        // The picture's age is read off the one kept on disk: that is read
        // first, off the main thread, and this is asked again once it is.
        val needed = forced ||
            (auto && Backdrop.pictureRead(activity) { soon(0) } && BackdropAge.due(activity, changed))
        val service = SupernovaAccessibilityService.service()?.takeIf { needed } ?: return
        // Settings has its focus in a dialog while the Style sheet asks.
        val ready = !busy && activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            (activity.hasWindowFocus() || over.isNotEmpty()) && homeIsClear()
        if (ready) {
            start(service)
        } else if (forced && tries++ < RETRIES) {
            soon()
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun start(service: AccessibilityService) {
        busy = true
        val decor = activity.window.decorView
        val bars = decor.rootWindowInsets
            ?.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        // Buttons can be tapped; a gesture handle leaves nothing to tap.
        val buttons = decor.rootWindowInsets?.getInsets(WindowInsets.Type.tappableElement())?.bottom ?: 0
        val edges = BarFill.Bars(
            bars?.left ?: 0, bars?.top ?: 0, bars?.right ?: 0, bars?.bottom ?: 0, handle = buttons == 0
        )
        decor.postDelayed(restore, GIVE_UP_MS)
        // The hidden frame has to reach the screen before the screenshot:
        // once it is handed to the compositor, give it time to show. Taken
        // a frame or two sooner, the picture still held the launcher (the
        // dock's icons, the clock).
        decor.viewTreeObserver.registerFrameCommitCallback {
            decor.postDelayed({ shoot(service, edges) }, PRESENT_MS)
        }
        decor.alpha = 0f
        decor.invalidate()
        dims = FloatArray(over.size) { over[it].attributes.dimAmount }
        over.forEach {
            it.decorView.alpha = 0f
            it.setDimAmount(0f)
        }
        // Unseen, it takes no taps either: one would open what it can't show.
        untouchable.hold(over + activity.window)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun shoot(service: AccessibilityService, edges: BarFill.Bars) {
        if (!busy) return
        // The focus is asked again: a window that came over in the frames
        // since start() (the shade, a dialog) would be in the kept picture.
        // Shown again, and taken later once the screen is clear.
        if (!activity.hasWindowFocus() && over.isEmpty()) {
            show()
            if (!forced || tries++ < RETRIES) soon()
            return
        }
        val display = activity.display?.displayId ?: Display.DEFAULT_DISPLAY
        service.takeScreenshot(
            display, activity.mainExecutor,
            object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                    show()
                    keep(result, edges)
                }

                override fun onFailure(errorCode: Int) {
                    show()
                    Log.w(TAG, "No screenshot for the backdrop: error $errorCode")
                }
            }
        )
    }

    private fun show() {
        val decor = activity.window.decorView
        decor.removeCallbacks(restore)
        decor.alpha = 1f
        over.forEachIndexed { i, window ->
            window.decorView.alpha = 1f
            dims.getOrNull(i)?.let(window::setDimAmount)
        }
        untouchable.release()
        busy = false
    }

    private val untouchable = TouchHold()

    // The screenshot leaves the graphics memory, loses its bars and shrinks
    // off the main thread; Backdrop takes it back on it.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun keep(result: AccessibilityService.ScreenshotResult, edges: BarFill.Bars) {
        val wallpaper = BackdropStore.wallpaperId(activity)
        val sizes = BackdropStore.sizes(Backdrop.prefs, activity.resources.displayMetrics.density)
        BackdropStore.worker.execute {
            val saved = result.hardwareBuffer.use { buffer ->
                Bitmap.wrapHardwareBuffer(buffer, result.colorSpace)?.let { BackdropStore.shrink(it, edges, wallpaper) }
            } ?: return@execute
            val ready = BackdropStore.blurAll(saved.image, sizes)
            activity.runOnUiThread {
                changed = false
                forced = false
                over = emptyList()
                Backdrop.keep(activity, saved, ready)
                WallpaperNotice.cancel(activity)
                onTaken()
            }
        }
    }

    private companion object {
        const val TAG = "NebulaBackdrop"
        const val SETTLE_MS = 600L
        // The turn's own animation, and the window's focus back after it.
        const val TURN_MS = 1000L
        // A tap (a notification, a settings row): its ripple and the
        // shade's closing are past by then.
        const val NOW_MS = 300L
        // After the hidden frame is handed over, before the screenshot.
        const val PRESENT_MS = 120L
        // Shown again whatever happens to the screenshot.
        const val GIVE_UP_MS = 2000L
        // A picture asked for waits this many settles for a clear window.
        const val RETRIES = 5
    }
}

// The windows that take no touch while the launcher is hidden for the
// screenshot: it can't be seen for those few frames, and a tap then would
// land on an icon nobody saw. The windows held are kept, since a picture
// asked for meanwhile (now) may name other dialogs than the ones hidden.
private class TouchHold {
    private var held: List<Window> = emptyList()

    fun hold(windows: List<Window>) {
        release()
        held = windows
        held.forEach { it.addFlags(NOT_TOUCHABLE) }
    }

    fun release() {
        held.forEach { it.clearFlags(NOT_TOUCHABLE) }
        held = emptyList()
    }

    private companion object {
        const val NOT_TOUCHABLE = android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
    }
}
