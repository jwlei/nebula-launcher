package com.jwlei.nebula.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.withStyledAttributes
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.marginEnd
import androidx.core.view.marginStart
import com.jwlei.nebula.R
import kotlin.math.max

// Nebula (#38): a row's title, its first child, and its value at the end: the
// last child, with whatever stands before it (a swatch, an icon, Reset). They
// share one line, the title wrapping between its words in what the value
// leaves. Where that would break a word of the title, or the value is cut, the
// value takes a line of its own under the title, what stood before it still
// before it; a button (Reset) stays by the title. The first child may be a
// column whose first text is the title.
class TitleValueRow(context: Context, attrs: AttributeSet) : ViewGroup(context, attrs) {

    // Kept from a line of text to the next, and above and below the two.
    private var underGap = 0
    private var underPadding = 0

    // Text on one baseline, rather than each in the middle of the row.
    private var onBaseline = false
    private var under = false

    init {
        context.withStyledAttributes(attrs, R.styleable.TitleValueRow) {
            underGap = getDimensionPixelSize(R.styleable.TitleValueRow_underGap, 0)
            underPadding = getDimensionPixelSize(R.styleable.TitleValueRow_underPadding, 0)
            onBaseline = getBoolean(R.styleable.TitleValueRow_onBaseline, false)
        }
    }

    private val head: View get() = getChildAt(0)
    private val ends: List<View> get() = children.drop(1).filterNot { it.isGone }.toList()

    // What each line has where the value is under the title.
    private val titleLine: List<View> get() = listOf(head) + ends.filter { it.isClickable }
    private val valueLine: List<View> get() = ends.filterNot { it.isClickable }

    // Where the title's words start, after its glyph if it has one.
    private val textStart: Int get() = titleText()?.compoundPaddingStart ?: 0

    private fun titleText(): TextView? = head as? TextView ?: (head as? ViewGroup)?.getChildAt(0) as? TextView

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val room = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        under = !measureBeside(room) && valueLine.isNotEmpty()
        if (under) measureUnder(room)
        val content = if (under) underHeight() + 2 * underPadding else besideHeight()
        val height = max(content + paddingTop + paddingBottom, suggestedMinimumHeight)
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    // False where the two don't fit side by side.
    private fun measureBeside(room: Int): Boolean {
        (listOfNotNull(titleText()) + ends).forEach { it.breakAnewIn(this) }
        ends.forEach { measureEnd(it, room, MeasureSpec.AT_MOST) }
        val left = room - ends.sumOf(::widthWithMargins)
        head.measure(exactly(left.coerceAtLeast(0)), ANY)
        val texts = listOfNotNull(titleText()) + ends.filterIsInstance<TextView>()
        return ends.isEmpty() || left > 0 && texts.all(::isWhole)
    }

    // The value has the rest of its line, so an arrow in it stays at the end.
    private fun measureUnder(room: Int) {
        head.measure(exactly((room - titleLine.drop(1).sumOf(::widthWithMargins)).coerceAtLeast(0)), ANY)
        val before = valueLine.dropLast(1)
        val left = room - textStart - before.sumOf(::widthWithMargins) + valueLine.first().marginStart
        measureEnd(valueLine.last(), left, MeasureSpec.EXACTLY)
    }

    private fun underHeight(): Int = tallest(titleLine) + underGap + tallest(valueLine)

    private fun besideHeight(): Int {
        val shown = listOf(head) + ends
        if (!onBaseline) return tallest(shown)
        val above = shown.maxOf { it.baseline }
        return max(tallest(shown), above + shown.maxOf { it.measuredHeight - it.baseline })
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val inside = height - paddingTop - paddingBottom
        if (under) {
            val top = paddingTop + (inside - underHeight()) / 2
            val next = top + tallest(titleLine) + underGap
            place(titleLine, paddingStart) { top + (tallest(titleLine) - it.measuredHeight) / 2 }
            place(valueLine, paddingStart + textStart - valueLine.first().marginStart) {
                next + (tallest(valueLine) - it.measuredHeight) / 2
            }
        } else {
            val above = if (onBaseline) (listOf(head) + ends).maxOf { it.baseline } else 0
            place(listOf(head) + ends, paddingStart) {
                paddingTop + if (onBaseline) above - it.baseline else (inside - it.measuredHeight) / 2
            }
        }
    }

    // One after the other from `from`, which is from the start edge, the right
    // one in a right-to-left language.
    private fun place(views: List<View>, from: Int, topOf: (View) -> Int) {
        var start = from
        views.forEach { view ->
            start += view.marginStart
            val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - start - view.measuredWidth else start
            val top = topOf(view)
            view.layout(left, top, left + view.measuredWidth, top + view.measuredHeight)
            start += view.measuredWidth + view.marginEnd
        }
    }

    override fun generateLayoutParams(attrs: AttributeSet): LayoutParams = MarginLayoutParams(context, attrs)
}

private const val ANY = MeasureSpec.UNSPECIFIED

private fun exactly(width: Int) = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)

private fun tallest(views: List<View>): Int = views.maxOfOrNull { it.measuredHeight } ?: 0

private fun widthWithMargins(view: View): Int = view.marginStart + view.measuredWidth + view.marginEnd

// By the size its layout names (an icon's), else in the width that is free.
private fun measureEnd(view: View, room: Int, mode: Int) {
    val own = view.layoutParams
    val free = (room - view.marginStart - view.marginEnd).coerceAtLeast(0)
    view.measure(
        if (own.width > 0) exactly(own.width) else MeasureSpec.makeMeasureSpec(free, mode),
        if (own.height > 0) exactly(own.height) else ANY
    )
}

// Before a row measures a text and asks isWhole: a view remembers the size it
// had at a width and doesn't break its lines again, so they would be read as
// another width left them. With what the text is in, up to the row.
internal fun View.breakAnewIn(row: View) =
    generateSequence(this) { it.parent as? View }.takeWhile { it !== row }.forEach(View::forceLayout)

internal fun isWhole(view: TextView): Boolean {
    val layout = view.layout ?: return true
    val lines = 0 until layout.lineCount
    return lines.none { layout.getEllipsisCount(it) > 0 } &&
        !WordBreaks.any(layout.text, lines.map(layout::getLineEnd))
}

object WordBreaks {
    // Whether a line ends inside a word. Japanese and Chinese write no spaces,
    // so theirs may at any letter, and any of those counts as one.
    fun any(text: CharSequence, lineEnds: List<Int>): Boolean = lineEnds.any { end ->
        end in 1 until text.length && text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit()
    }
}
