package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: each surface's Same look as row named after what it sets, so the
// settings search lists ten of them apart rather than as one name ten
// times, each over its page's name (U12). The A-Z list's two and Search by
// index's buttons are named where they are built (HomeListPage, the
// catalogue).
internal object SameAsTitles {

    @StringRes
    fun of(surface: SurfaceId): Int = when (surface) {
        SurfaceId.DOCK -> R.string.surface_same_as_dock
        SurfaceId.DRAWER -> R.string.surface_same_as_drawer
        SurfaceId.DRAWER_DOCK -> R.string.surface_same_as_drawer_dock
        SurfaceId.WIDGETS -> R.string.surface_same_as_widgets
        SurfaceId.FOLDER -> R.string.surface_same_as_folders
        SurfaceId.POPUP -> R.string.surface_same_as_popup
        SurfaceId.SEARCH_BAR -> R.string.surface_same_as_search_bar
        SurfaceId.DRAWER_SEARCH_BAR -> R.string.surface_same_as_drawer_search_bar
        SurfaceId.CARDS -> R.string.surface_same_as_cards
        SurfaceId.INDEX -> R.string.surface_same_as_index
        SurfaceId.LETTERS -> R.string.surface_same_as_letters
        else -> R.string.surface_same_as_row
    }
}
