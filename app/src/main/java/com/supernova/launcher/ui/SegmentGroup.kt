package com.supernova.launcher.ui

import android.content.Context
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.descendants
import androidx.core.view.isGone
import com.google.android.material.button.MaterialButtonToggleGroup
import kotlin.math.ceil

// Nebula: a row of segments that shows every label whole in any language (#38):
// equal widths while the longest label fits one, else each as wide as its label
// asks for, else all of them in the smaller text that fits.
class SegmentGroup(context: Context, attrs: AttributeSet) : MaterialButtonToggleGroup(context, attrs) {

    private val fitter = LabelFitter(this)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        fitter.fit(widthMeasureSpec)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

// The same for a row of plain labels, or of cells with a label in each. As wide
// as its content, the labels have their own widths while there is room.
class LabelRow @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val fitter = LabelFitter(this)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        fitter.fit(widthMeasureSpec)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

private class LabelFitter(private val row: LinearLayout) {

    // The labels' own size, before any shrinking.
    private var fullSize = 0f
    private val paint = TextPaint()

    // Before the row measures its cells.
    fun fit(widthMeasureSpec: Int) {
        val cells = row.children.filterNot { it.isGone }
            .mapNotNull { cell -> labelIn(cell)?.let { cell to it } }.toList()
        val taken = row.paddingLeft + row.paddingRight + cells.sumOf { (cell, _) -> marginsOf(cell) }
        val room = MeasureSpec.getSize(widthMeasureSpec) - taken
        if (room <= 0 || cells.isEmpty()) return
        if (fullSize == 0f) fullSize = cells.first().second.textSize
        // A pixel over, for the rounding of the shares.
        val sides = cells.map { (_, label) -> label.paddingLeft + label.paddingRight + 1 }
        val fit = SegmentFit.of(sides, room) { scale -> cells.map { (_, label) -> widthOf(label, fullSize * scale) } }
        val filled = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY
        cells.forEachIndexed { index, (cell, label) ->
            val size = fullSize * fit.textScale
            if (label.textSize != size) label.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
            val params = cell.layoutParams as LinearLayout.LayoutParams
            params.width = if (filled) 0 else ViewGroup.LayoutParams.WRAP_CONTENT
            params.weight = if (filled) fit.shares[index] else 0f
        }
    }

    private fun labelIn(cell: View): TextView? =
        cell as? TextView ?: (cell as? ViewGroup)?.descendants?.filterIsInstance<TextView>()?.firstOrNull()

    // As drawn: in capitals where the label is.
    private fun widthOf(label: TextView, size: Float): Float {
        val shown = label.transformationMethod?.getTransformation(label.text, label) ?: label.text
        paint.set(label.paint)
        paint.textSize = size
        return paint.measureText(shown.toString())
    }

    // Not the toggle group's own, which lay a segment's line over the next's.
    private fun marginsOf(cell: View): Int = (cell.layoutParams as ViewGroup.MarginLayoutParams)
        .run { leftMargin.coerceAtLeast(0) + rightMargin.coerceAtLeast(0) }
}

// Each segment's share of the row, and what its text is scaled by.
data class SegmentFit(val shares: List<Float>, val textScale: Float) {
    companion object {
        // `sides` the padding of each, `widthsAt` the labels' widths at a
        // scale: letters are rounded at each size, so half the size is not
        // half the width.
        fun of(sides: List<Int>, room: Int, widthsAt: (Float) -> List<Float>): SegmentFit {
            fun wantedAt(scale: Float) = widthsAt(scale).zip(sides) { text, side -> ceil(text) + side }
            val wanted = wantedAt(1f)
            val spare = room - wanted.sum()
            return when {
                wanted.max() * wanted.size <= room -> SegmentFit(wanted.map { 1f }, 1f)
                spare >= 0 -> SegmentFit(wanted.map { it + spare / wanted.size }, 1f)
                else -> {
                    val scale = generateSequence(1f - STEP) { it - STEP }.takeWhile { it > MIN_SCALE }
                        .firstOrNull { wantedAt(it).sum() <= room } ?: MIN_SCALE
                    SegmentFit(wantedAt(scale), scale)
                }
            }
        }

        private const val MIN_SCALE = 0.6f
        private const val STEP = 0.02f
    }
}
