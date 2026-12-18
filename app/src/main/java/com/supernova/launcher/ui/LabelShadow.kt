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
    const val DEFAULT_STRENGTH = 50
    const val MAX_STRENGTH = 100

    // The wallpaper's lightness, read once per wallpaper: every label bind
    // asks, and the system read is a binder call. A new announcement
    // (WallpaperStatusIcons.announced) makes it read again.
    @Volatile
    private var lightFor: Any? = null
    @Volatile
    private var light: Boolean? = null

    // The colour and strength picked for every text shadow (Labels page):
    // followed from the settings as they change, for the places that draw
    // one without the prefs at hand.
    class Look(val color: Int?, val strength: Int)

    @Volatile
    var look = Look(null, DEFAULT_STRENGTH)
        private set
    private var followed: Pair<String, Int>? = null

    fun follow(prefs: com.supernova.launcher.data.LauncherPrefs) {
        val key = prefs.labelShadowColor to prefs.labelShadowStrength
        if (key == followed) return
        followed = key
        look = lookOf(prefs.labelShadowColor, prefs.labelShadowStrength)
    }

    internal fun lookOf(color: String, strength: Int) =
        Look(com.supernova.launcher.ui.theme.HexColor.parse(color), strength.coerceIn(0, MAX_STRENGTH))

    // A shadow under a text: the place's own size and colour, as strong as
    // picked and in the colour picked, if one is. None at strength 0. fade:
    // how much of it shows, for a text drawn see-through (a Clock's opacity),
    // since a shadow's own alpha does not follow the text's.
    fun layer(view: TextView, radius: Float, drop: Float, color: Int, fade: Float = 1f) {
        val now = look
        val size = radius(radius, now.strength)
        if (size <= 0f) {
            view.setShadowLayer(0f, 0f, 0f, 0)
        } else {
            view.setShadowLayer(size, 0f, drop, faded(now.color ?: color, fade))
        }
    }

    // Twice the place's own radius at full strength, its own at 50.
    fun radius(own: Float, strength: Int): Float = own * strength / DEFAULT_STRENGTH

    // The colour with its alpha taken down to fade (0-1) of itself.
    fun faded(color: Int, fade: Float): Int =
        (((color ushr ALPHA_SHIFT) * fade.coerceIn(0f, 1f)).toInt() shl ALPHA_SHIFT) or (color and RGB)

    private const val ALPHA_SHIFT = 24
    private const val RGB = 0x00FFFFFF

    // darkOnWallpaper: the label is dark for its wallpaper (WallpaperLabels),
    // and a shadow, if it has one, is light.
    fun apply(
        view: TextView,
        override: Boolean?,
        pref: Boolean,
        onWallpaper: Boolean,
        darkOnWallpaper: Boolean = false
    ) {
        val lightText = ColorUtils.calculateLuminance(view.currentTextColor) > LIGHT_TEXT
        if (shows(override, pref, onWallpaper, lightText) { lightWallpaper(view.context) }) {
            layer(view, view.dp(RADIUS_DP), view.dp(DROP_DP), shadowColor(darkOnWallpaper))
        } else {
            view.setShadowLayer(0f, 0f, 0f, 0)
        }
    }

    // Nebula: light under labels dark for their wallpaper, else the usual dark one.
    internal fun shadowColor(darkOnWallpaper: Boolean): Int =
        if (darkOnWallpaper) WallpaperLabels.DARK_SHADOW else COLOR

    // The per-surface override, else the pref, else automatic: light text
    // on a light wallpaper. The wallpaper is read only when it can matter.
    internal fun shows(
        override: Boolean?,
        pref: Boolean,
        onWallpaper: Boolean,
        lightText: Boolean,
        lightWallpaper: () -> Boolean
    ): Boolean = override ?: (pref || (onWallpaper && lightText && lightWallpaper()))

    // Nebula: also whether labels on it turn dark (WallpaperLabels).
    // Read again for new colours, a new backdrop picture or a mode change
    // (with no colours known, light or dark mode decides).
    internal fun lightWallpaper(context: Context): Boolean {
        val key = listOf(
            WallpaperStatusIcons.announced,
            com.supernova.launcher.ui.backdrop.Backdrop.raw,
            context.resources.configuration.uiMode
        )
        val cached = light
        if (cached != null && key == lightFor) return cached
        // Dark status icons are what the system picks for a light wallpaper.
        val read = WallpaperStatusIcons.darkIcons(context)
        light = read
        lightFor = key
        return read
    }
}
