package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.backdrop.BackdropStrength

// Nebula: Reset all colors on the Theme page: every colour, opacity and
// blur set anywhere back to Nebula's own, and nothing else. Glass, borders'
// width and light or dark stay, as does which surfaces have a style of
// their own. A new setting of those kinds goes in here too (ColorResetTest).
object ColorReset {

    private val plain = LauncherPrefs()

    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.styleConfig, StyleConfig.decode(prefs.styleConfig).withoutColors().encode()),
        PrefWrite(Pref.searchBarConfig, withoutTheme(SearchBarConfig.decode(prefs.searchBarConfig)).encode()),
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
        PrefWrite(Pref.feedShadeColor, plain.feedShadeColor),
        PrefWrite(Pref.dockBgOpacity, plain.dockBgOpacity),
        PrefWrite(Pref.drawerBgOpacity, plain.drawerBgOpacity),
        PrefWrite(Pref.folderGlassBlur, plain.folderGlassBlur),
        PrefWrite(Pref.feedBgBlur, plain.feedBgBlur)
    ) + SurfaceId.entries.mapNotNull { surface ->
        BackdropStrength.pref(surface)?.let { PrefWrite(it, BackdropStrength.own(plain, surface)) }
    }

    private fun withoutTheme(bars: SearchBarConfig) = bars.copy(
        desktop = bars.desktop.copy(glassTint = "", alpha = SearchBarConfig.DEFAULT.desktop.alpha),
        drawer = bars.drawer.copy(glassTint = "")
    )
}

// The styles with no colour, opacity or blur set, in either mode, and no
// palette over them.
fun StyleConfig.withoutColors(): StyleConfig = copy(
    surfaces = surfaces.withoutColors(),
    general = general.withoutColors(),
    // From before it was kept apart, a surface has its own style by having
    // one stored, which may go here.
    own = own ?: surfaces.keys.takeIf { it.isNotEmpty() },
    material = false,
    over = emptyMap(),
    folderIconOver = null,
    preset = null
)

private fun <K> Map<K, SurfaceStyle>.withoutColors(): Map<K, SurfaceStyle> =
    mapValues { (_, style) ->
        style.copy(
            alpha = null, blur = null,
            surface = ColorSpec(), text = ColorSpec(), accent = ColorSpec(),
            textAlpha = null, accentAlpha = null, borderColor = null, minContrast = null, night = null
        )
    }.filterValues { !it.isEmpty() }
