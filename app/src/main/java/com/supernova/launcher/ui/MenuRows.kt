package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.view.View
import android.widget.LinearLayout
import androidx.core.graphics.withTranslation

// Nebula: the long-press menu's rows, and a group of them on a card or tiles
// of its own, which draws them where a cascade has them as the menu opens.
internal class MenuRows(context: Context) : LinearLayout(context) {

    init {
        orientation = VERTICAL
    }

    // Null but while the menu opens.
    var cascade: MenuCascade? = null
        set(value) {
            field = value
            invalidate()
        }

    override fun drawChild(canvas: Canvas, child: View, drawingTime: Long): Boolean {
        val moving = cascade?.takeIf { it.shown(child) < 1f } ?: return super.drawChild(canvas, child, drawingTime)
        val shown = moving.shown(child)
        val round = EDGE_DP * resources.displayMetrics.density
        var more = false
        canvas.withTranslation(y = moving.shift(shown)) {
            saveLayerAlpha(
                child.left - round, child.top - round, child.right + round, child.bottom + round,
                (OPAQUE * shown).toInt()
            )
            more = super.drawChild(this, child, drawingTime)
        }
        return more
    }

    private companion object {
        const val OPAQUE = 255

        // A pill's faded border starts a little outside it.
        const val EDGE_DP = 12
    }
}
