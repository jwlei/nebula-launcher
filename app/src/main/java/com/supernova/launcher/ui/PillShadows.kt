package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Path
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
    private val content: MenuRows,
    private val pills: List<View>,
    private val cornerPx: Float,
    private val shadow: (blurs: Boolean) -> SurfaceShadows.Painted?
) : PlainDrawable() {
    private val painter = ShadowPainter()
    private val shapes = Path()

    override fun draw(canvas: Canvas) {
        val cast = shadow(pills.any { (it.background as? BackdropDrawable)?.showsBlur == true }) ?: return
        val moving = content.cascade
        val (still, coming) = pills.filter { it.parent === content && it.isVisible }
            .partition { moving == null || moving.shown(it) >= 1f }
        shapes.rewind()
        still.forEach { add(it) }
        if (!shapes.isEmpty) painter.draw(canvas, shapes, cast, OPAQUE)
        // As the menu opens, each on its way in with its own pill.
        for (pill in coming) {
            val shown = moving?.shown(pill) ?: 1f
            shapes.rewind()
            add(pill, moving?.shift(shown) ?: 0f)
            painter.draw(canvas, shapes, cast, (OPAQUE * shown).toInt())
        }
    }

    private fun add(pill: View, down: Float = 0f) {
        val round = minOf(cornerPx, pill.height / 2f)
        val top = pill.y + down
        shapes.addRoundRect(pill.x, top, pill.x + pill.width, top + pill.height, round, round, Path.Direction.CW)
    }

    private companion object {
        const val OPAQUE = 255
    }
}
