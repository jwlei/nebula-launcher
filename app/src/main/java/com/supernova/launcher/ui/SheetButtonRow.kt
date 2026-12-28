package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.core.content.withStyledAttributes
import com.supernova.launcher.R

// Nebula: the buttons at the foot of a sheet, whatever their language and font
// size make of their widths (#38). In one line they stand at the end, the main
// one last, and with firstApart the first one at the start. Where that is wider
// than the sheet they wrap, filled from the main one back, so the main one keeps
// its corner and the others go on the lines above it.
class SheetButtonRow(context: Context, attrs: AttributeSet) : ViewGroup(context, attrs) {

    private val gap = resources.getDimensionPixelSize(R.dimen.space_sm)
    private var firstApart = false
    private var lines: List<List<View>> = emptyList()

    init {
        context.withStyledAttributes(attrs, R.styleable.SheetButtonRow) {
            firstApart = getBoolean(R.styleable.SheetButtonRow_firstApart, false)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val room = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val shown = (0 until childCount).map(::getChildAt).filter { it.visibility != GONE }
        val inRoom = MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST)
        shown.forEach { measureChild(it, inRoom, heightMeasureSpec) }
        lines = ButtonLines.of(shown.map { it.measuredWidth }, room, gap).map { line -> line.map(shown::get) }
        val height = lines.sumOf(::heightOf) + paddingTop + paddingBottom
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var top = paddingTop
        lines.forEach { line ->
            val height = heightOf(line)
            var end = width - paddingEnd
            line.asReversed().forEach { button ->
                val apart = firstApart && button === getChildAt(0)
                val start = if (apart) paddingStart else end - button.measuredWidth
                place(button, start, top + (height - button.measuredHeight) / 2)
                end = start - gap
            }
            top += height
        }
    }

    private fun heightOf(line: List<View>): Int = line.maxOf { it.measuredHeight }

    // `start` is from the start edge, the right one in a right-to-left language.
    private fun place(button: View, start: Int, top: Int) {
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val left = if (rtl) width - start - button.measuredWidth else start
        button.layout(left, top, left + button.measuredWidth, top + button.measuredHeight)
    }
}

object ButtonLines {
    // The buttons' indices line by line, top to bottom, as few lines as hold
    // them in `room`, filled from the last button back.
    fun of(widths: List<Int>, room: Int, gap: Int): List<List<Int>> {
        val lines = mutableListOf<List<Int>>()
        var line = emptyList<Int>()
        var used = 0
        widths.indices.reversed().forEach { index ->
            val wanted = widths[index] + if (line.isEmpty()) 0 else gap
            if (line.isNotEmpty() && used + wanted > room) {
                lines.add(0, line)
                line = emptyList()
                used = 0
            }
            used += widths[index] + if (line.isEmpty()) 0 else gap
            line = listOf(index) + line
        }
        if (line.isNotEmpty()) lines.add(0, line)
        return lines
    }
}
