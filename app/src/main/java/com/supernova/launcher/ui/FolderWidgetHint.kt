package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.View
import androidx.recyclerview.widget.RecyclerView

// Nebula: a small arrow at each edge of a Folder widget's icons that has more
// of them past it (FolderWidgetSettings.scrollHint). Laid over the list, not
// drawn in it: the list fades out whatever it draws at those edges.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderWidgetHint(context: Context, private val list: RecyclerView) : View(context) {

    private val unit = resources.displayMetrics.density
    private val arrow = HintArrow(unit)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        // The list's own way of saying it scrolled: its scroll listeners are
        // cleared with each new layout (FolderWidgetScroll.lay).
        list.setOnScrollChangeListener { _, _, _, _, _ -> invalidate() }
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> invalidate() }
    }

    fun wear(text: Int) {
        arrow.color = text
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val edge = EDGE_DP * unit
        val x = width / 2f
        val y = height / 2f
        if (list.canScrollVertically(1)) arrow.draw(canvas, x, height - edge, HintArrow.DOWN)
        if (list.canScrollVertically(-1)) arrow.draw(canvas, x, edge, HintArrow.UP)
        if (list.canScrollHorizontally(1)) arrow.draw(canvas, width - edge, y, HintArrow.RIGHT)
        if (list.canScrollHorizontally(-1)) arrow.draw(canvas, edge, y, HintArrow.LEFT)
    }

    private companion object {
        // From the edge to the arrow's middle: inside the fade.
        const val EDGE_DP = 6f
    }
}
