package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.SearchBarConfig

// Nebula: Reset all colors on the Theme page: every colour picked anywhere
// back to Nebula's own, and nothing else. Opacity, blur, glass, borders'
// width and light or dark stay, as does which surfaces have a style of
// their own. A new colour setting goes in here too (ColorResetTest).
object ColorReset {

    private val plain = LauncherPrefs()

    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.styleConfig, StyleConfig.decode(prefs.styleConfig).withoutColors().encode()),
        PrefWrite(Pref.searchBarConfig, withoutTints(SearchBarConfig.decode(prefs.searchBarConfig)).encode()),
        PrefWrite(Pref.paletteSource, plain.paletteSource),
        PrefWrite(Pref.paletteSeed, plain.paletteSeed),
        PrefWrite(Pref.accentColor, plain.accentColor),
        PrefWrite(Pref.accentCustom, plain.accentCustom),
        PrefWrite(Pref.settingsColors, plain.settingsColors),
        PrefWrite(Pref.drawerBgColor, plain.drawerBgColor),
        PrefWrite(Pref.folderBgColor, plain.folderBgColor),
        PrefWrite(Pref.folderPlateColor, plain.folderPlateColor),
        PrefWrite(Pref.folderGlassTint, plain.folderGlassTint),
        PrefWrite(Pref.iconGlassTint, plain.iconGlassTint),
        PrefWrite(Pref.labelColor, plain.labelColor),
        PrefWrite(Pref.badgeColor, plain.badgeColor),
        PrefWrite(Pref.badgeTextColor, plain.badgeTextColor),
        PrefWrite(Pref.pageIndicatorColor, plain.pageIndicatorColor),
        PrefWrite(Pref.drawerScrubberColor, plain.drawerScrubberColor),
        PrefWrite(Pref.drawerAlphabetColor, plain.drawerAlphabetColor),
        PrefWrite(Pref.feedShadeColor, plain.feedShadeColor)
    )

    private fun withoutTints(bars: SearchBarConfig) = bars.copy(
        desktop = bars.desktop.copy(glassTint = ""), drawer = bars.drawer.copy(glassTint = "")
    )
}

// The styles with no colour picked, in either mode, and no palette over them.
fun StyleConfig.withoutColors(): StyleConfig = copy(
    surfaces = surfaces.withoutColors(),
    general = general.withoutColors(),
    // From before it was kept apart, a surface has its own style by having
    // one stored, which may go here.
    own = own ?: surfaces.keys.takeIf { it.isNotEmpty() },
    material = false,
    over = emptyMap(),
    folderIconOver = null
)

private fun <K> Map<K, SurfaceStyle>.withoutColors(): Map<K, SurfaceStyle> =
    mapValues { (id, style) ->
        // The home screen has no colour of its own: the opacity of one picked
        // would be left as a black veil over the wallpaper.
        val alpha = style.alpha.takeUnless { id == SurfaceId.HOME }
        style.copy(
            alpha = alpha,
            surface = ColorSpec(), text = ColorSpec(), accent = ColorSpec(),
            textAlpha = null, accentAlpha = null, borderColor = null, minContrast = null, night = null
        )
    }.filterValues { !it.isEmpty() }
