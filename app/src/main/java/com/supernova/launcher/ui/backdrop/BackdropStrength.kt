package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: which pref holds each surface's blur, 0-100 (0 = off). The drawer
// has its own, drawerBgBlur, which blurs through the window (WindowBlur)
// rather than with the wallpaper's picture.
object BackdropStrength {

    // The surfaces that draw the picture, in the order Settings lists them.
    val surfaces = listOf(
        SurfaceId.HOME, SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.SEARCH_BAR, SurfaceId.CARDS,
        SurfaceId.DRAWER_SEARCH_BAR
    )

    // What the surface is drawn with: the general style's blur while the
    // surface follows it and it sets one, else the surface's own.
    fun of(prefs: LauncherPrefs, surface: SurfaceId): Int {
        val config = com.supernova.launcher.ui.theme.StyleConfig.decode(prefs.styleConfig)
        val general = com.supernova.launcher.ui.theme.SurfaceGroup.of(surface)
            ?.takeIf { !config.isOwn(surface) }
            ?.let { config.generalFor(it).blur }
        return general ?: own(prefs, surface)
    }

    // The surface's own, as its page's slider sets it.
    fun own(prefs: LauncherPrefs, surface: SurfaceId): Int = when (surface) {
        SurfaceId.HOME -> prefs.homeBgBlur
        SurfaceId.DOCK -> prefs.dockBgBlur
        SurfaceId.FOLDER -> prefs.folderBgBlur
        SurfaceId.POPUP -> prefs.popupBgBlur
        SurfaceId.SEARCH_BAR -> prefs.searchBarBgBlur
        SurfaceId.CARDS -> prefs.cardsBgBlur
        SurfaceId.DRAWER_SEARCH_BAR -> prefs.drawerSearchBarBgBlur
        SurfaceId.DRAWER -> prefs.drawerBgBlur
        else -> 0
    }

    // The pref a slider writes; null for a surface with no blur.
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

    // prefs with a surface's blur set to value, for a slider's preview.
    fun with(prefs: LauncherPrefs, surface: SurfaceId, value: Int): LauncherPrefs = when (surface) {
        SurfaceId.HOME -> prefs.copy(homeBgBlur = value)
        SurfaceId.DOCK -> prefs.copy(dockBgBlur = value)
        SurfaceId.FOLDER -> prefs.copy(folderBgBlur = value)
        SurfaceId.POPUP -> prefs.copy(popupBgBlur = value)
        SurfaceId.SEARCH_BAR -> prefs.copy(searchBarBgBlur = value)
        SurfaceId.CARDS -> prefs.copy(cardsBgBlur = value)
        SurfaceId.DRAWER_SEARCH_BAR -> prefs.copy(drawerSearchBarBgBlur = value)
        SurfaceId.DRAWER -> prefs.copy(drawerBgBlur = value)
        else -> prefs
    }
}
