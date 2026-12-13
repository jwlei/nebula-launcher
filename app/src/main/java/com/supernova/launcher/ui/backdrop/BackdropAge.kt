package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.os.Build
import android.view.WindowManager

// Nebula: whether Backdrop's picture still fits: the screen it covers, and
// the wallpaper on it. BackdropCapture asks before taking one by itself,
// Settings before saying the blur needs a new one.
object BackdropAge {

    // True when there is no capture for the screen as it is now: none yet,
    // or one taken at another size (turned sideways, another display).
    fun missing(context: Context): Boolean {
        val saved = Backdrop.saved(context) ?: return true
        val bounds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        } else {
            null
        }
        return bounds != null && (bounds.width() != saved.screenWidth || bounds.height() != saved.screenHeight)
    }

    // True when the capture is of an earlier wallpaper: set since, even
    // while Nebula wasn't running. False when the phone won't say.
    fun outdated(context: Context): Boolean {
        val taken = Backdrop.saved(context)?.wallpaperId ?: BackdropStore.NO_ID
        val now = BackdropStore.wallpaperId(context)
        return taken != BackdropStore.NO_ID && now != BackdropStore.NO_ID && taken != now
    }

    private fun oldFill(context: Context): Boolean =
        Backdrop.saved(context)?.barFill != BackdropStore.BAR_FILL

    // Whether the home screen should take a picture by itself: blur is on
    // and there is none for this screen, or one with its bars painted over
    // the earlier way (BarFill), or it is of an earlier wallpaper
    // (changed: since the home screen came up) and the new-wallpaper
    // notification can't ask instead.
    fun due(context: Context, changed: Boolean): Boolean =
        Backdrop.wanted() &&
            (missing(context) || oldFill(context) || ((changed || outdated(context)) && !WallpaperNotice.post(context)))
}
