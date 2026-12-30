package com.jwlei.nebula.ui

import android.animation.ValueAnimator
import android.view.View
import androidx.core.animation.doOnEnd
import androidx.core.view.isVisible
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.math.roundToInt

// Nebula: the home screen behind the floating search window, darkened and
// blurred as the Search page's Behind the search window says (SearchBehind).
// shade: the black view between the two, which is there with no darkness of
// its own too: a tap on it closes search. views, wallpaper: the two blurs,
// as the expanded dock has them (DockFoldMotion).
class SearchBackdrop(
    private val shade: View,
    private val views: SharedBlur<View>.Source,
    private val wallpaper: WindowBlur.Source
) {
    private var at = 0f
    private var radiusPx = 0f
    private var running: ValueAnimator? = null

    // ms: 0 to be there at once.
    fun show(prefs: LauncherPrefs, ms: Long) {
        restyle(prefs)
        shade.isVisible = true
        run(1f, ms) {}
    }

    fun hide(ms: Long) = run(0f, if (shade.isVisible) ms else 0L) { shade.isVisible = false }

    // The amounts alone, where it is.
    private fun restyle(prefs: LauncherPrefs) {
        shade.setBackgroundColor(FolderBehind.shade(SearchBehind.dim(prefs)))
        val blur = SearchBehind.blur(prefs)
        wallpaper.setStrength(HomeBehind.windowStrength(blur))
        radiusPx = shade.dp(HomeBehind.viewRadiusDp(blur))
        place(at)
    }

    private fun run(to: Float, ms: Long, arrived: () -> Unit) {
        running.also { running = null }?.cancel()
        if (ms <= 0L) {
            place(to)
            arrived()
            return
        }
        running = ValueAnimator.ofFloat(at, to).apply {
            duration = ms
            interpolator = Motion.OUT
            addUpdateListener { place(it.animatedValue as Float) }
            doOnEnd {
                if (running === it) {
                    running = null
                    arrived()
                }
            }
            start()
        }
    }

    private fun place(part: Float) {
        at = part
        shade.alpha = part
        views.radius = (part * radiusPx).roundToInt()
        wallpaper.setProgress(part)
    }
}
