package com.supernova.launcher.ui

import android.content.Context
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.AccentTheme
import com.supernova.launcher.ui.theme.ContrastRatio

// Nebula: what the drag grid and the resize frame are drawn in, straight on
// the wallpaper: their neutral marks light where the home screen's labels are
// light and dark where those are dark, each over a wider casing of the other,
// which stands for it on the part of a wallpaper it is lost on. The colours
// that mean something stay, darkened with dark marks as far as they need.
internal data class GridInk(
    val mark: Int,
    val casing: Int,
    val accent: Int,
    val even: Int = EVEN,
    val refused: Int = REFUSED
) {

    fun mark(alpha: Int): Int = ColorUtils.setAlphaComponent(mark, alpha)

    fun casing(alpha: Int): Int = ColorUtils.setAlphaComponent(casing, alpha)

    companion object {
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val BLACK = 0xFF000000.toInt()
        private const val EVEN = 0xFF7DDC9A.toInt()
        private const val REFUSED = 0xFFFF6B5E.toInt()

        // A pale wallpaper to read a colour on, and how it is darkened for it.
        private const val PALE = 0xFFF2F2F2.toInt()
        private const val STEPS = 20

        val LIGHT = GridInk(WHITE, BLACK, WHITE)

        fun on(context: Context, prefs: LauncherPrefs): GridInk =
            of(WallpaperLabels.ink(context, prefs), AccentTheme.color(context, prefs))

        // label: the colour of the labels on the wallpaper, whoever chose it.
        fun of(label: Int, accent: Int): GridInk =
            if (ContrastRatio.isLight(label)) {
                LIGHT.copy(accent = accent)
            } else {
                GridInk(WallpaperLabels.DARK, WHITE, onPale(accent), onPale(EVEN), onPale(REFUSED))
            }

        // The colour, only as much darker as it takes to be made out there.
        private fun onPale(color: Int): Int =
            (0..STEPS).map { ContrastRatio.mix(color, BLACK, it / STEPS.toFloat()) }
                .first { ContrastRatio.of(it, PALE) >= ContrastRatio.TEXT_MIN }
    }
}
