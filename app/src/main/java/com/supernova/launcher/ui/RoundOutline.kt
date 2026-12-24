package com.supernova.launcher.ui

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider

// Nebula: a view's whole box with round corners, to cut it to or to shape
// its shadow; which of the two is the view's own to say (clipToOutline).
internal class RoundOutline(private val radiusPx: Float) : ViewOutlineProvider() {
    override fun getOutline(view: View, outline: Outline) =
        outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
}
