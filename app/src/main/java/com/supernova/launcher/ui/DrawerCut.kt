package com.supernova.launcher.ui

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider

// Nebula: shows a part of a view, as its outline: nothing in it is laid out
// or drawn anew as the part grows, and its shadow follows.
internal class DrawerCut(private val view: View) {

    private val shown = DrawerWindow()
    private val own: ViewOutlineProvider? = view.outlineProvider

    private val outline = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val left = shown.left.toInt()
            val top = shown.top.toInt()
            // Never empty: an empty outline cuts nothing off.
            outline.setRoundRect(
                left, top, shown.right.toInt().coerceAtLeast(left + 1), shown.bottom.toInt().coerceAtLeast(top + 1),
                shown.radius
            )
        }
    }

    fun show(window: DrawerWindow) {
        val before = shown.on
        shown.set(window)
        when {
            shown.on && before -> view.invalidateOutline()
            shown.on || before -> {
                view.outlineProvider = if (shown.on) outline else own
                view.clipToOutline = shown.on
            }
        }
    }
}
