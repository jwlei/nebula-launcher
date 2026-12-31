package com.jwlei.nebula.ui

import android.content.Context
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.ui.theme.ContrastRatio

// Nebula: the icon label's drop shadow, in dp: 3px was about 1dp on a modern
// phone, invisible.
//
// Label shadow is a plain on/off pref, off out of the box, which can't tell a
// user who never touched it from one who turned it off. So "off" means "not
// forced": light labels straight on a light wallpaper still get the shadow,
// since without it they cannot be read at all. A per-surface override (Labels
// page) is the user's explicit choice either way, so it wins over that.
object LabelShadow {

    private const val RADIUS_DP = 3f
    private const val DROP_DP = 1f
    private const val COLOR = 0xB3000000.toInt()
    const val DEFAULT_STRENGTH = 50
    const val MAX_STRENGTH = 100

    // The wallpaper's lightness, read once per wallpaper: every label bind
    // asks, and the system read is a binder call.
    @Volatile
    private var lightFor: Any? = null
    @Volatile
    private var reading: WallpaperStatusIcons.Reading? = null

    // The colour and strength picked for every text shadow (Labels page), for
    // the places that draw one without the prefs at hand.
    class Look(val color: Int?, val strength: Int) {
        // As layer has it, in this colour and strength.
        fun cast(view: TextView, radius: Float, drop: Float, color: Int, fade: Float = 1f) {
            val size = radius(radius, strength)
            if (size <= 0f) {
                view.setShadowLayer(0f, 0f, 0f, 0)
            } else {
                view.setShadowLayer(size, 0f, drop, faded(this.color ?: color, fade))
            }
        }
    }

    @Volatile
    var look = Look(null, DEFAULT_STRENGTH)
        private set
    private var followed: Pair<String, Int>? = null

    fun follow(prefs: com.jwlei.nebula.data.LauncherPrefs) {
        val key = prefs.labels.labelShadowColor to prefs.labels.labelShadowStrength
        if (key == followed) return
        followed = key
        look = lookOf(prefs.labels.labelShadowColor, prefs.labels.labelShadowStrength)
    }

    internal fun lookOf(color: String, strength: Int) =
        Look(com.jwlei.nebula.ui.theme.HexColor.parse(color), strength.coerceIn(0, MAX_STRENGTH))

    // A shadow under a text: the place's own size and colour, as strong as
    // picked and in the colour picked, if one is. fade: how much of it shows,
    // for a text drawn see-through (a Clock's opacity), whose shadow does not
    // follow its alpha.
    fun layer(view: TextView, radius: Float, drop: Float, color: Int, fade: Float = 1f) =
        look.cast(view, radius, drop, color, fade)

    // Twice the place's own radius at full strength, its own at 50.
    fun radius(own: Float, strength: Int): Float = own * strength / DEFAULT_STRENGTH

    // The colour with its alpha taken down to fade (0-1) of itself.
    fun faded(color: Int, fade: Float): Int =
        ColorUtils.setAlphaComponent(color, ((color ushr ALPHA_SHIFT) * fade.coerceIn(0f, 1f)).toInt())

    private const val ALPHA_SHIFT = 24

    // darkOnWallpaper: the label is dark for its wallpaper (WallpaperLabels),
    // and a shadow, if it has one, is light.
    fun apply(
        view: TextView,
        own: LabelOverride,
        prefs: com.jwlei.nebula.data.LauncherPrefs,
        onWallpaper: Boolean,
        darkOnWallpaper: Boolean = false
    ) {
        val lightText = ContrastRatio.isLight(view.currentTextColor)
        if (shows(own.shadow, prefs.labels.labelShadow, onWallpaper, lightText) { lightWallpaper(view.context) }) {
            shadowLook(prefs, own)
                .cast(view, view.dp(RADIUS_DP), view.dp(DROP_DP), shadowColor(darkOnWallpaper))
        } else {
            view.setShadowLayer(0f, 0f, 0f, 0)
        }
    }

    internal fun shadowColor(darkOnWallpaper: Boolean): Int =
        if (darkOnWallpaper) WallpaperLabels.DARK_SHADOW else COLOR

    // The wallpaper is read only when it can matter.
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
    // underShade: as the status bar's icons see it with the top edge darkened.
    internal fun lightWallpaper(context: Context, underShade: Boolean = false): Boolean {
        val key = listOf(
            WallpaperStatusIcons.announced,
            com.jwlei.nebula.ui.backdrop.Backdrop.raw,
            context.resources.configuration.uiMode
        )
        val read = reading?.takeIf { key == lightFor } ?: WallpaperStatusIcons.read(context).also {
            reading = it
            lightFor = key
        }
        return if (underShade) read.underShade else read.darkText
    }

    // Nebula: the wallpaper read again though nothing says it is another: some
    // phones announce none. True when labels on it have to turn, dark or light.
    internal fun readAgain(context: Context): Boolean {
        val before = reading?.darkText
        reading = null
        return lightWallpaper(context) != before && before != null
    }
}

// Nebula: a place's own label shadow, what it has none of from the default.
internal fun shadowLook(prefs: com.jwlei.nebula.data.LauncherPrefs, own: LabelOverride): LabelShadow.Look =
    if (own.shadowColor == null && own.shadowStrength == null) {
        LabelShadow.look
    } else {
        LabelShadow.lookOf(
            own.shadowColor ?: prefs.labels.labelShadowColor, own.shadowStrength ?: prefs.labels.labelShadowStrength
        )
    }
