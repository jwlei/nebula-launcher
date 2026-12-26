package com.supernova.launcher.ui.backdrop

import android.app.Activity
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi

// Nebula: hears of the screen turning under a home screen that stays upright:
// back from an app on its side, it is drawn while the phone still lies that
// way, and no configuration change tells of the turn, as its own size is the
// same all along. The blur kept the screen's size from that moment, and drew
// the wallpaper's picture blown up (Backdrop.checkScreen). The size may follow
// a little after the word of it, so `turned` asks for one more look.
internal class ScreenWatch(private val activity: Activity, private val turned: () -> Unit) :
    DisplayManager.DisplayListener {

    private val displays get() = activity.getSystemService(DisplayManager::class.java)
    private var way: ScreenWay? = null

    fun start() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        way = ScreenWay.of(activity)
        displays.registerDisplayListener(this, Handler(Looper.getMainLooper()))
    }

    fun stop() = displays.unregisterDisplayListener(this)

    fun look() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Backdrop.checkScreen(activity)
    }

    override fun onDisplayAdded(displayId: Int) = Unit

    override fun onDisplayRemoved(displayId: Int) = Unit

    // Told of more than turns: a refresh rate that changes, say.
    @RequiresApi(Build.VERSION_CODES.R)
    override fun onDisplayChanged(displayId: Int) {
        val now = ScreenWay.of(activity)
        if (now == way) return
        way = now
        look()
        turned()
    }
}
