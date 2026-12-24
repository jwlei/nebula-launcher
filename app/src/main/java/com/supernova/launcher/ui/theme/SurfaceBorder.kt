package com.supernova.launcher.ui.theme

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.EdgeFade

// Nebula: an outline round a surface (SURFACES), set on its page or on its
// kind's general style (Theme page). A filled search bar takes it too; an
// outlined one keeps its own line, and the home screen is the wallpaper.
// The style holds it (SurfaceStyle.borderWidth/borderColor), the resolver
// reads it (ResolvedSurface.outline), and each surface draws it once its
// background is final: over the view where there is one to draw on
// (SideOutlineDrawable), else as the background's stroke, which a blur that
// takes the shape and colour into a new drawable leaves behind.
object SurfaceBorder {

    // A resolved outline: its width in dp (0 = none), colour, sides and type.
    data class Outline(
        val widthDp: Int,
        val color: Int,
        val sides: BorderSides = BorderSides.ALL,
        val type: BorderType = BorderType.LINE
    ) {
        // Fades the surface out in place of drawing a line round it.
        val fades: Boolean get() = widthDp > 0 && type == BorderType.FADE

        // A plain background (Android 10 and older, a menu over Settings)
        // can't fade: it takes the line.
        fun fadesOn(background: Drawable?): Boolean = fades && background is BackdropDrawable

        // A line all round is whole pixels wide.
        fun strokePx(density: Float): Int = (widthDp * density).toInt()

        companion object {
            val NONE = Outline(0, 0)
        }
    }

    // Nebula: the bars and Search by index's letters offer one too, so their
    // kind's border (Bars, Windows and menus) is drawn on them.
    private val SMALL =
        setOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.LETTERS, SurfaceId.INDEX_TILE)
    val SURFACES = setOf(
        SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.DRAWER, SurfaceId.CARDS, SurfaceId.INDEX,
        SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS, SurfaceId.DRAWER_DOCK, SurfaceId.WIDGETS
    ) + SMALL

    // The ones whose border can run along some sides only. It is drawn as
    // their view's foreground, all round too (apply(view, ...)).
    val SIDED = setOf(SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.DRAWER, SurfaceId.INDEX, SurfaceId.DRAWER_DOCK)

    // The ones that can fade into the wallpaper. Not the drawer, nor
    // Search by index in it: it fills the screen, and its blur is the
    // window's, the same all over. Nebula: nor the bars and letters, too
    // small to fade.
    val FADING = SURFACES - SurfaceId.DRAWER - SurfaceId.INDEX - SMALL

    // Off, Thin, Thick and Extra thick. A wider one stored before is the last.
    const val THIN_DP = 1
    const val MAX_DP = 3

    // How wide a fade is for each of them: it needs room to be soft.
    private const val THIN_FADE_DP = 24
    private const val THICK_FADE_DP = 44
    private const val EXTRA_THICK_FADE_DP = 72

    fun fadeDp(widthDp: Int): Int = when {
        widthDp <= 0 -> 0
        widthDp == THIN_DP -> THIN_FADE_DP
        widthDp < MAX_DP -> THICK_FADE_DP
        else -> EXTRA_THICK_FADE_DP
    }

    fun sides(id: SurfaceId, style: SurfaceStyle): BorderSides =
        if (id in SIDED) BorderSides.of(style.borderSides) else BorderSides.ALL

    // Without a colour of its own: the surface's text, this faint, so it
    // reads on the surface whatever its colour.
    const val DEFAULT_ALPHA = 0x66

    fun widthDp(id: SurfaceId, style: SurfaceStyle): Int =
        if (id in SURFACES) (style.borderWidth ?: 0).coerceIn(0, MAX_DP) else 0

    fun color(style: SurfaceStyle, text: Int): Int =
        style.borderColor?.let(HexColor::parse) ?: ColorUtils.setAlphaComponent(text, DEFAULT_ALPHA)

    fun outline(id: SurfaceId, style: SurfaceStyle, text: Int): Outline =
        Outline(widthDp(id, style), color(style, text), sides(id, style), BorderType.of(style.borderType))
            .let { if (it.fades && id !in FADING) Outline.NONE else it }

    fun fades(id: SurfaceId, style: SurfaceStyle): Boolean = outline(id, style, 0).fades

    // Strokes a background made by SurfaceShapes (or the blur that took its
    // place); a zero width takes the border away. Mutated first: a stock
    // background (the folder card's) shares its state with others (the
    // drawer's sheet), which would take the stroke too.
    fun apply(background: Drawable?, resolved: ResolvedSurface, density: Float) =
        apply(background, resolved.outline, density)

    fun apply(background: Drawable?, outline: Outline, density: Float) {
        val shape = shapeOf(background, outline, density) ?: return
        val whole = outline.sides == BorderSides.ALL && !outline.fadesOn(shape)
        shape.setStroke(if (whole) outline.strokePx(density) else 0, outline.color)
    }

    // The same on a view whose background it is, one that may run along some
    // sides only (SIDED) or a list's: the line is drawn over it as its
    // foreground, and its background has no stroke. All round it needs a
    // shape to follow, as a stroke did: glass, or no background, has none.
    fun apply(view: View, outline: Outline, density: Float) {
        val shape = shapeOf(view.background, outline, density)
        shape?.setStroke(0, outline.color)
        val whole = outline.sides == BorderSides.ALL
        val lined = outline.widthDp > 0 && !outline.fadesOn(shape) && (shape != null || !whole)
        if (!lined) {
            view.foreground = null
            return
        }
        val width = if (whole) outline.strokePx(density).toFloat() else outline.widthDp * density
        if ((view.foreground as? SideOutlineDrawable)?.draws(outline, width) == true) return
        view.foreground = SideOutlineDrawable({ view.background as? GradientDrawable }, outline, width)
    }

    // The background's own shape to draw on, its fade set or taken off.
    private fun shapeOf(background: Drawable?, outline: Outline, density: Float): GradientDrawable? {
        val shape = background?.mutate() as? GradientDrawable ?: return null
        (shape as? BackdropDrawable)?.fade =
            if (outline.fadesOn(shape)) EdgeFade(fadeDp(outline.widthDp) * density, outline.sides) else null
        return shape
    }
}
