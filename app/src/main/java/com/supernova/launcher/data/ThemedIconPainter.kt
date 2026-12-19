package com.supernova.launcher.data

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable

// Draws an icon's themed look in the plate and glyph colours: its shipped
// monochrome layer, or one generated from its picture (see ThemedGlyph).
// Nebula: with the plate left off (ThemedTint.bare), the glyph alone, fitted
// to the icon by its drawn pixels (see BareGlyph).
// `bareSize` is how much of the icon such a glyph spans.
internal class ThemedIconPainter(
    private val resources: Resources,
    private val tint: ThemedTint,
    private val bareSize: Float = BareGlyphs.FITTED_SIZE
) {

    // Any icon's themed look: its monochrome layer in the themed colours
    // when it ships one, else the glyph `pick` reads off its picture (see
    // ThemedGlyph); null when `pick` finds none.
    fun themedLayer(icon: Drawable, pick: (IntArray, Int, Int) -> IntArray?): Drawable? {
        val mono = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            (icon as? AdaptiveIconDrawable)?.monochrome
        } else {
            null
        }
        val fg = if (mono != null) {
            (mono.constantState?.newDrawable()?.mutate() ?: mono).apply { setTint(tint.glyph) }
        } else {
            generatedGlyph(icon, pick) ?: return null
        }
        return if (tint.bare) bare(fg) else AdaptiveIconDrawable(ThemedPlate(tint.plate), fg)
    }

    // Lets `pick` choose a glyph's alpha off the icon's foreground (see
    // iconPixels) and draws it in the themed glyph colour.
    private fun generatedGlyph(icon: Drawable, pick: (IntArray, Int, Int) -> IntArray?): Drawable? {
        val alpha = pick(iconPixels(icon, withBackground = false), GLYPH_PX, GLYPH_PX) ?: return null
        val rgb = tint.glyph and RGB_BITS
        return pixelsDrawable(IntArray(alpha.size) { (alpha[it] shl ALPHA_SHIFT) or rgb }, glyphScale(icon))
    }

    // An icon with no glyph to read, its whole picture in the themed
    // colours on the themed plate (see ThemedGlyph.tinted). A background of
    // one plain colour (RAR's white) is left out: the plate stands in for it.
    fun tintedCopy(icon: Drawable): Drawable {
        val back = (icon as? AdaptiveIconDrawable)?.background
        val plainBack = back != null && ThemedGlyph.isPlain(layersPixels(listOf(back), inset = 0))
        val picture = iconPixels(icon, withBackground = !plainBack)
        if (tint.bare) return bareCopy(picture)
        return AdaptiveIconDrawable(
            ThemedPlate(tint.plate),
            pixelsDrawable(ThemedGlyph.tinted(picture, tint.plate, tint.glyph), glyphScale(icon))
        )
    }

    // Nebula: a glyph with no plate, placed by the box around its drawn
    // pixels as read on the glyph canvas (BareGlyphs.fit); null when it
    // draws nothing.
    private fun bare(glyph: Drawable): Drawable? {
        val pixels = layersPixels(listOf(glyph), inset = 0)
        val alpha = IntArray(pixels.size) { pixels[it] ushr ALPHA_SHIFT }
        return BareGlyphs.fit(alpha, GLYPH_PX, GLYPH_PX, bareSize)?.let { BareGlyph(glyph, it) }
    }

    // Nebula: a picture with no glyph and no plate: its lightness as the
    // glyph colour's opacity (BareGlyphs.tinted), cut to the part an icon
    // shape shows, with rounded corners, so a picture that fills its canvas
    // doesn't come out a hard square.
    private fun bareCopy(picture: IntArray): Drawable {
        val tinted = Bitmap.createBitmap(
            BareGlyphs.tinted(picture, tint.glyph), GLYPH_PX, GLYPH_PX, Bitmap.Config.ARGB_8888
        )
        val inset = GLYPH_PX * SHOWN_INSET
        val side = GLYPH_PX - 2 * inset
        val cut = createBitmap(side.toInt(), side.toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(tinted, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply { setTranslate(-inset, -inset) })
            }
        }
        val corner = side * BARE_CORNER
        Canvas(cut).drawRoundRect(RectF(0f, 0f, side, side), corner, corner, paint)
        tinted.recycle()
        val drawn = cut.toDrawable(resources)
        return bare(drawn) ?: drawn
    }

    // The icon's picture on the adaptive icon's full canvas: its foreground
    // (with its background too, for `withBackground`), or the whole legacy
    // icon, inset toward the safe zone so the mask doesn't crop it.
    private fun iconPixels(icon: Drawable, withBackground: Boolean): IntArray {
        val adaptive = icon as? AdaptiveIconDrawable
            ?: return layersPixels(listOf(icon), inset = (GLYPH_PX * LEGACY_INSET).toInt())
        val layers = listOfNotNull(adaptive.background.takeIf { withBackground }, adaptive.foreground)
        return layersPixels(layers, inset = 0)
    }

    private fun layersPixels(layers: List<Drawable>, inset: Int): IntArray {
        val size = GLYPH_PX
        val picture = createBitmap(size, size)
        val canvas = Canvas(picture)
        layers.forEach {
            it.setBounds(inset, inset, size - inset, size - inset)
            it.draw(canvas)
        }
        val pixels = IntArray(size * size).also { picture.getPixels(it, 0, size, 0, 0, size, size) }
        picture.recycle()
        return pixels
    }

    // A legacy icon is read at the size its tile and ink are judged at, then
    // drawn smaller: read off, it spans nine tenths of the system shape and
    // lost its corners to it. Drawn at this scale a square one clears a round
    // mask and sits near the size of a shipped monochrome glyph.
    // Nebula: a bare glyph is sized by its drawn pixels instead (bare), so it
    // is kept at the size it was read, with no detail lost to shrinking it.
    private fun glyphScale(icon: Drawable): Float =
        if (icon is AdaptiveIconDrawable || tint.bare) 1f else LEGACY_GLYPH_SCALE

    private fun pixelsDrawable(pixels: IntArray, scale: Float): Drawable {
        val read = Bitmap.createBitmap(pixels, GLYPH_PX, GLYPH_PX, Bitmap.Config.ARGB_8888)
        if (scale == 1f) return read.toDrawable(resources)
        val drawn = createBitmap(GLYPH_PX, GLYPH_PX)
        val inset = GLYPH_PX * (1f - scale) / 2f
        Canvas(drawn).drawBitmap(
            read, null, RectF(inset, inset, GLYPH_PX - inset, GLYPH_PX - inset),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        read.recycle()
        return drawn.toDrawable(resources)
    }

    private companion object {
        // An ARGB int's alpha byte, and its colour without it.
        const val ALPHA_SHIFT = 24
        const val RGB_BITS = 0xFFFFFF

        // Generated themed icons: the canvas they're read off and drawn at,
        // how far a legacy icon sits in from its edges when read, and how
        // much smaller it is then drawn.
        const val GLYPH_PX = 192
        const val LEGACY_INSET = 0.2f
        const val LEGACY_GLYPH_SCALE = 0.8f

        // Nebula: 18dp of the 108dp canvas on each side lies outside every
        // icon shape; a bare tinted picture is cut to the rest, its corners
        // rounded by this share of its side.
        const val SHOWN_INSET = 18f / 108f
        const val BARE_CORNER = 0.25f
    }
}
