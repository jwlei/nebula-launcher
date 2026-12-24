package com.supernova.launcher

import android.app.WallpaperColors
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.SurfaceHolder

// Nebula: live wallpapers to try the home screen over, in a debug build
// only. A band moves down the screen, so what follows the wallpaper shows
// beside what is a still picture of it (the blur of the dock, the search
// bar, a widget), and the colours are reported every REPORT_MS while it
// shows, as a real one reports its own.
//
// Steady reports the same colours each time (Supernova #500). Shifting goes
// from dusk to night and back every SHIFT_MS, as a wallpaper that follows
// the day does, only sooner.
//
// Android asks before it sets one, so the shell opens its preview and the
// Set wallpaper button there is tapped:
//   adb shell am start -a android.service.wallpaper.CHANGE_LIVE_WALLPAPER
//     --ecn android.service.wallpaper.extra.LIVE_WALLPAPER_COMPONENT
//     com.jwlei.nebula.debug/com.supernova.launcher.SteadyTestWallpaper
abstract class TestLiveWallpaper(private val shifting: Boolean) : WallpaperService() {

    override fun onCreateEngine(): Engine = Playing()

    private inner class Playing : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val paint = Paint()
        private val frame = Runnable(::play)
        private var night = false
        private var shifted = SystemClock.uptimeMillis()
        private var reported = 0L

        override fun onVisibilityChanged(visible: Boolean) {
            handler.removeCallbacks(frame)
            if (visible) play()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            handler.removeCallbacks(frame)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            handler.removeCallbacks(frame)
            super.onDestroy()
        }

        override fun onComputeColors(): WallpaperColors = WallpaperColors(Color.valueOf(ground()), null, null)

        private fun ground(): Int = if (night) NIGHT else DUSK

        private fun play() {
            val now = SystemClock.uptimeMillis()
            if (shifting && now - shifted >= SHIFT_MS) {
                night = !night
                shifted = now
            }
            draw(now)
            if (now - reported >= REPORT_MS) {
                reported = now
                Log.d(TAG, "Reports " + if (night) "night" else "dusk")
                notifyColorsChanged()
            }
            handler.postDelayed(frame, FRAME_MS)
        }

        // Nothing to draw on before the surface is there, or once it is gone.
        private fun draw(now: Long) {
            val holder = surfaceHolder
            val canvas = runCatching { holder.lockCanvas() }.getOrNull() ?: return
            try {
                canvas.drawColor(ground())
                val top = (now % SWEEP_MS) / SWEEP_MS.toFloat() * canvas.height
                paint.color = BAND
                canvas.drawRect(0f, top, canvas.width.toFloat(), top + canvas.height * BAND_SHARE, paint)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }

    private companion object {
        const val TAG = "TestLiveWallpaper"
        const val DUSK = 0xFF7A5C8E.toInt()
        const val NIGHT = 0xFF10142A.toInt()
        const val BAND = 0xFFFFB86B.toInt()
        // The band's height, as a share of the screen's.
        const val BAND_SHARE = 0.12f
        // Down the whole screen in this long.
        const val SWEEP_MS = 8_000L
        const val FRAME_MS = 33L
        // Android passes on one report a second at most.
        const val REPORT_MS = 2_000L
        const val SHIFT_MS = 15_000L
    }
}

class SteadyTestWallpaper : TestLiveWallpaper(shifting = false)

class ShiftingTestWallpaper : TestLiveWallpaper(shifting = true)
