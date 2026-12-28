package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: what the sheet behind Colors and background sets, by the names it
// has there: the row says little of it, and the settings search finds each by
// its name, leading to the row (SettingItem.searchTitles). The rest of its
// words are SearchWords' (style_sheet_keywords).
internal object InColorSheet {

    val SHARED = listOf(
        R.string.style_opacity, R.string.backdrop_style, R.string.color_gradient_settings, R.string.style_min_contrast
    )

    private val GLASS = listOf(R.string.style_background_glass, R.string.glass_frost, R.string.glass_tint)

    // surface: null for a kind's general style.
    fun of(surface: SurfaceId?): List<Int> = when {
        // Its row says all its sheet has.
        surface == SurfaceId.HOME -> emptyList()
        surface != null && SheetGlass.offered(surface) -> SHARED + GLASS
        else -> SHARED
    }
}

internal fun <T : SettingItem> T.findsInSheet(surface: SurfaceId?): T =
    apply { searchTitles = InColorSheet.of(surface) }
