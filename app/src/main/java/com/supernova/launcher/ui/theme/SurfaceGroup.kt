package com.supernova.launcher.ui.theme

import kotlinx.serialization.Serializable

// Nebula: the kinds of surface the Theme page styles together, each with a
// general style (StyleConfig.general) its surfaces follow until one is
// given a style of its own. Panels sit under the icons, windows and menus
// open over them, and the bars are something to type in: one look for all
// three would leave a menu as see-through as the dock. The home screen's
// own colour (a tint over the wallpaper) and Settings belong to none.
@Serializable
enum class SurfaceGroup(val surfaces: List<SurfaceId>, val sample: SurfaceId) {
    PANELS(listOf(SurfaceId.DOCK, SurfaceId.DRAWER, SurfaceId.LIST_PANEL), SurfaceId.DOCK),
    WINDOWS(
        listOf(SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.CARDS, SurfaceId.INDEX_TILE, SurfaceId.LIST_APPS),
        SurfaceId.POPUP
    ),
    BARS(listOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.LETTERS), SurfaceId.SEARCH_BAR);

    companion object {
        fun of(id: SurfaceId): SurfaceGroup? = entries.firstOrNull { id in it.surfaces }
    }
}

// Nebula: the config with a kind's sample surface drawn as its general style
// alone: following it, and without a border of its own over it (OwnBorder),
// so the Theme page's samples and the general style's sheet show the style
// being set rather than one surface's own.
fun StyleConfig.generalOn(sample: SurfaceId): StyleConfig =
    withOwn(sample, false).withBorder(sample, OwnBorder.NONE)
