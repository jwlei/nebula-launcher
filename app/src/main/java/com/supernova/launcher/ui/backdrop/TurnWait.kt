package com.supernova.launcher.ui.backdrop

import android.app.Activity
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import androidx.annotation.RequiresApi

// Nebula: when the wallpaper's picture (BackdropCapture) is taken after a turn
// of the screen, or a foldable's opening or closing: once the home screen has
// drawn itself as it is now, which takes a slow phone a second or more, and a
// while after that. One taken while Android still turns the screen is dropped
// (ScreenMark), a blink for nothing. As a foldable opens there is less to tell
// by: the wallpaper lies as on the screen before until Android is done, half a
// second after the home screen as a rule, over one on a busy phone, and no app
// is told. So that gets longer. Pure, for tests.
internal class TurnWait {

    private var way: ScreenWay? = null
    // Turned, and the home screen not drawn as it is now yet.
    var awaited = false
        private set
    private var rest = 0L
    private var until = 0L
    private var spare = true

    // As the first window comes up, the screen stands as it is.
    fun begin(now: ScreenWay) {
        if (way == null) way = now
    }

    // It has turned since it was last asked about, told of it or not.
    fun turnedSince(now: ScreenWay): Boolean = now != way

    // least: how long to give it from the home screen's first frame on. A turn
    // that comes while one is waited out still, as an opened foldable's second
    // does, is given no less than that one was.
    fun turned(to: ScreenWay, now: Long, least: Long = TURN_MS) {
        val time = if (way?.sameScreen(to) == false) maxOf(least, FOLD_MS) else least
        rest = if (awaited || now < until) maxOf(rest, time) else time
        way = to
        awaited = true
    }

    // The home screen has drawn itself as it is turned now.
    fun drawn(now: Long) {
        awaited = false
        until = now + rest
    }

    // How long a picture asked for in `delay` waits; null while the turned
    // home screen is awaited: it is asked for once that is there.
    fun delay(delay: Long, now: Long): Long? = if (awaited) null else maxOf(delay, until - now)

    // A picture that had to be dropped is asked for once more, and not again
    // before the next turn or return to the home screen (renew).
    fun again(): Boolean = spare.also { spare = false }

    fun renew() {
        spare = true
    }

    companion object {
        const val TURN_MS = 1500L
        const val FOLD_MS = 2000L
    }
}

// The screen as the phone has it this moment: which one is in use (a foldable's
// two differ in size) and how it is turned. The system knows of a turn before
// the activity is told, and before a screenshot can have it.
internal data class ScreenWay(val width: Int, val height: Int, val rotation: Int) {

    fun sameScreen(other: ScreenWay): Boolean = width == other.width && height == other.height

    companion object {
        @RequiresApi(Build.VERSION_CODES.R)
        fun of(activity: Activity): ScreenWay {
            val id = activity.display?.displayId ?: Display.DEFAULT_DISPLAY
            val display = activity.application.getSystemService(DisplayManager::class.java).getDisplay(id)
            return display?.let { ScreenWay(it.mode.physicalWidth, it.mode.physicalHeight, it.rotation) }
                ?: ScreenWay(0, 0, 0)
        }
    }
}
