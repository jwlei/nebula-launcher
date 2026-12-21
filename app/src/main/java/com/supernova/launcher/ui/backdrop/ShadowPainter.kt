package com.supernova.launcher.ui.backdrop

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.graphics.withSave
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShadows

// Nebula: a surface's own shadow (SurfaceShadows.Painted), painted round its
// shape and never under it, so a see-through or blurred surface shows no
// shade through itself, as an elevation shadow does. Skia blurs a rounded
// shape from a cached profile, so it costs no bitmap per frame. It reaches
// past the view's bounds, so the view's parent must not clip its children.
internal class ShadowPainter {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var blurPx = 0f

    // alpha: the drawable's own (0-255), which fades the shadow with it.
    fun draw(canvas: Canvas, shape: Path, shadow: SurfaceShadows.Painted, alpha: Int) {
        if (shadow.blurPx <= 0f) return
        if (shadow.blurPx != blurPx) {
            blurPx = shadow.blurPx
            paint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        paint.color = shadow.color
        paint.alpha = (shadow.color ushr ALPHA_SHIFT) * alpha / OPAQUE
        canvas.withSave {
            clipOutPath(shape)
            translate(shadow.dxPx, shadow.dyPx)
            drawPath(shape, paint)
        }
    }

    private companion object {
        const val ALPHA_SHIFT = 24
        const val OPAQUE = 255
    }
}

// Nebula: a surface view's own shadow put on its background: one that can
// paint it (BackdropDrawable), a plain shape made one as Backdrop.apply
// makes it for a blur; null takes it off. Made one here, it draws no picture
// where the surface draws none itself (BackdropStrength.picture: blur off,
// or the drawer dock on the drawer's), as a plain shape didn't. Before
// SurfaceBorder.apply, which lays the stroke a plain shape's copy leaves.
object CastShadow {

    fun on(view: View, surface: SurfaceId, shadow: SurfaceShadows.Painted?, prefs: LauncherPrefs) {
        val drawable = when (val plain = view.background) {
            is BackdropDrawable -> plain
            is GradientDrawable -> plain.takeIf { shadow != null && it.javaClass == GradientDrawable::class.java }
                ?.let { BackdropDrawable.from(it, surface) }
                ?.also { if (BackdropStrength.picture(prefs, surface) == 0) it.strength = 0 }
                ?.also { view.background = it }
            else -> null
        }
        drawable?.shadow = shadow
    }

    // The surface's shadow as its settings have it, in this view's pixels;
    // none while its built-in lift stands in.
    fun painted(view: View, prefs: LauncherPrefs, surface: SurfaceId): SurfaceShadows.Painted? =
        SurfaceShadows.painted(SurfaceShadows.of(prefs, surface), view.resources.displayMetrics.density)

    // A new shape for the surface: one that paints the shadow, and draws no
    // picture, where it has one; else a plain one.
    fun shape(surface: SurfaceId, shadow: SurfaceShadows.Painted?): GradientDrawable =
        shadow?.let { painted ->
            BackdropDrawable(surface).apply {
                strength = 0
                this.shadow = painted
            }
        } ?: GradientDrawable()
}
