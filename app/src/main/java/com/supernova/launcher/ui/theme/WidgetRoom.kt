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

        // What each side of the surface reads until it is set: a margin the
        // Widget padding setting, a padding none.
        fun unset(prefs: LauncherPrefs): Spacing {
            val all = prefs.widgetPadding
            return Spacing(marginTop = all, marginBottom = all, marginSide = all)
        }

        // The margin round a widget in its cells: each side its own
        // (LauncherItem.ownMargins) where set, else the surface's, each side
        // from the Widget padding setting until it is set.
        fun margin(prefs: LauncherPrefs, own: OwnRoom? = null): WidgetRoom {
            val room = surface(prefs)
            fun dp(mine: Int?, shared: Int) = (mine ?: shared).coerceIn(0, SurfaceSpacing.MARGIN_MAX)
            return WidgetRoom(
                dp(own?.side, room.marginSide), dp(own?.top, room.marginTop), dp(own?.bottom, room.marginBottom)
            )
        }

        // The padding in from a widget's edges to what it shows; a view has
        // none below zero.
        fun padding(prefs: LauncherPrefs): WidgetRoom {
            val room = surface(prefs)
            fun dp(value: Int) = value.coerceIn(0, SurfaceSpacing.PADDING_MAX)
            return WidgetRoom(dp(room.paddingSide), dp(room.paddingTop), dp(room.paddingBottom))
        }

        private fun surface(prefs: LauncherPrefs) = SurfaceRoom.of(prefs, SurfaceId.WIDGETS, unset(prefs))
    }
}
