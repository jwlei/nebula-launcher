package com.supernova.launcher.widget.own

import android.app.Application
import android.os.Handler
import android.os.Looper

// Nebula: moves the Media player widget's bar along while something plays and
// the home screen is in front, which also means the screen is on. A step draws
// nothing: it sends one number (MediaWidgetProvider.step), which Android puts
// into what the widget shows and hands to the home screen again. The next is
// planned only where there is more to come: with the player paused, no such
// widget up, or another app in front, nothing runs.
internal object MediaTicker {

    private const val STEP_MS = 5_000L

    private val main = Handler(Looper.getMainLooper())
    private val tick = Runnable { step() }

    // The application, while the home screen is in front.
    @Volatile
    private var home: Application? = null

    // The bar stood still while the home screen was away: a step at once.
    fun homeShown(app: Application) {
        home = app
        plan(0L)
    }

    fun homeLeft() {
        home = null
        main.removeCallbacks(tick)
    }

    // A Media widget was drawn, so what plays may have changed.
    fun follow() = plan(STEP_MS)

    private fun step() {
        val app = home ?: return
        OwnWidgets.run { if (MediaWidgetProvider.step(app)) plan(STEP_MS) }
    }

    // From any thread; one step waits at most.
    private fun plan(inMs: Long) {
        main.removeCallbacks(tick)
        if (home != null) main.postDelayed(tick, inMs)
    }
}
