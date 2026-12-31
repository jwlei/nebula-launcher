package com.jwlei.nebula.ui.backdrop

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

    internal fun of(context: Context): PictureAge {
        val saved = Backdrop.saved(context) ?: return PictureAge(taken = false)
        return PictureAge(
            taken = true,
            fits = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || covers(saved, screen(context)),
            earlier = outdated(context),
            oldFill = saved.barFill != BackdropStore.BAR_FILL
        )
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

    // Whether the home screen should go about a picture by itself: blur is on
    // and the picture calls for it (PictureAge.step), or for the new-wallpaper
    // notification, which can't be posted. The screen capture has asked about
    // that wallpaper by then, and doesn't again: Settings' warning is left.
    fun due(context: Context, changed: Boolean, method: () -> CaptureMethod): Boolean =
        Backdrop.wanted() && method().let { by ->
            val prompted = BackdropStore.promptedFor(context) == BackdropStore.wallpaperId(context)
            when (of(context).step(by, changed, prompted)) {
                PictureAge.Step.NONE -> false
                PictureAge.Step.NOTICE -> !WallpaperNotice.post(context) && by == CaptureMethod.SERVICE
                PictureAge.Step.PROMPT, PictureAge.Step.TAKE -> true
            }
        }
}
