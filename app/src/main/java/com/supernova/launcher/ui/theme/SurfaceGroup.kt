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
