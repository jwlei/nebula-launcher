package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.OwnRoom

// Nebula: the room of the Widgets surface (SurfaceTemplate's rows), in dp:
// at a widget's sides, above it and below it.
data class WidgetRoom(val side: Int, val top: Int, val bottom: Int) {

    // A widget's own padding over this, the surface's: each side it set,
    // the surface's for the rest. A view has none below zero.
    fun over(own: OwnRoom?): WidgetRoom {
        fun dp(mine: Int?, shared: Int) = mine?.coerceIn(0, SurfaceSpacing.PADDING_MAX) ?: shared
        return WidgetRoom(dp(own?.side, side), dp(own?.top, top), dp(own?.bottom, bottom))
    }

    companion object {
        val NONE = WidgetRoom(0, 0, 0)

        // The margin round a widget in its cells: each side its own
        // (LauncherItem.ownMargins) where set, else the surface's, each side
        // from the Widget padding setting until it is set.
        fun margin(prefs: LauncherPrefs, own: OwnRoom? = null): WidgetRoom {
            val set = SurfaceSpacing.of(prefs, SurfaceId.WIDGETS)
            fun dp(mine: Int?, value: Int?) =
                (mine ?: value ?: prefs.widgetPadding).coerceIn(0, SurfaceSpacing.MARGIN_MAX)
            return WidgetRoom(
                dp(own?.side, set.marginSide), dp(own?.top, set.marginTop), dp(own?.bottom, set.marginBottom)
            )
        }

        // The padding in from a widget's edges to what it shows; a view has
        // none below zero.
        fun padding(prefs: LauncherPrefs): WidgetRoom {
            val set = SurfaceSpacing.of(prefs, SurfaceId.WIDGETS)
            fun dp(value: Int?) = (value ?: 0).coerceIn(0, SurfaceSpacing.PADDING_MAX)
            return WidgetRoom(dp(set.paddingSide), dp(set.paddingTop), dp(set.paddingBottom))
        }
    }
}
