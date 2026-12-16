package com.supernova.launcher.ui.theme

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

object SurfaceShapes {

    // Background for a resolved surface. radiiPx is [TL, TR, BR, BL]; null
    // radii means the surface's built-in shape (uniform defaultRadiusPx).
    // surface: whose colour it is, so a wallpaper gradient picked for it
    // fills it (SurfaceGradients).
    fun background(color: Int, radiiPx: FloatArray?, defaultRadiusPx: Float, surface: SurfaceId? = null): Drawable =
        GradientDrawable().apply {
            if (surface != null) SurfaceGradients.fill(this, surface, color) else setColor(color)
            if (radiiPx == null) {
                cornerRadius = defaultRadiusPx
            } else {
                // GradientDrawable wants [TL, TL, TR, TR, BR, BR, BL, BL].
                cornerRadii = floatArrayOf(
                    radiiPx[0], radiiPx[0], radiiPx[1], radiiPx[1],
                    radiiPx[2], radiiPx[2], radiiPx[3], radiiPx[3]
                )
            }
        }

    // Nebula: a whole view in a surface's colour (a full-screen sheet): as
    // setBackgroundColor, or its wallpaper gradient when one is picked.
    fun fill(view: android.view.View, color: Int, surface: SurfaceId) {
        if (SurfaceGradients.has(surface)) {
            view.background = background(color, null, 0f, surface)
        } else {
            view.setBackgroundColor(color)
        }
    }

    // Re-colors a background made by background() in place, so callers don't
    // need to rebuild on alpha/color changes.
    fun setColor(drawable: Drawable?, color: Int) {
        (drawable as? GradientDrawable)?.setColor(color)
    }
}
