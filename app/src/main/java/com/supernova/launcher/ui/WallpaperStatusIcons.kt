package com.supernova.launcher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStore
import com.supernova.launcher.ui.theme.ContrastRatio
import com.supernova.launcher.ui.theme.ThemedColors

// Nebula: whether dark text and dark icons read on the home wallpaper. One
// rule for the status and navigation bar icons ("Match wallpaper",
// SystemBarIcons) and the labels straight on the wallpaper (WallpaperLabels,
// LabelShadow): never where the system hints at a dark theme alone; else by the
// lightness of Nebula's own copy of the wallpaper (the blur's backdrop), or of
// the system's main colours; with neither to read, by the system's dark-text
// hint (WallpaperColors.HINT_SUPPORTS_DARK_TEXT; hidden API before Android 12,
// read by reflection); else by light or dark mode. The hint alone is not enough:
// it can ask for dark text on a dark wallpaper (#741), and some pale wallpapers
// get none (seen on Android 17: hints 4, "from a bitmap" alone).
object WallpaperStatusIcons {
    // Android's WallpaperColors.HINT_SUPPORTS_DARK_TEXT and
    // HINT_SUPPORTS_DARK_THEME, public from API 31.
    private const val HINT_SUPPORTS_DARK_TEXT = 1
    private const val HINT_SUPPORTS_DARK_THEME = 2
    private const val HINTS = HINT_SUPPORTS_DARK_TEXT or HINT_SUPPORTS_DARK_THEME

    // The colours the system last announced for the home wallpaper
    // (LauncherActivity's colours listener). A read can come back empty
    // where the announcement carried them (#502), so it stands in for one.
    @Volatile
    var announced: WallpaperColors? = null
        private set

    // Null too: a wallpaper without colours must not inherit the previous
    // one's dark-text hint.
    fun announce(colors: WallpaperColors?) {
        announced = colors
    }

    // underShade: the same for the status bar's icons with the screen's top
    // edge darkened (EdgeShade.underTop).
    data class Reading(val darkText: Boolean, val underShade: Boolean)

    fun read(context: Context): Reading {
        val colors = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull() ?: announced
        val main = colors?.let { listOfNotNull(it.primaryColor, it.secondaryColor, it.tertiaryColor) }
            ?.map { it.toArgb() }.orEmpty()
        return reading(colors?.let(::hints), main, picture(context), ThemedColors.isNight(context))
    }

    // Of a wallpaper nothing is known about, the shade is: light icons on it.
    internal fun reading(hints: Int?, main: List<Int>, picture: Int?, night: Boolean): Reading {
        val seen = picture != null || main.isNotEmpty()
        val shaded = seen && darkText(hints, main.map(EdgeShade::underTop), picture?.let(EdgeShade::underTop), night)
        return Reading(darkText(hints, main, picture, night), shaded)
    }

    // hints: the system's colour hints, null when it gave no colours; ones that
    // say neither dark text nor dark theme are no hint. picture: the mean colour
    // of Nebula's copy of the wallpaper. The main colours go by their mean
    // lightness, not the first alone: the system puts the most striking first,
    // the orange sun on a pale peach wallpaper.
    fun darkText(hints: Int?, main: List<Int>, picture: Int?, night: Boolean): Boolean {
        val known = hints?.takeIf { it and HINTS != 0 }?.let(::darkIconsForHints)
        val lightness = picture?.let(ContrastRatio::luminance)
            ?: main.takeIf { it.isNotEmpty() }?.let { colors -> colors.sumOf(ContrastRatio::luminance) / colors.size }
        if (known == false) return false
        return lightness?.let { it > EVEN } ?: known ?: !night
    }

    // The lightness at which black and white stand equally far from a
    // colour (WCAG): above it dark text reads better. A wallpaper's mean
    // is judged by it, not by 0.5: the peach wallpaper's 0.49 is a light
    // one, and white on it stood at 1.4:1.
    private const val EVEN = 0.179

    private fun hints(colors: WallpaperColors): Int? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) colors.colorHints else hiddenHints(colors)

    private fun hiddenHints(colors: WallpaperColors): Int? = runCatching {
        WallpaperColors::class.java.getMethod("getColorHints").invoke(colors) as Int
    }.getOrNull()

    // The mean colour of the backdrop's picture, only while it shows the
    // wallpaper that is set now; null when there is none in memory.
    private fun picture(context: Context): Int? {
        val saved = Backdrop.raw ?: return null
        val now = BackdropStore.wallpaperId(context)
        return if (now != BackdropStore.NO_ID && now == saved.wallpaperId) PictureColor.mean(saved.image) else null
    }

    fun darkIconsForHints(hints: Int): Boolean = hints and HINT_SUPPORTS_DARK_TEXT != 0

    // A light main colour wants dark icons.
    fun darkIconsForColor(argb: Int): Boolean = ContrastRatio.luminance(argb) > DARK_TEXT_LUMINANCE

    private const val DARK_TEXT_LUMINANCE = 0.5
}
