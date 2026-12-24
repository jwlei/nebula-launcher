package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.os.Build
import android.util.Size
import android.view.WindowManager
import androidx.annotation.RequiresApi

// Nebula: whether Backdrop's picture still fits: the screen it covers, and
// the wallpaper on it. BackdropCapture asks before taking one by itself,
// Settings before saying the blur needs a new one, and Desktop previews
// before showing it (PreviewWallpaper).
object BackdropAge {

    // True when there is no capture for the screen as it is now: none yet,
    // or one taken at another size (turned sideways, another display).
    fun missing(context: Context): Boolean {
        val saved = Backdrop.saved(context) ?: return true
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !covers(saved, screen(context))
    }

    // True when the capture is of an earlier wallpaper: set since, even
    // while Nebula wasn't running. False when the phone won't say.
    fun outdated(context: Context): Boolean {
        val taken = Backdrop.saved(context)?.wallpaperId ?: BackdropStore.NO_ID
        return !sameWallpaper(taken, BackdropStore.wallpaperId(context))
    }

    // The whole screen, as it is turned now.
    @RequiresApi(Build.VERSION_CODES.R)
    fun screen(context: Context): Size =
        context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            .let { Size(it.width(), it.height()) }

    fun covers(saved: BackdropStore.Saved, screen: Size): Boolean =
        saved.screenWidth == screen.width && saved.screenHeight == screen.height

    // Two pictures of one wallpaper, known by its id, on screens of two sizes.
    fun otherTurn(one: BackdropStore.Saved, two: BackdropStore.Saved): Boolean =
        one.wallpaperId != BackdropStore.NO_ID && one.wallpaperId == two.wallpaperId &&
            (one.screenWidth != two.screenWidth || one.screenHeight != two.screenHeight)

    // By the wallpapers' ids. Where the phone won't say, it is taken to be.
    fun sameWallpaper(taken: Int, now: Int): Boolean =
        taken == BackdropStore.NO_ID || now == BackdropStore.NO_ID || taken == now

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
