package com.jwlei.nebula.ui.backdrop

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefSpec
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.shownAs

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

    // A blur that is a pref of its own: read, and with it set to a value.
    // Interfaces, not function types, so a read while drawing boxes no Int.
    private fun interface Read { fun from(prefs: LauncherPrefs): Int }
    private fun interface Write { fun on(prefs: LauncherPrefs, value: Int): LauncherPrefs }
    private class Held(val pref: PrefSpec<Int>, val read: Read, val write: Write)

    // The others keep theirs in their style (blurInStyle), or have none.
    private val held = mapOf(
        SurfaceId.HOME to Held(Pref.homeBgBlur, { it.home.homeBgBlur }) { prefs, to ->
            prefs.withHome { copy(homeBgBlur = to) }
        },
        SurfaceId.DOCK to Held(Pref.dockBgBlur, { it.dock.dockBgBlur }) { prefs, to ->
            prefs.withDock { copy(dockBgBlur = to) }
        },
        SurfaceId.FOLDER to
            Held(Pref.folderBgBlur, { it.folders.folderBgBlur }) { prefs, to ->
                prefs.withFolders { copy(folderBgBlur = to) }
            },
        SurfaceId.POPUP to Held(Pref.popupBgBlur, { it.menu.popupBgBlur }) { prefs, to ->
            prefs.withMenu { copy(popupBgBlur = to) }
        },
        SurfaceId.SEARCH_BAR to
            Held(Pref.searchBarBgBlur, { it.search.searchBarBgBlur }) { prefs, to ->
                prefs.withSearch { copy(searchBarBgBlur = to) }
            },
        SurfaceId.CARDS to Held(Pref.cardsBgBlur, { it.colors.cardsBgBlur }) { prefs, to ->
            prefs.withColors { copy(cardsBgBlur = to) }
        },
        SurfaceId.DRAWER_SEARCH_BAR to Held(
            Pref.drawerSearchBarBgBlur, { it.drawer.drawerSearchBarBgBlur }
        ) { prefs, to ->
            prefs.withDrawer { copy(drawerSearchBarBgBlur = to) }
        },
        SurfaceId.DRAWER to
            Held(Pref.drawerBgBlur, { it.drawer.drawerBgBlur }) { prefs, to ->
                prefs.withDrawer { copy(drawerBgBlur = to) }
            }
    )

    // How strongly the surface draws the picture itself: none for the
    // drawer dock while it is the drawer's, whose blur is the window's.
    fun picture(prefs: LauncherPrefs, surface: SurfaceId): Int {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        val follows = surface == SurfaceId.DRAWER_DOCK && !config.isOwn(surface)
        return if (follows) 0 else of(prefs, surface)
    }

    // What the surface is drawn with: the general style's blur while the
    // surface follows it and it sets one, else the surface's own.
    fun of(prefs: LauncherPrefs, surface: SurfaceId): Int {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        // Drawn as another surface (Same look as), or following one, that one's.
        val from = config.shownAs(surface) ?: surface.follows?.takeIf { !config.isOwn(surface) }
        from?.let { return of(prefs, it) }
        val general = SurfaceGroup.of(surface)
            ?.takeIf { !config.isOwn(surface) }
            ?.let { config.generalFor(it).blur }
        return general ?: own(prefs, surface)
    }

    // What the home screen and its dock are drawn with, for LauncherActivity
    // to tell when Backdrop.apply must see their backgrounds again.
    fun homeScreen(prefs: LauncherPrefs): List<Int> =
        listOf(SurfaceId.HOME, SurfaceId.DOCK).map { of(prefs, it) }

    // The surface's own, as its colour sheet's Blur sets it.
    fun own(prefs: LauncherPrefs, surface: SurfaceId): Int {
        held[surface]?.let { return it.read.from(prefs) }
        return if (surface.blurInStyle) styled(prefs, surface) ?: unstyled(prefs, surface) else 0
    }

    // What a surface that keeps its blur in its style has until it is set.
    private fun unstyled(prefs: LauncherPrefs, surface: SurfaceId): Int = when (surface) {
        SurfaceId.INDEX -> of(prefs, SurfaceId.DRAWER)
        // A menu's, as the rest of it is.
        SurfaceId.INDEX_TILE -> prefs.menu.popupBgBlur
        SurfaceId.LETTERS -> prefs.search.searchBarBgBlur
        SurfaceId.LIST_PANEL -> prefs.dock.dockBgBlur
        SurfaceId.LIST_APPS -> prefs.menu.popupBgBlur
        else -> 0
    }

    // The blur in its own style, for a surface that keeps it there.
    private fun styled(prefs: LauncherPrefs, surface: SurfaceId): Int? =
        StyleConfig.decode(prefs.colors.styleConfig).takeIf { it.isOwn(surface) }?.styleFor(surface)?.blur

    // The pref a slider writes; null for a surface with no blur, and for
    // one that keeps it in its style (blurInStyle).
    fun pref(surface: SurfaceId): PrefSpec<Int>? = held[surface]?.pref

    // A general style's blur as its sheet opens on it: its own, or while it
    // sets none, the strongest among the surfaces following it. They keep
    // theirs then, and Off must not be said while one still blurs.
    fun of(prefs: LauncherPrefs, group: SurfaceGroup): Int {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        return config.generalFor(group).blur
            ?: group.surfaces.filterNot(config::isOwn).maxOfOrNull { own(prefs, it) }
            ?: 0
    }

    // prefs with the blur a surface is drawn with set to value, wherever
    // it comes from (of), for a slider's preview.
    fun shown(prefs: LauncherPrefs, surface: SurfaceId, value: Int): LauncherPrefs {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        val group = SurfaceGroup.of(surface)
        if (group == null || config.isOwn(surface)) return with(prefs, surface, value)
        val general = config.generalFor(group).copy(blur = value)
        return prefs.withColors { copy(styleConfig = config.withGeneral(group, general).encode()) }
    }

    // prefs with a surface's own blur set to value.
    fun with(prefs: LauncherPrefs, surface: SurfaceId, value: Int): LauncherPrefs {
        val own = held[surface]
        return when {
            own != null -> own.write.on(prefs, value)
            surface.blurInStyle -> StyleConfig.decode(prefs.colors.styleConfig).let {
                prefs.withColors {
                    copy(styleConfig = it.with(surface, it.styleFor(surface).copy(blur = value)).encode())
                }
            }
            else -> prefs
        }
    }
}
