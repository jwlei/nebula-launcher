package com.supernova.launcher.ui

import kotlin.math.abs

// Nebula: where the drawer's tabs go in several rows (DrawerTabFit.ROWS), as
// arithmetic: each row takes the tabs that fit it, in the bar's order.
// room: the bar's width; height: a row's.
internal class TabRows(
    val room: Int,
    val height: Int,
    private val centered: Boolean,
    private val rtl: Boolean
) {
    // Whether a bar measured so has these rows: they are kept from one
    // measure to the next (DrawerTabs.rowsIn).
    fun isFor(room: Int, height: Int, centered: Boolean, rtl: Boolean): Boolean =
        room == this.room && height == this.height && centered == this.centered && rtl == this.rtl

    data class Spot(val left: Int, val top: Int)

    // The indexes in each row. A tab wider than the bar has a row to itself.
    fun rows(widths: List<Int>): List<IntRange> {
        val rows = mutableListOf<IntRange>()
        var first = 0
        var used = 0
        widths.forEachIndexed { i, width ->
            if (i > first && used + width > room) {
                rows += first until i
                first = i
                used = 0
            }
            used += width
        }
        if (widths.isNotEmpty()) rows += first..widths.lastIndex
        return rows
    }

    fun place(widths: List<Int>): List<Spot> = rows(widths).flatMapIndexed { row, tabs ->
        val spare = (room - tabs.sumOf { widths[it] }).coerceAtLeast(0)
        var start = if (centered) spare / 2 else 0
        tabs.map { i ->
            val left = if (rtl) room - start - widths[i] else start
            start += widths[i]
            Spot(left, row * height)
        }
    }

    // The held tab let go at a place in `slots`, the bar's indexes that tabs
    // can be moved among, and every tab's spot then, by its index now.
    data class Move(val slot: Int, val spots: List<Spot>)

    // The place whose spot is nearest the held tab's middle: in the row it is
    // over, if any lands there. Two places can put it on the same spot, with
    // the tab after it there or a row up: past the spot's middle it is the later.
    fun moveTo(widths: List<Int>, slots: List<Int>, from: Int, middleX: Float, middleY: Float): Move {
        val over = (middleY / height).toInt()
        fun past(spot: Spot): Float = (middleX - spot.left - widths[slots[from]] / 2f) * if (rtl) -1 else 1
        return slots.indices.map { Move(it, spotsWith(widths, slots, from, it)) }.minWith(
            compareBy(
                { abs(it.spots[slots[from]].top / height - over) },
                { abs(past(it.spots[slots[from]])) },
                { if (past(it.spots[slots[from]]) > 0f) -it.slot else it.slot }
            )
        )
    }

    private fun spotsWith(widths: List<Int>, slots: List<Int>, from: Int, target: Int): List<Spot> {
        val order = widths.indices.toMutableList()
        TabReorderMath.moved(slots, from, target).forEachIndexed { at, tab -> order[slots[at]] = tab }
        val placed = place(order.map { widths[it] })
        return widths.indices.map { placed[order.indexOf(it)] }
    }
}
