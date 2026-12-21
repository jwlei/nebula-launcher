package com.supernova.launcher.ui

import android.content.Context
import android.content.ContextWrapper
import android.view.View
import com.supernova.launcher.SettingsActivity
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes

// Nebula: the plate under a choice menu (ChoiceMenu). Over the wallpaper it
// takes the popup's opacity and blur; in Settings there is no wallpaper
// behind it, so it is solid there, and the blur would only grey it.
object MenuPlate {

    fun paint(view: View, surface: ResolvedSurface, cornerPx: Float) {
        val onWallpaper = !inSettings(view.context)
        view.background = SurfaceShapes.background(
            if (onWallpaper) surface.surface else surface.surface or OPAQUE,
            null,
            cornerPx,
            // In Settings the plain colour: a wallpaper gradient picked for
            // popups belongs over the wallpaper, not on the pages' menu.
            SurfaceId.POPUP.takeIf { onWallpaper }
        )
        view.clipToOutline = true
        if (onWallpaper) Backdrop.apply(view, SurfaceId.POPUP)
        SurfaceBorder.apply(view.background, surface, view.resources.displayMetrics.density)
    }

    // Whether the menu opens over Settings: its context is, or wraps, the
    // Settings activity, or a sheet in the settings pages' colours.
    fun inSettings(context: Context): Boolean {
        var at: Context? = context
        while (at is ContextWrapper) {
            if (at is SettingsActivity || at is SettingsContext.Dressed) return true
            at = at.baseContext
        }
        return false
    }

    // Nebula: a filled tile on the plate, a grouped menu's row or one of
    // Fine positioning's arrows: a faint wash of the menu's ink over its
    // colour, so it shows on any theme. Stronger while pressed.
    fun tile(ink: Int, pressed: Boolean = false): Int =
        ((if (pressed) TILE_PRESSED_ALPHA else TILE_ALPHA) shl ALPHA_SHIFT) or (ink and RGB)

    private const val OPAQUE = 0xFF000000.toInt()
    private const val RGB = 0xFFFFFF
    private const val ALPHA_SHIFT = 24
    private const val TILE_ALPHA = 0x1F
    private const val TILE_PRESSED_ALPHA = 0x3D
}
