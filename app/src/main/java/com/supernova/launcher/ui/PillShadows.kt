package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.view.isVisible
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.ShadowPainter
import com.supernova.launcher.ui.theme.SurfaceShadows

// Nebula: the shadows of a Pills menu's rows (SupernovaPopupMenu), painted in
// one pass under all of them: a pill painting its own laid it over the pill
// before it and under the see-through one after it, 4dp away. shadow: the one
// to paint now, told whether any pill shows a blur; null for none.
internal class PillShadows(
    private val content: View,
    private val pills: List<View>,
    private val cornerPx: Float,
    private val shadow: (blurs: Boolean) -> SurfaceShadows.Painted?
) : Drawable() {
    private val painter = ShadowPainter()
    private val shapes = Path()

    override fun draw(canvas: Canvas) {
        val cast = shadow(pills.any { (it.background as? BackdropDrawable)?.showsBlur == true }) ?: return
        shapes.rewind()
        pills.filter { it.parent === content && it.isVisible }.forEach { pill ->
            val round = minOf(cornerPx, pill.height / 2f)
            shapes.addRoundRect(
                pill.x, pill.y, pill.x + pill.width, pill.y + pill.height, round, round, Path.Direction.CW
            )
        }
        if (!shapes.isEmpty) painter.draw(canvas, shapes, cast, OPAQUE)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(filter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val OPAQUE = 255
    }
}
