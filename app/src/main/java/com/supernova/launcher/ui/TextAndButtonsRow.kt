package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.isGone

// Nebula: a line of text, its first child, with buttons at the far end: the
// drawer's private space bar and its section header. The text had only what
// the buttons left, which with long words for them (Russian, German) or a
// large font was a letter to a line, or nothing. Where they don't fit side by
// side the buttons go under the text, on as many lines as they need.
class TextAndButtonsRow @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    // The children shown, line by line, as last measured.
    private var lines: List<List<View>> = emptyList()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val shown = children.filterNot { it.isGone }.toList()
        shown.forEach { measureChild(it, widthMeasureSpec, heightMeasureSpec) }
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val room = width - paddingLeft - paddingRight
        lines = split(room, shown.map { it.measuredWidth }).map { line -> line.map(shown::get) }
        val height = lines.sumOf { heightOf(it) } + paddingTop + paddingBottom
        setMeasuredDimension(width, resolveSize(maxOf(height, suggestedMinimumHeight), heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var top = paddingTop
        lines.forEachIndexed { index, line ->
            val height = heightOf(line)
            val buttons = if (index == 0) line.drop(1) else line
            if (index == 0) place(line.first(), paddingLeft, top, height)
            var left = r - l - paddingRight - buttons.sumOf { it.measuredWidth }
            for (button in buttons) {
                place(button, left, top, height)
                left += button.measuredWidth
            }
            top += height
        }
    }

    private fun heightOf(line: List<View>): Int = line.maxOf { it.measuredHeight }

    // Centered in its line's height.
    private fun place(view: View, left: Int, top: Int, height: Int) {
        val y = top + (height - view.measuredHeight) / 2
        view.layout(left, y, left + view.measuredWidth, y + view.measuredHeight)
    }

    companion object {
        // Which of the widths share a line, by index, the text's first: all
        // of them where they fit, else the text alone and the buttons from
        // the next line on.
        internal fun split(room: Int, widths: List<Int>): List<List<Int>> = when {
            widths.isEmpty() -> emptyList()
            widths.sum() <= room -> listOf(widths.indices.toList())
            else -> wrapped(room, widths)
        }

        private fun wrapped(room: Int, widths: List<Int>): List<List<Int>> {
            val lines = mutableListOf(mutableListOf(0))
            var taken = room
            for (index in 1 until widths.size) {
                if (taken + widths[index] > room) {
                    lines.add(mutableListOf())
                    taken = 0
                }
                lines.last().add(index)
                taken += widths[index]
            }
            return lines
        }
    }
}
