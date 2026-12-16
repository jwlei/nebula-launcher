package com.supernova.launcher.ui

import android.content.Context
import android.widget.TextView
import androidx.core.graphics.ColorUtils

// Nebula: the icon label's drop shadow. Sized in dp, so it reads the same on
// every screen density (3px was about 1dp on a modern phone, invisible).
//
// Label shadow is a plain on/off pref, off out of the box, with no "unset"
// state to tell a user who never touched it from one who turned it off. So
// "off" means "not forced": light labels drawn straight on a light wallpaper
// still get the shadow, since without it they cannot be read at all. "On"
// always draws it, and a per-surface override (Labels page) is the user's
// explicit choice either way, so it wins over the automatic one.
object LabelShadow {

    private const val RADIUS_DP = 3f
    private const val DROP_DP = 1f
    private const val COLOR = 0xB3000000.toInt()
    // Text above this luminance is light; it is the shadow's only use.
    private const val LIGHT_TEXT = 0.5

    // The wallpaper's lightness, read once per wallpaper: every label bind
    // asks, and the system read is a binder call. A new announcement
    // (WallpaperStatusIcons.announced) makes it read again.
    @Volatile
    private var lightFor: Any? = null
    @Volatile
    private var light: Boolean? = null

    fun apply(view: TextView, override: Boolean?, pref: Boolean, onWallpaper: Boolean) {
        val lightText = ColorUtils.calculateLuminance(view.currentTextColor) > LIGHT_TEXT
        if (shows(override, pref, onWallpaper, lightText) { lightWallpaper(view.context) }) {
            view.setShadowLayer(view.dp(RADIUS_DP), 0f, view.dp(DROP_DP), COLOR)
        } else {
            view.setShadowLayer(0f, 0f, 0f, 0)
        }
    }

    // The per-surface override, else the pref, else automatic: light text
    // on a light wallpaper. The wallpaper is read only when it can matter.
    internal fun shows(
        override: Boolean?,
        pref: Boolean,
        onWallpaper: Boolean,
        lightText: Boolean,
        lightWallpaper: () -> Boolean
    ): Boolean = override ?: (pref || (onWallpaper && lightText && lightWallpaper()))

    private fun lightWallpaper(context: Context): Boolean {
        val key = WallpaperStatusIcons.announced
        val cached = light
        if (cached != null && key === lightFor) return cached
        // Dark status icons are what the system picks for a light wallpaper.
        val read = WallpaperStatusIcons.darkIcons(context) ?: false
        light = read
        lightFor = key
        return read
    }
}
