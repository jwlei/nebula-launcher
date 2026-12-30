package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.ThemedIconLook
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.backdrop.BackdropStrength

// Nebula: Reset all colors on the Theme page: every colour, opacity and
// blur set anywhere back to the preset picked last (ActingPreset), or with
// none to Nebula's own, and every surface that overrides the theme back to
// following it, its own border with it. Nothing else: labels shown or
// hidden, sizes, the grid, corners and light or dark stay. A new setting of
// those kinds goes in here too (ColorResetTest).
object ColorReset {

    private val plain = LauncherPrefs()

    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val acting = ActingPreset.of(StyleConfig.decode(prefs.colors.styleConfig))
        // Nebula's own, picked, is a preset as the others are here: back to
        // its look, and still picked after (PlainLook.isPicked).
        return if (acting == null) toPlain(prefs) else ColorPresets.writes(prefs, acting, corners = false)
    }

    // Every colour, opacity and blur back to Nebula's own: what a preset is
    // then written over (ColorPresets.writes), so it shows everywhere.
    fun toPlain(prefs: LauncherPrefs): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.styleConfig, StyleConfig.decode(prefs.colors.styleConfig).withoutColors().encode()),
        PrefWrite(Pref.searchBarConfig, withoutTheme(SearchBarConfig.decode(prefs.search.searchBarConfig)).encode()),
        PrefWrite(Pref.homeScreens, HomeScreens.withList(prefs) { ListColors().on(this) }.home.homeScreens),
        PrefWrite(Pref.paletteSource, plain.colors.paletteSource),
        PrefWrite(Pref.paletteSeed, plain.colors.paletteSeed),
        PrefWrite(Pref.accentColor, plain.colors.accentColor),
        PrefWrite(Pref.accentCustom, plain.colors.accentCustom),
        PrefWrite(Pref.settingsColors, plain.colors.settingsColors),
        PrefWrite(Pref.folderPlateColor, plain.folders.folderPlateColor),
        PrefWrite(Pref.folderGlassTint, plain.folders.folderGlassTint),
        PrefWrite(Pref.iconGlassTint, plain.icons.iconGlassTint),
        // The themed icons' colours; whether they sit on a plate stays.
        PrefWrite(Pref.themedIconLook, IconColors().on(ThemedIconLook.of(prefs)).encode()),
        PrefWrite(Pref.labelColor, plain.labels.labelColor),
        PrefWrite(Pref.labelShadowColor, plain.labels.labelShadowColor),
        PrefWrite(Pref.labelShadowStrength, plain.labels.labelShadowStrength),
        PrefWrite(Pref.badgeColor, plain.badge.badgeColor),
        PrefWrite(Pref.badgeTextColor, plain.badge.badgeTextColor),
        PrefWrite(Pref.pageIndicatorColor, plain.home.pageIndicatorColor),
        PrefWrite(Pref.drawerScrubberColor, plain.drawer.drawerScrubberColor),
        PrefWrite(Pref.drawerAlphabetColor, plain.drawer.drawerAlphabetColor),
        PrefWrite(Pref.feedShadeColor, plain.feed.feedShadeColor),
        PrefWrite(Pref.dockBgOpacity, plain.dock.dockBgOpacity),
        PrefWrite(Pref.drawerBgOpacity, plain.drawer.drawerBgOpacity),
        PrefWrite(Pref.drawerBgDim, plain.drawer.drawerBgDim),
        PrefWrite(Pref.folderGlassBlur, plain.folders.folderGlassBlur),
        PrefWrite(Pref.folderBehindBlur, plain.folders.folderBehindBlur),
        PrefWrite(Pref.dockBehindBlur, plain.dock.dockBehindBlur),
        PrefWrite(Pref.searchBehindBlur, plain.search.searchBehindBlur),
        PrefWrite(Pref.feedBgBlur, plain.feed.feedBgBlur)
    ) + SurfaceId.entries.mapNotNull { surface ->
        BackdropStrength.pref(surface)?.let { PrefWrite(it, BackdropStrength.own(plain, surface)) }
    } + DrawerFolderBlur.writes(prefs, DrawerFolderBlur.with(prefs, null)) + labelShadows(prefs)

    // The dock's, drawer's and folders' own label shadows. Written only where
    // there are any: the pref holds their labels' sizes and fonts too, which
    // are no part of a theme (ThemeFile takes what is written here).
    private fun labelShadows(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val labels = LabelConfig.decode(prefs.labels.labelConfig)
        val plain = labels.withoutShadowLooks() == labels
        return if (plain) emptyList() else listOf(PartWrite.labels(prefs) { withoutShadowLooks() })
    }

    internal fun withoutTheme(bars: SearchBarConfig) = bars.copy(
        desktop = bars.desktop.copy(glassTint = "", alpha = SearchBarConfig.DEFAULT.desktop.alpha),
        drawer = bars.drawer.copy(glassTint = "")
    )
}

// The styles with no colour, opacity or blur set, in either mode, no
// palette over them, and no surface with a style or a border of its own
// (OwnBorder), nor a shadow colour picked (SurfaceShadow). What one had is
// not kept for when it is switched on again, but for the folder's corners,
// which are set on its page whichever style it has.
fun StyleConfig.withoutColors(): StyleConfig {
    val kept = surfaces.mapValues { (id, style) ->
        if (ThemeDefaults.isThemed(id)) SurfaceStyle(cornerRadii = style.cornerRadii) else style
    }.withoutColors()
    return copy(
        surfaces = kept,
        general = general.withoutColors(),
        // Null would make one of each surface with anything stored.
        own = if (kept.isEmpty()) null else emptySet(),
        material = false,
        over = emptyMap(),
        folderIconOver = null,
        generalOver = emptyMap(),
        sameAs = emptyMap(),
        kept = emptySet(),
        preset = null,
        baseColors = emptyMap(),
        borders = emptyMap(),
        // Nebula: a shadow's colour, not whether it is on or how strong.
        shadows = shadows.withoutShadowColors()
    )
}

private fun <K> Map<K, SurfaceStyle>.withoutColors(): Map<K, SurfaceStyle> =
    mapValues { (_, style) ->
        style.copy(
            alpha = null, blur = null,
            surface = ColorSpec(), text = ColorSpec(), accent = ColorSpec(),
            textAlpha = null, accentAlpha = null, borderColor = null, minContrast = null, night = null
        )
    }.filterValues { !it.isEmpty() }
