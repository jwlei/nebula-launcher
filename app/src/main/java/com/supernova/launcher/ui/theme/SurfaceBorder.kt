package com.supernova.launcher.ui.theme

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

// Nebula: an outline round a surface, set on the Dock's, Folders' and Popup
// menu's pages. The style holds it (SurfaceStyle.borderWidth/borderColor),
// the resolver reads it (ResolvedSurface.outline), and each
// surface strokes its background with it once the background is final: a
// blur takes the shape and colour into a new drawable, not the stroke.
object SurfaceBorder {

    // A resolved outline: its width in dp (0 = none) and colour.
    data class Outline(val widthDp: Int, val color: Int) {
        companion object {
            val NONE = Outline(0, 0)
        }
    }

    // The surfaces that offer one.
    val SURFACES = setOf(SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.POPUP)

    const val MAX_DP = 6

    // Without a colour of its own: the surface's text, this faint, so it
    // reads on the surface whatever its colour.
    const val DEFAULT_ALPHA = 0x66

    fun widthDp(id: SurfaceId, style: SurfaceStyle): Int =
        if (id in SURFACES) (style.borderWidth ?: 0).coerceIn(0, MAX_DP) else 0

    fun color(style: SurfaceStyle, text: Int): Int =
        style.borderColor?.let(HexColor::parse) ?: ((DEFAULT_ALPHA shl ALPHA_SHIFT) or (text and RGB))

    // Strokes a background made by SurfaceShapes (or the blur that took its
    // place) with the surface's border; a zero width takes one away.
    // Mutated first: a stock background (the folder card's) shares its state
    // with others (the drawer's sheet), which would take the stroke too.
    fun apply(background: Drawable?, resolved: ResolvedSurface, density: Float) =
        apply(background, resolved.outline, density)

    fun apply(background: Drawable?, outline: Outline, density: Float) {
        val shape = background?.mutate() as? GradientDrawable ?: return
        shape.setStroke((outline.widthDp * density).toInt(), outline.color)
    }

    private const val ALPHA_SHIFT = 24
    private const val RGB = 0x00FFFFFF
}
