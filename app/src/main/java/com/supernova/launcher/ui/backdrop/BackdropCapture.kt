package com.supernova.launcher.ui.backdrop

import android.accessibilityservice.AccessibilityService
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.supernova.launcher.SupernovaAccessibilityService

// Nebula: takes the picture of the wallpaper that Backdrop blurs. A launcher
// can't read the wallpaper, so the accessibility service screenshots the
// screen with the launcher's own window hidden for those frames: the screen
// blinks once. That happens only when a blur is on and the picture is
// missing or old: after the wallpaper changes or the screen turns, and only
// on a home screen with nothing open over it.
class BackdropCapture(
    private val activity: ComponentActivity,
    private val homeIsClear: () -> Boolean
) : DefaultLifecycleObserver {

    private var stale = false
    private var busy = false
    private val restore = Runnable { show() }
    private val run = Runnable { if (Backdrop.wanted()) capture() }
    private val wallpaperChanged = WallpaperManager.OnColorsChangedListener { _, which ->
        if (which and WallpaperManager.FLAG_SYSTEM != 0) {
            stale = true
            soon()
        }
    }

    init {
        activity.lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        WallpaperManager.getInstance(activity)
            .addOnColorsChangedListener(wallpaperChanged, Handler(Looper.getMainLooper()))
    }

    override fun onDestroy(owner: LifecycleOwner) {
        WallpaperManager.getInstance(activity).removeOnColorsChangedListener(wallpaperChanged)
    }

    // After the way back in has settled: an app's closing animation would
    // be in the picture.
    override fun onResume(owner: LifecycleOwner) = soon()

    private fun soon() {
        val decor = activity.window.decorView
        decor.removeCallbacks(run)
        decor.postDelayed(run, SETTLE_MS)
    }

    private fun capture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val needed = stale || Backdrop.stale(activity)
        val service = SupernovaAccessibilityService.service()
        if (service != null && needed && ready()) start(service)
    }

    private fun ready(): Boolean =
        !busy && activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            activity.hasWindowFocus() && homeIsClear()

    @RequiresApi(Build.VERSION_CODES.R)
    private fun start(service: AccessibilityService) {
        busy = true
        val decor = activity.window.decorView
        decor.alpha = 0f
        decor.postDelayed(restore, GIVE_UP_MS)
        // One frame draws the launcher hidden, the next has it on screen.
        Choreographer.getInstance().postFrameCallback {
            Choreographer.getInstance().postFrameCallback { shoot(service) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun shoot(service: AccessibilityService) {
        val display = activity.display?.displayId ?: Display.DEFAULT_DISPLAY
        service.takeScreenshot(
            display, activity.mainExecutor,
            object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                    show()
                    keep(result)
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
        busy = false
    }

    // The screenshot leaves the graphics memory and shrinks off the main
    // thread; Backdrop takes it back on it.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun keep(result: AccessibilityService.ScreenshotResult) {
        BackdropStore.worker.execute {
            val saved = result.hardwareBuffer.use { buffer ->
                Bitmap.wrapHardwareBuffer(buffer, result.colorSpace)?.let(BackdropStore::shrink)
            } ?: return@execute
            activity.runOnUiThread {
                stale = false
                Backdrop.keep(activity, saved)
            }
        }

    }

    private companion object {
        const val TAG = "NebulaBackdrop"
        const val SETTLE_MS = 600L
        // Shown again whatever happens to the screenshot.
        const val GIVE_UP_MS = 1500L
    }
}
