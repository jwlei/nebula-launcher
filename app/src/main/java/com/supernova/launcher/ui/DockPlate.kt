package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.CastShadow
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes

// Nebula: a dock's panel on its own, away from the screen's foot (an item's
// Edit sheet), painted as LauncherActivity paints the home dock's background
// or DrawerDockRow the drawer dock's, and none where that dock draws none.
// Its corners are all the dock's top ones: alone, it meets no screen edge.
internal object DockPlate {

    // The dock's corner radius in px, null for a dock with no background.
    // surface: SurfaceId.DOCK (the home dock) or SurfaceId.DRAWER_DOCK.
    fun radiusPx(prefs: LauncherPrefs, surface: SurfaceId, density: Float): Float? = when (surface) {
        SurfaceId.DRAWER_DOCK -> DrawerExtras.of(prefs).dock
            .takeIf { it.background }
            ?.let { drawerRadiusDp(it) * density }
        else -> when (prefs.dockBgStyle) {
            DockBgStyle.NONE -> null
            DockBgStyle.ROUNDED -> homeRadiusPx(prefs, density)
            DockBgStyle.SQUARE -> 0f
        }
    }

    // The home dock's corner radius in px (DockPill), 0 unless rounded;
    // the screen's foot may square or reshape its bottom corners
    // (DockShape), which squareBottom says of the dock it is asked for.
    fun homeRadiusPx(prefs: LauncherPrefs, density: Float, squareBottom: Boolean = false): Float =
        if (prefs.dockBgStyle == DockBgStyle.ROUNDED) {
            (DockPill.radiusDp(prefs, squareBottom) * density).toInt().toFloat()
        } else {
            0f
        }

    // The drawer dock's corner radius, with a background or none: a border
    // goes round it either way.
    fun drawerRadiusDp(dock: DrawerDock): Int = if (dock.pill) PILL_DP else dock.radiusDp

    // Puts the dock's panel behind view; false, and none, where that dock
    // draws no background.
    fun dress(view: View, prefs: LauncherPrefs, surface: SurfaceId = SurfaceId.DOCK): Boolean {
        val density = view.resources.displayMetrics.density
        val radius = radiusPx(prefs, surface, density)
        if (radius == null) {
            view.background = null
            view.foreground = null
            return false
        }
        val look = Styles.resolve(view.context, prefs).of(surface)
        view.background = SurfaceShapes.background(look.surface, null, radius, surface)
        Backdrop.apply(view, surface)
        CastShadow.on(view, surface, CastShadow.painted(view, prefs, surface), prefs)
        SurfaceBorder.apply(view, look.outline, density)
        return true
    }

    // Round at any height.
    private const val PILL_DP = 999
}
