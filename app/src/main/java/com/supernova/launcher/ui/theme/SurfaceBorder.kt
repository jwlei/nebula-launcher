package com.supernova.launcher.ui.theme

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.EdgeFade

// Nebula: an outline round a surface, set on its page or on its kind's
// general style (Theme page): the dock, folders, the popup menu, the app
// drawer, the feed's cards, Search by index's letters and the A-Z list's.
// A filled search bar takes it too; an outlined one keeps its own line, and
// the home screen is the wallpaper.
// The style holds it (SurfaceStyle.borderWidth/borderColor), the resolver
// reads it (ResolvedSurface.outline), and each
// surface strokes its background with it once the background is final: a
// blur takes the shape and colour into a new drawable, not the stroke.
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

        companion object {
            val NONE = Outline(0, 0)
        }
    }

    // The surfaces that offer one.
    // Nebula: and the bars and Search by index's letters, so their kind's
    // border (Bars, Windows and menus) is drawn on them too.
    private val SMALL =
        setOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.LETTERS, SurfaceId.INDEX_TILE)
    val SURFACES = setOf(
        SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.DRAWER, SurfaceId.CARDS, SurfaceId.INDEX,
        SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS, SurfaceId.DRAWER_DOCK, SurfaceId.WIDGETS
    ) + SMALL

    // The ones whose border can run along some sides only: drawn as their
    // view's foreground (apply(view, ...)).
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
        style.borderColor?.let(HexColor::parse) ?: ((DEFAULT_ALPHA shl ALPHA_SHIFT) or (text and RGB))

    // Strokes a background made by SurfaceShapes (or the blur that took its
    // place) with the surface's border; a zero width takes one away.
    // Mutated first: a stock background (the folder card's) shares its state
    // with others (the drawer's sheet), which would take the stroke too.
    // The outline a style draws round the surface, its text given.
    fun outline(id: SurfaceId, style: SurfaceStyle, text: Int): Outline =
        Outline(widthDp(id, style), color(style, text), sides(id, style), BorderType.of(style.borderType))
            .let { if (it.fades && id !in FADING) Outline.NONE else it }

    fun fades(id: SurfaceId, style: SurfaceStyle): Boolean = outline(id, style, 0).fades

    fun apply(background: Drawable?, resolved: ResolvedSurface, density: Float) =
        apply(background, resolved.outline, density)

    fun apply(background: Drawable?, outline: Outline, density: Float) {
        val shape = background?.mutate() as? GradientDrawable ?: return
        val fades = outline.fadesOn(shape)
        (shape as? BackdropDrawable)?.fade =
            if (fades) EdgeFade(fadeDp(outline.widthDp) * density, outline.sides) else null
        val whole = outline.sides == BorderSides.ALL && !fades
        shape.setStroke(if (whole) (outline.widthDp * density).toInt() else 0, outline.color)
    }

    // The same on a view whose background it is, for one that may run along
    // some sides only (SIDED): those are drawn over it as its foreground.
    fun apply(view: View, outline: Outline, density: Float) {
        apply(view.background, outline, density)
        val partial = outline.widthDp > 0 && outline.sides != BorderSides.ALL && !outline.fadesOn(view.background)
        view.foreground = if (partial) {
            SideOutlineDrawable({ view.background as? GradientDrawable }, outline, outline.widthDp * density)
        } else {
            null
        }
    }

    // A plain background (Android 10 and older, a menu over Settings) can't
    // fade: it takes the line.
    private fun Outline.fadesOn(background: Drawable?): Boolean = fades && background is BackdropDrawable

    private const val ALPHA_SHIFT = 24
    private const val RGB = 0x00FFFFFF
}
