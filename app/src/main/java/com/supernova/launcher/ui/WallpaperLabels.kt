package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula (decision of 18 December): labels that sit straight on the
// wallpaper (the home screen's, and the dock's while it draws no background)
// turn dark when the wallpaper supports dark text, as the status bar's icons
// do (WallpaperStatusIcons.darkText: the system's dark-text hint, else the
// wallpaper's colours, else light or dark mode). A label colour the
// person set still wins (LabelStyler), and a label on a panel keeps the
// panel's text. Under a home screen tint dense enough to change what the
// labels stand on, they stay light.
object WallpaperLabels {

    // The light theme's dark text, as a light drawer's labels have it.
    const val DARK = Styles.DARK_TEXT

    // Under dark text the shadow is a faint light one: the usual dark one
    // only blurs dark letters.
    const val DARK_SHADOW = 0x80FFFFFF.toInt()

    // Whether the labels are dark: dark text reads on the wallpaper
    // (WallpaperStatusIcons), and the home screen's tint
    // (an ARGB colour) lets it show through.
    fun dark(wallpaperDarkText: Boolean?, homeTint: Int): Boolean =
        wallpaperDarkText == true && Styles.isSeeThrough((homeTint ushr ALPHA_SHIFT) / OPAQUE)

    // Whether a label, bare (straight on the wallpaper), is dark: the
    // wallpaper's hint as LabelShadow reads it, under the home screen's tint.
    fun on(context: Context, prefs: LauncherPrefs, bare: Boolean): Boolean =
        bare && dark(LabelShadow.lightWallpaper(context), Styles.resolve(context, prefs).of(SurfaceId.HOME).surface)

    // The colour of such a label with none set: light, or DARK.
    fun color(light: Int, dark: Boolean): Int = if (dark) DARK else light

    // What else is drawn bare on the wallpaper in the labels' colour - the
    // page indicator, the swipe-up arrow, an icon's swipe mark, the home
    // list's text: the colour picked for it (`own`, the Label color unless
    // it has its own), else what a bare label is, dark on a pale wallpaper.
    fun ink(context: Context, prefs: LauncherPrefs, own: String = prefs.labelColor): Int =
        LabelStyler.parseColor(
            own, color(context.getColor(com.supernova.launcher.R.color.onWallpaper), on(context, prefs, bare = true))
        )

    // A label on a panel (an ARGB colour) that barely covers the wallpaper
    // stands on the wallpaper: dark by the rule above, unless the panel's
    // style picks its text colour, which wins as a label colour does. The
    // Theme page's preview names its Panels sample this way.
    fun onPanel(text: Int, textPicked: Boolean, wallpaperDarkText: Boolean?, panel: Int): Int =
        if (!textPicked && dark(wallpaperDarkText, panel)) DARK else text

    private const val ALPHA_SHIFT = 24
    private const val OPAQUE = 255f
}
