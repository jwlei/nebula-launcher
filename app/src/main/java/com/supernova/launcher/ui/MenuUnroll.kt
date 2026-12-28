package com.supernova.launcher.ui

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import kotlin.math.roundToInt

// Nebula: how much of an unrolling menu shows (MenuAnimation.UNROLL), in
// pixels down its slab. Pure, for tests.
internal object UnrollMath {

    // It is all solid after the first fifth.
    private const val FADES = 5f

    data class Shown(val top: Int, val bottom: Int)

    // share: how far it is unrolled, 0 to 1. least: the strip it starts as,
    // which has its round corners whole. fromTop: its arrow's edge is the top.
    fun shown(share: Float, height: Int, least: Int, fromTop: Boolean): Shown {
        val strip = least.coerceAtMost(height)
        val long = strip + ((height - strip) * share).roundToInt()
        return if (fromTop) Shown(0, long) else Shown(height - long, height)
    }

    // The rows' part of it. faded: how far in a faded border has rubbed the
    // slab out; they stop that far short of the edge that moves, or they
    // would stand past it. Not at the end, where they have their own room.
    fun rows(slab: Shown, height: Int, faded: Int, fromTop: Boolean): Shown {
        val short = faded.coerceAtMost(height - (slab.bottom - slab.top))
        return if (fromTop) slab.copy(bottom = slab.bottom - short) else slab.copy(top = slab.top + short)
    }

    fun solid(share: Float): Float = (share * FADES).coerceIn(0f, 1f)
}

// The rows' part of what shows, for them to be cut to, its corners round all
// the way. shown: in the slab the rows stand in.
internal class UnrolledOutline(private val radiusPx: Float) : ViewOutlineProvider() {

    var shown = UnrollMath.Shown(0, 0)

    override fun getOutline(view: View, outline: Outline) {
        val top = (shown.top - view.top).coerceIn(0, view.height)
        val bottom = (shown.bottom - view.top).coerceIn(top, view.height)
        outline.setRoundRect(0, top, view.width, bottom, radiusPx)
    }
}
