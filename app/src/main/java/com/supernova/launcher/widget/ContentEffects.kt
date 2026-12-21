package com.supernova.launcher.widget

import android.graphics.BlendMode
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi

// Nebula: what a widget look does to the widget's content as a whole, as one
// RenderEffect (Android 12 and up): its tint, a shadow under it, and a blur
// over all of it. Another app's widget is RemoteViews, whose texts can't be
// reached one by one, so its shadow is the content's own shape, filled with
// the shadow's colour, blurred and dropped under it.
@RequiresApi(Build.VERSION_CODES.S)
object ContentEffects {

    // density: px per dp of the shadow, where it is drawn (a preview's is
    // smaller). Null for nothing to do.
    fun of(tint: Int?, shadow: WidgetShadow?, blurPx: Float, density: Float): RenderEffect? {
        val tinted = tint?.let {
            RenderEffect.createColorFilterEffect(PorterDuffColorFilter(it, PorterDuff.Mode.SRC_ATOP))
        }
        val shaded = shadow?.takeIf { it.shown }?.let { under(it, density, tinted) } ?: tinted
        if (blurPx <= 0f) return shaded
        return if (shaded == null) {
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        } else {
            RenderEffect.createBlurEffect(blurPx, blurPx, shaded, Shader.TileMode.CLAMP)
        }
    }

    // The content (tinted, or as it is) over its shadow.
    private fun under(shadow: WidgetShadow, density: Float, content: RenderEffect?): RenderEffect {
        val radius = shadow.radiusPx(density)
        val silhouette = RenderEffect.createColorFilterEffect(
            PorterDuffColorFilter(shadow.argb(), PorterDuff.Mode.SRC_IN)
        )
        val blurred = RenderEffect.createBlurEffect(radius, radius, silhouette, Shader.TileMode.DECAL)
        val drop = shadow.dropPx(density)
        val dropped = RenderEffect.createOffsetEffect(shadow.way.across(drop), shadow.way.down(drop), blurred)
        return RenderEffect.createBlendModeEffect(dropped, content ?: same(), BlendMode.SRC_OVER)
    }

    // The content as it is, as an effect to blend with.
    private fun same(): RenderEffect = RenderEffect.createOffsetEffect(0f, 0f)
}
