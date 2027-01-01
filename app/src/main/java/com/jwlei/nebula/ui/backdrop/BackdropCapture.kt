package com.jwlei.nebula.ui.backdrop

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Window
import android.view.WindowInsets
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.jwlei.nebula.NebulaAccessibilityService
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.HomeWallpaperColors
import com.jwlei.nebula.ui.PillToast

// Nebula: takes the picture of the wallpaper that Backdrop blurs. A launcher
// can't read the wallpaper, so the screen is shot with this activity's window
// hidden for those frames, by the accessibility service or by Android's screen
// capture, as Capture method says (Shutter): the screen blinks once. The
// status bar is hidden with it (CaptureBar). The navigation bar is in the
// screenshot, and the status bar where it didn't go: what they draw is taken
// off the wallpaper again (BarFill). Nothing else may be:
// a screenshot is kept only if the window stayed hidden and the screen stood
// still from the hiding to the keeping (stands), and if it shows the hidden
// window's marks (ScreenMark). Else it is dropped unseen.
//
// auto (the home screen): taken by itself when the picture is missing or
// taken at another screen size, on a home screen with nothing open over it.
// A new wallpaper is not taken by itself where Nebula may post a
// notification: WallpaperNotice asks, and its tap brings the home screen
// back with now(). Settings passes auto = false and takes it only when
// asked (now()), over its own window, which shows the wallpaper. Android's
// screen capture asks the user first, so with it none is taken by itself: the
// home screen brings that question up once for a new wallpaper, and leaves it
// to WallpaperNotice from then on (PictureAge.step).
// One function per step of taking it, and per event that may call for one.
@Suppress("TooManyFunctions")
class BackdropCapture(
    private val activity: ComponentActivity,
    private val homeIsClear: () -> Boolean,
    private val method: () -> CaptureMethod,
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
    // The picture being taken, from the window's hiding until it is shown
    // again: a screenshot that comes back to any other is dropped.
    private var taking: Take? = null
    private var tries = 0
    private val restore = Runnable { drop() }
    private val run = Runnable {
        screenWatch.look()
        capture()
    }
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

    private val screenWatch = ScreenWatch(activity) { soon() }

    // Due, with the drawer open say: taken once the home screen is clear.
    private val clearAgain by lazy {
        ClearWatch(activity.window.decorView, { activity.hasWindowFocus() && homeIsClear() }) { soon() }
    }

    // The window hidden for a picture: the screen as it stood then, and the
    // marks that tell the picture by.
    private class Take(val way: ScreenWay, val mark: ScreenMark)

    private val bar = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) CaptureBar() else null

    // Null where there is no blur to take a picture for (Backdrop.supported).
    private val screen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        ScreenCapture(activity, ready = {
            forced = true
            tries = 0
            soon()
        }, off = ::callOff)
    } else {
        null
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) turn.begin(ScreenWay.of(activity))
        WallpaperManager.getInstance(activity)
            .addOnColorsChangedListener(wallpaperChanged, Handler(Looper.getMainLooper()))
    }

    override fun onDestroy(owner: LifecycleOwner) {
        WallpaperManager.getInstance(activity).removeOnColorsChangedListener(wallpaperChanged)
    }

    // After the way back in has settled: an app's closing animation would
    // be in the picture.
    override fun onResume(owner: LifecycleOwner) {
        if (auto) {
            Backdrop.forgetScreen()
            screenWatch.start()
        }
        // Left before the turned home screen was drawn: awaited anew.
        if (turn.awaited) settle() else soon()
    }

    // Another window may come up in this one's place, a home screen made anew
    // among them: a picture on its way isn't this one's any more.
    override fun onPause(owner: LifecycleOwner) {
        if (taking != null) show()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && screen?.running == true) callOff()
        clearAgain.stop()
        screenWatch.stop()
    }

    // The screen was turned, or a foldable opened or closed, with the home
    // screen in front: no resume follows, and the picture is of the screen as
    // it was. It stands in, filling the screen (PictureFit), until the turn
    // has settled and a new one is taken. Turned back, the one from before is
    // there still. One being taken is off: the window is shown at once.
    fun onTurned() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        Backdrop.turnedTo(activity)
        if (taking != null) show()
        // Its frames are of the screen's size as it was.
        if (screen?.running == true) callOff()
        drops.renew()
        settle()
    }

    // The picture asked for once the turn is over (TurnWait). Out of sight, no
    // frame comes: the turn is found on the way back in (capture).
    private fun settle(least: Long = TurnWait.TURN_MS) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !inFront()) return
        val decor = activity.window.decorView
        decor.removeCallbacks(run)
        turn.turned(ScreenWay.of(activity), SystemClock.uptimeMillis(), least)
        onNextFrame(activity.window) {
            turn.drawn(SystemClock.uptimeMillis())
            soon()
        }
    }

    // Once the window's next frame is handed to the compositor.
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun onNextFrame(window: Window, then: () -> Unit) {
        val decor = window.decorView
        decor.viewTreeObserver.registerFrameCommitCallback { decor.post(then) }
        decor.invalidate()
    }

    // Take the picture as soon as the window is clear, whatever there is,
    // with over (dialogs on this window) hidden as well.
    fun now(over: List<Window> = emptyList()) {
        this.over = over
        forced = true
        tries = 0
        drops.renew()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) screen?.forgetAsk()
        soon(NOW_MS)
    }

    private fun soon(delay: Long = SETTLE_MS) {
        val decor = activity.window.decorView
        decor.removeCallbacks(run)
        turn.delay(delay, SystemClock.uptimeMillis())?.let { decor.postDelayed(run, it) }
    }

    private fun capture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val shutter = (if (needed()) shutter() else null) ?: return
        when {
            // Turned with no word of it yet, or while this one wasn't there:
            // made anew as a foldable opened, say.
            turn.turnedSince(ScreenWay.of(activity)) -> {
                drops.renew()
                settle()
            }
            // The surfaces keep their colour, or the picture of before. One
            // asked for here says so, the last try the home screen's or not.
            drops.reached(BackdropStore.wallpaperId(activity)) -> giveUp()
            taking == null && clear() -> {
                // Of an earlier wallpaper, if one is still waited for.
                if (!forced) screen?.forgetAsk()
                shutter.whenOpen { start(shutter) }
            }
            forced && tries++ < RETRIES -> soon()
            auto && inFront() -> clearAgain.start()
            // Settings never got clear: nothing would ask again.
            forced -> giveUp()
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun needed(): Boolean {
        // The picture's age is read off the one kept on disk: that is read
        // first, off the main thread, and this is asked again once it is.
        return forced ||
            (auto && Backdrop.pictureRead(activity) { soon(0) } && BackdropAge.due(activity, changed, method))
    }

    // Null while there is nothing to take one with: the service is off. The
    // screen capture asks the user first, as needed() has it.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun shutter(): Shutter? = when (method()) {
        CaptureMethod.SERVICE -> NebulaAccessibilityService.service()?.let { ServiceShutter(it, activity) }
        else -> screen
    }

    // The picture asked for isn't coming: declined, or left meanwhile.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun callOff() {
        if (taking != null) show()
        screen?.stop()
        forced = false
        over = emptyList()
    }

    // No picture is coming, and whoever asked for it is told: at once, or out of
    // sight on the way back in (capture, by onResume).
    @RequiresApi(Build.VERSION_CODES.R)
    private fun giveUp() {
        if (forced && !inFront()) {
            screen?.stop()
            return
        }
        if (forced) PillToast.makeText(activity, R.string.wallpaper_capture_failed, Toast.LENGTH_LONG).show()
        callOff()
    }

    private fun inFront(): Boolean = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    // In front with nothing over it. Settings has its focus in a dialog while
    // the Style sheet asks. Never beside another app (split screen, a window of
    // its own): the screenshot is of the whole screen, that app included, and
    // the marks are in this window alone.
    private fun clear(): Boolean =
        inFront() && !activity.isInMultiWindowMode &&
            (activity.hasWindowFocus() || over.isNotEmpty()) && homeIsClear()

    // Whether a screenshot asked for by this take, or one just come back, can
    // be of the wallpaper alone: the window is hidden for it still, nothing
    // came over it, and the screen stands as it did.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun stands(take: Take): Boolean = taking === take && clear() && ScreenWay.of(activity) == take.way

    // A picture not to be trusted, or that never came: the window is shown, and
    // another asked for, with more time for the screen to settle, unless too
    // many have gone that way (DropLimit). One asked for is off then, and the
    // user told: a screen dimmer's tint over the marks fails every one, and
    // nothing else says why no picture comes.
    private fun drop() {
        show()
        val wallpaper = BackdropStore.wallpaperId(activity)
        drops.drop(wallpaper)
        if (drops.reached(wallpaper) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            giveUp()
        } else {
            settle(AGAIN_MS)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun start(shutter: Shutter) {
        val decor = activity.window.decorView
        val mark = ScreenMark.random()
        val take = Take(ScreenWay.of(activity), mark).also { taking = it }
        decor.postDelayed(restore, GIVE_UP_MS)
        // The hidden frame has to reach the screen before the screenshot:
        // once it is handed to the compositor, give it time to show. Taken
        // a frame or two sooner, the picture still held the launcher (the
        // dock's icons, the clock).
        bar?.hide(over.lastOrNull() ?: activity.window) {
            onNextFrame(activity.window) {
                decor.postDelayed({ shoot(shutter, take) }, PRESENT_MS)
            }
        }
        mark.hide(decor)
        dims = FloatArray(over.size) { over[it].attributes.dimAmount }
        over.forEach {
            it.decorView.alpha = 0f
            it.setDimAmount(0f)
        }
        // Unseen, it takes no taps either: one would open what it can't show.
        untouchable.hold(over + activity.window)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun shoot(shutter: Shutter, take: Take) {
        if (taking !== take) return
        // A window that came over in the frames since start() (the shade, a
        // dialog) would be in the kept picture. Shown again, and taken later
        // once the screen is clear.
        if (!stands(take)) return drop()
        val edges = edges()
        shutter.shoot { shot ->
            if (shot != null && stands(take)) {
                show()
                keep(shot, take, edges)
            } else {
                shot?.close()
                if (taking === take) drop()
            }
        }
    }

    // The bars that are in the picture.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun edges(): BarFill.Bars {
        val decor = activity.window.decorView
        val bars = decor.rootWindowInsets
            ?.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        // Buttons can be tapped; a gesture handle leaves nothing to tap.
        val buttons = decor.rootWindowInsets?.getInsets(WindowInsets.Type.tappableElement())?.bottom ?: 0
        // With the bar gone, the camera's room is left: wallpaper alone.
        val top = if (CaptureBar.isShown(decor)) bars?.top ?: 0 else 0
        return BarFill.Bars(bars?.left ?: 0, top, bars?.right ?: 0, bars?.bottom ?: 0, handle = buttons == 0)
    }

    private fun show() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) bar?.show()
        val decor = activity.window.decorView
        decor.removeCallbacks(restore)
        taking?.mark?.show(decor)
        over.forEachIndexed { i, window ->
            window.decorView.alpha = 1f
            dims.getOrNull(i)?.let(window::setDimAmount)
        }
        untouchable.release()
        taking = null
    }

    private val untouchable = TouchHold()

    // The screenshot leaves the graphics memory, loses its bars and shrinks
    // off the main thread; Backdrop takes it back on it.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun keep(shot: Shot, take: Take, edges: BarFill.Bars) {
        val wallpaper = BackdropStore.wallpaperId(activity)
        val sizes = BackdropStore.sizes(Backdrop.prefs, activity.resources.displayMetrics.density)
        BackdropStore.worker.execute {
            val saved = shot.use { it.bitmap()?.let { BackdropStore.shrink(it, edges, wallpaper, take.mark) } }
            // A good one: Android's screen capture needn't go on for the blurs.
            if (saved != null) activity.runOnUiThread { if (screen?.running == true) callOff() }
            val ready = saved?.let { BackdropStore.blurAll(it.image, sizes) }.orEmpty()
            activity.runOnUiThread {
                // Of a turn, or turned since: of the screen as it was.
                if (saved == null || ScreenWay.of(activity) != take.way) return@runOnUiThread drop()
                drops.renew()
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
        const val SETTLE_MS = 600L
        // After a picture that had to be dropped.
        const val AGAIN_MS = 3000L
        // One for the app: the home screen may be made anew in a turn.
        val turn = TurnWait()
        // And one for the app: Settings may be asked for the same picture.
        val drops = DropLimit()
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
