package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.roundToInt

// Nebula: the short thin line in a letter between the rows that go first and the
// ones that follow by name (LetterGroups.Arranged.restAt). It is drawn on
// the edge the two rows share and takes no room, so nothing moves with it on.
// at: whether the item at that place in the list is the first of the rest.
class RestLine(context: Context, private val at: (Int) -> Boolean) : RecyclerView.ItemDecoration() {

    // The list's text colour; the line is a faint shade of it.
    var color: Int = 0

    private val paint = Paint()
    private val length = context.dp(LENGTH_DP)
    private val thick = context.dp(THICK_DP)

    // Under the rows, which are clear there: over them it would stay as they
    // fade at the list's ends.
    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        // Its rows are on the move without it (GridItems).
        if (PageItems.of(parent)?.moving == true) return
        val room = parent.width - parent.paddingLeft - parent.paddingRight
        val long = minOf(length, room.toFloat())
        val middle = parent.paddingLeft + (room - long) / 2
        parent.children.filter { child ->
            val position = parent.getChildAdapterPosition(child)
            position != RecyclerView.NO_POSITION && at(position)
        }.forEach { child ->
            val top = child.top + child.translationY - thick / 2
            val start = nameStart(child, long) ?: middle
            paint.color = color
            paint.alpha = (paint.alpha * SHADE * child.alpha).roundToInt()
            canvas.drawRect(start, top, start + long, top + thick, paint)
        }
    }

    companion object {
        // A mark, not a border across the list.
        const val LENGTH_DP = 120f
        const val THICK_DP = 1f

        // How much of the text's colour the line has.
        const val SHADE = 0.22f

        // Where a line this long starts, to begin where the row's name does:
        // in a list, where the name is beside its icon and the last thing in
        // the row. Null for a grid's tile: there the line is in the middle.
        fun nameStart(row: View, long: Float): Float? {
            val name = (row as? LinearLayout)?.takeIf { it.orientation == LinearLayout.HORIZONTAL }
                ?.children?.lastOrNull { it.isVisible } ?: return null
            // An Arabic or Hebrew name begins at the right of its room.
            val fromRight = (name as? TextView)?.layout?.getParagraphDirection(0) == Layout.DIR_RIGHT_TO_LEFT
            val left = (name.left + name.paddingLeft).toFloat()
            val start = if (fromRight) maxOf(left, name.right - name.paddingRight - long) else left
            return row.left + start
        }
    }
}
