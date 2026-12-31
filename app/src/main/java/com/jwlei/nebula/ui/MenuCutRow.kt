package com.jwlei.nebula.ui

import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.marginBottom
import androidx.core.view.marginTop

// Nebula: how tall a long-press menu with too many rows is made with the Cut
// row hint (MenuHintLook.CUT_ROW): up to a row less than its room, so that it
// ends halfway through one. In pixels.
internal object MenuCutRow {

    // rows: each one's top and foot, and content: all of them with their
    // padding. room: the most the menu may take. scrolled: how far down it
    // stands. least: one lower than this is no use, and keeps its room.
    fun height(rows: List<IntRange>, content: Int, room: Int, scrolled: Int, least: Int): Int {
        val from = scrolled.coerceIn(0, (content - room).coerceAtLeast(0))
        // It fits, or stands at its end: nothing below to hint at.
        if (from + room >= content) return room
        return rows.map { (it.first + it.last) / 2 - from }.lastOrNull { it in least..room } ?: room
    }

    // A row's top in all, the menu's rows, once measured: in a card or on
    // tiles too.
    fun top(row: View, all: View): Int {
        if (row === all) return 0
        val group = row.parent as ViewGroup
        // In a row of icons nothing stands over another.
        val beside = group is LinearLayout && group.orientation == LinearLayout.HORIZONTAL
        val over = group.children.takeWhile { it !== row && !beside }.filterNot { it.isGone }
            .sumOf { it.marginTop + it.measuredHeight + it.marginBottom }
        return top(group, all) + group.paddingTop + over + row.marginTop
    }

    // Where the menu's rows are once measured, those in a card or on tiles
    // too, but for the rules and gaps between them.
    fun rows(group: LinearLayout, top: Int = 0): List<IntRange> {
        var y = top + group.paddingTop
        return group.children.filterNot { it.isGone }.flatMap { child ->
            y += child.marginTop
            val at = y
            y += child.measuredHeight + child.marginBottom
            when {
                child is LinearLayout && child.orientation == LinearLayout.VERTICAL -> rows(child, at)
                child is ViewGroup -> listOf(at..at + child.measuredHeight)
                else -> emptyList()
            }
        }.toList()
    }
}
