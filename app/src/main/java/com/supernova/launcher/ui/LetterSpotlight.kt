package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.roundToInt

// Nebula: while a finger is on the letter column, the drawer's list with every
// item but those of its letter faint (DrawerLetters.fadeOthers). Drawn over the
// rows, in the layer the list's edges fade in (EdgeFadeRecyclerView): it takes
// some of them away, so what is behind the list shows and no row is changed.
class LetterSpotlight {

    // The letter's items, by their places in the list.
    var rows: List<IntRange> = emptyList()

    // 0 with nothing faint, 1 with the others as faint as they get.
    var amount = 0f

    val on: Boolean get() = amount > 0f && rows.isNotEmpty()

    private val paint by lazy { Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) } }

    fun draw(canvas: Canvas, list: RecyclerView) {
        paint.alpha = (amount * TAKEN * OPAQUE).roundToInt()
        list.children.filterNot { lit(list.getChildAdapterPosition(it)) }.forEach { row ->
            canvas.drawRect(row.x, row.y, row.x + row.width, row.y + row.height, paint)
        }
    }

    fun lit(position: Int): Boolean = rows.any { position in it }

    private companion object {
        // How much of the other rows goes: enough to stand back, and still
        // there to be seen passing.
        const val TAKEN = 0.75f
        const val OPAQUE = 255
    }
}
