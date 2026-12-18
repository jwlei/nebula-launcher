package com.supernova.launcher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStore
import com.supernova.launcher.ui.theme.ContrastRatio

// Nebula: whether dark text and dark icons read on the home wallpaper. One
// rule for the status and navigation bar icons ("Match wallpaper",
// SystemBarIcons) and the labels straight on the wallpaper (WallpaperLabels,
// LabelShadow): the system's dark-text hint when it gives one
// (WallpaperColors.HINT_SUPPORTS_DARK_TEXT, the hint the system's own
// launchers theme by; hidden API before Android 12, read by reflection);
// else the lightness of the wallpaper itself: Nebula's own copy of the
// picture (the blur's backdrop) when it has one, else the system's main
// colours; else, when nothing is known, light or dark mode. A pale
// wallpaper the system gives no hint for (seen on Android 17: hints 4, "from
// a bitmap" alone) used to get white icons and labels.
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

    fun darkIcons(context: Context): Boolean {
        val colors = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull() ?: announced
        val main = colors?.let { listOfNotNull(it.primaryColor, it.secondaryColor, it.tertiaryColor) }
            ?.map { it.toArgb() }.orEmpty()
        return darkText(colors?.let(::hints), main, picture(context), isNight(context))
    }

    // The rule. hints: the system's colour hints (null when it gave no
    // colours); main: its main colours, in its order; picture: the mean
    // colour of Nebula's copy of the wallpaper; night: dark mode. Hints that
    // say neither dark text nor dark theme are no hint. The main colours go
    // by their mean lightness, not the first alone: the system puts the most
    // striking first, the orange sun on a pale peach wallpaper.
    fun darkText(hints: Int?, main: List<Int>, picture: Int?, night: Boolean): Boolean {
        val known = hints?.takeIf { it and HINTS != 0 }?.let(::darkIconsForHints)
        val lightness = picture?.let(ContrastRatio::luminance)
            ?: main.takeIf { it.isNotEmpty() }?.let { colors -> colors.sumOf(ContrastRatio::luminance) / colors.size }
        return known ?: lightness?.let { it > EVEN } ?: !night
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

    private fun isNight(context: Context): Boolean =
        context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    fun darkIconsForHints(hints: Int): Boolean = hints and HINT_SUPPORTS_DARK_TEXT != 0

    // A light main colour wants dark icons.
    fun darkIconsForColor(argb: Int): Boolean = ContrastRatio.luminance(argb) > DARK_TEXT_LUMINANCE

    private const val DARK_TEXT_LUMINANCE = 0.5
}
