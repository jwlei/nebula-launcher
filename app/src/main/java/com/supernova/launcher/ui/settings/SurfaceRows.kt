package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.SurfaceId

// The two ways a surface's colours show in Settings: its Colors row on its
// own page, and its row on the Theme page that leads there.
object SurfaceRows {

    // First in the surface's Appearance group: the colour sheet (surface,
    // text, accent, opacity).
    fun colors(actions: SettingsCatalogue.Actions, surface: SurfaceId): SettingItem =
        SettingItem.StyleTarget(R.string.surface_colors, surface, { actions.openStylePicker(surface) })

    // On the Theme page: the surface's colours at a glance, and a tap that
    // opens its page on its Colors row. The page is the one named title
    // unless given.
    fun link(
        actions: SettingsCatalogue.Actions,
        @StringRes title: Int,
        surface: SurfaceId,
        @StringRes page: Int = title,
        @StringRes row: Int = R.string.surface_colors
    ): SettingItem = SettingItem.StyleTarget(title, surface, { actions.showSurface(page, row) })
}
