package com.supernova.launcher.ui

import androidx.core.view.children
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

// Nebula: where in a list the apps of a letter picked beside it come to
// stand: at its top, in its middle or at its bottom. One rule for the app
// drawer (DrawerLetters.place) and the A-Z list (HomeList.letterPlace).
enum class LetterPlace {
    TOP, CENTER, BOTTOM;

    // How far under the top of the list's room the letter's rows start.
    // Rows taller than the room start at its top, with the letter in sight.
    fun lead(room: Int, rows: Int): Int {
        val spare = (room - rows).coerceAtLeast(0)
        return when (this) {
            TOP -> 0
            CENTER -> spare / 2
            BOTTOM -> spare
        }
    }

    // How far down the room the list is read, to say which letter it is at
    // as it scrolls: a letter in its place has its rows there.
    fun line(room: Int): Int = when (this) {
        TOP -> 0
        CENTER -> (room - 1).coerceAtLeast(0) / 2
        BOTTOM -> (room - 1).coerceAtLeast(0)
    }
}

// The first item of the row at y, or of the last one over it.
internal fun RecyclerView.itemAtLine(y: Int): Int {
    var top = Int.MIN_VALUE
    var at = (layoutManager as? LinearLayoutManager)?.findFirstVisibleItemPosition() ?: 0
    for (child in children) {
        if (child.top <= y && child.top > top) {
            top = child.top
            at = getChildAdapterPosition(child)
        }
    }
    return at.coerceAtLeast(0)
}
