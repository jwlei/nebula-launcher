package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.shownAs

// Nebula: which pref holds each surface's blur, in tenths of a dp (0 = off). The drawer
// has its own, drawerBgBlur, which blurs through the window (WindowBlur)
// rather than with the wallpaper's picture.
object BackdropStrength {

    // The surfaces that draw the picture, in the order Settings lists them.
    val surfaces = listOf(
        SurfaceId.HOME, SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.SEARCH_BAR, SurfaceId.CARDS,
        SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.INDEX_TILE, SurfaceId.LETTERS,
        SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS, SurfaceId.DRAWER_DOCK, SurfaceId.WIDGETS
    )

    // How strongly the surface draws the picture itself: none for the
    // drawer dock while it is the drawer's, whose blur is the window's.
    fun picture(prefs: LauncherPrefs, surface: SurfaceId): Int {
        val config = StyleConfig.decode(prefs.styleConfig)
        val follows = surface == SurfaceId.DRAWER_DOCK && !config.isOwn(surface)
        return if (follows) 0 else of(prefs, surface)
    }

    // What the surface is drawn with: the general style's blur while the
    // surface follows it and it sets one, else the surface's own.
    fun of(prefs: LauncherPrefs, surface: SurfaceId): Int {
        val config = StyleConfig.decode(prefs.styleConfig)
        // Drawn as another surface (Same look as), or following one, that one's.
        val from = config.shownAs(surface) ?: surface.follows?.takeIf { !config.isOwn(surface) }
        from?.let { return of(prefs, it) }
        val general = SurfaceGroup.of(surface)
            ?.takeIf { !config.isOwn(surface) }
            ?.let { config.generalFor(it).blur }
        return general ?: own(prefs, surface)
    }

    // The surface's own, as its colour sheet's Blur sets it.
    fun own(prefs: LauncherPrefs, surface: SurfaceId): Int = when (surface) {
        SurfaceId.HOME -> prefs.homeBgBlur
        SurfaceId.DOCK -> prefs.dockBgBlur
        SurfaceId.FOLDER -> prefs.folderBgBlur
        SurfaceId.POPUP -> prefs.popupBgBlur
        SurfaceId.SEARCH_BAR -> prefs.searchBarBgBlur
        SurfaceId.CARDS -> prefs.cardsBgBlur
        SurfaceId.DRAWER_SEARCH_BAR -> prefs.drawerSearchBarBgBlur
        SurfaceId.DRAWER -> prefs.drawerBgBlur
        else -> if (surface.blurInStyle) styled(prefs, surface) ?: unstyled(prefs, surface) else 0
    }

    // What a surface that keeps its blur in its style has until it is set.
    private fun unstyled(prefs: LauncherPrefs, surface: SurfaceId): Int = when (surface) {
        SurfaceId.INDEX -> of(prefs, SurfaceId.DRAWER)
        // A menu's, as the rest of it is.
        SurfaceId.INDEX_TILE -> prefs.popupBgBlur
        SurfaceId.LETTERS -> prefs.searchBarBgBlur
        SurfaceId.LIST_PANEL -> prefs.dockBgBlur
        SurfaceId.LIST_APPS -> prefs.popupBgBlur
        else -> 0
    }

    // The blur in its own style, for a surface that keeps it there.
    private fun styled(prefs: LauncherPrefs, surface: SurfaceId): Int? =
        StyleConfig.decode(prefs.styleConfig).takeIf { it.isOwn(surface) }?.styleFor(surface)?.blur

    // The pref a slider writes; null for a surface with no blur, and for
    // one that keeps it in its style (blurInStyle).
    fun pref(surface: SurfaceId): PrefSpec<Int>? = when (surface) {
        SurfaceId.HOME -> Pref.homeBgBlur
        SurfaceId.DOCK -> Pref.dockBgBlur
        SurfaceId.FOLDER -> Pref.folderBgBlur
        SurfaceId.POPUP -> Pref.popupBgBlur
        SurfaceId.SEARCH_BAR -> Pref.searchBarBgBlur
        SurfaceId.CARDS -> Pref.cardsBgBlur
        SurfaceId.DRAWER_SEARCH_BAR -> Pref.drawerSearchBarBgBlur
        SurfaceId.DRAWER -> Pref.drawerBgBlur
        else -> null
    }

    // A general style's blur as its sheet opens on it: its own, or while it
    // sets none, the strongest among the surfaces following it. They keep
    // theirs then, and Off must not be said while one still blurs.
    fun of(prefs: LauncherPrefs, group: SurfaceGroup): Int {
        val config = StyleConfig.decode(prefs.styleConfig)
        return config.generalFor(group).blur
            ?: group.surfaces.filterNot(config::isOwn).maxOfOrNull { own(prefs, it) }
            ?: 0
    }

    // prefs with the blur a surface is drawn with set to value, wherever
    // it comes from (of), for a slider's preview.
    fun shown(prefs: LauncherPrefs, surface: SurfaceId, value: Int): LauncherPrefs {
        val config = StyleConfig.decode(prefs.styleConfig)
        val group = SurfaceGroup.of(surface)
        if (group == null || config.isOwn(surface)) return with(prefs, surface, value)
        val general = config.generalFor(group).copy(blur = value)
        return prefs.copy(styleConfig = config.withGeneral(group, general).encode())
    }

    // prefs with a surface's own blur set to value.
    fun with(prefs: LauncherPrefs, surface: SurfaceId, value: Int): LauncherPrefs = when (surface) {
        SurfaceId.HOME -> prefs.copy(homeBgBlur = value)
        SurfaceId.DOCK -> prefs.copy(dockBgBlur = value)
        SurfaceId.FOLDER -> prefs.copy(folderBgBlur = value)
        SurfaceId.POPUP -> prefs.copy(popupBgBlur = value)
        SurfaceId.SEARCH_BAR -> prefs.copy(searchBarBgBlur = value)
        SurfaceId.CARDS -> prefs.copy(cardsBgBlur = value)
        SurfaceId.DRAWER_SEARCH_BAR -> prefs.copy(drawerSearchBarBgBlur = value)
        SurfaceId.DRAWER -> prefs.copy(drawerBgBlur = value)
        SurfaceId.INDEX, SurfaceId.INDEX_TILE, SurfaceId.LETTERS, SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS,
        SurfaceId.DRAWER_DOCK, SurfaceId.WIDGETS ->
            StyleConfig.decode(prefs.styleConfig).let {
                prefs.copy(styleConfig = it.with(surface, it.styleFor(surface).copy(blur = value)).encode())
            }
        else -> prefs
    }
}
