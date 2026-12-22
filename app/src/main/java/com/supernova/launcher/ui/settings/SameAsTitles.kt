package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: each surface's Same look as row named after what it sets, so the
// settings search lists ten of them apart rather than as one name ten
// times, each over its page's name (U12). The rows that wait on it find it
// by this name too (unlessSameLook).
internal object SameAsTitles {

    @StringRes
    fun of(surface: SurfaceId): Int = titles[surface] ?: R.string.surface_same_as_row

    private val titles = mapOf(
        SurfaceId.DOCK to R.string.surface_same_as_dock,
        SurfaceId.DRAWER to R.string.surface_same_as_drawer,
        SurfaceId.DRAWER_DOCK to R.string.surface_same_as_drawer_dock,
        SurfaceId.WIDGETS to R.string.surface_same_as_widgets,
        SurfaceId.FOLDER to R.string.surface_same_as_folders,
        SurfaceId.POPUP to R.string.surface_same_as_popup,
        SurfaceId.SEARCH_BAR to R.string.surface_same_as_search_bar,
        SurfaceId.DRAWER_SEARCH_BAR to R.string.surface_same_as_drawer_search_bar,
        SurfaceId.CARDS to R.string.surface_same_as_cards,
        SurfaceId.INDEX to R.string.surface_same_as_index,
        SurfaceId.INDEX_TILE to R.string.surface_same_as_index_tiles,
        SurfaceId.LETTERS to R.string.surface_same_as_letters,
        SurfaceId.LIST_PANEL to R.string.surface_same_as_list_panel,
        SurfaceId.LIST_APPS to R.string.surface_same_as_list_container
    )
}
