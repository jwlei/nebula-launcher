package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs

// Nebula: the room of the Widgets surface (SurfaceTemplate's rows), in dp:
// at a widget's sides, above it and below it.
data class WidgetRoom(val side: Int, val top: Int, val bottom: Int) {

    companion object {
        val NONE = WidgetRoom(0, 0, 0)

        // The margin round a widget in its cells. Its own (its Style
        // screen's Margin) is one amount for every side; else the surface's,
        // each side from the Widget padding setting until it is set.
        fun margin(prefs: LauncherPrefs, own: Int? = null): WidgetRoom {
            val set = SurfaceSpacing.of(prefs, SurfaceId.WIDGETS)
            fun dp(value: Int?) = (own ?: value ?: prefs.widgetPadding).coerceIn(0, SurfaceSpacing.MARGIN_MAX)
            return WidgetRoom(dp(set.marginSide), dp(set.marginTop), dp(set.marginBottom))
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
