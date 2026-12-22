package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Picture
import android.view.View
import androidx.core.graphics.withTranslation
import androidx.core.view.isGone
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.supernova.launcher.databinding.ActivityLauncherBinding
import com.supernova.launcher.runLogged

// The home screen's own chrome while edit mode is open. Nebula: every small
// page shows the dock and the search bar at their places, from a drawing of
// them (picture) that EditStage lays on it; the views themselves are out of
// sight, and out of the way of touches. Clear alone they still took them, and
// a tap beside the house button opened search.
class EditHomeChrome(private val binding: ActivityLauncherBinding, private val editing: () -> Boolean) {

    // The slot holds a Replace widget in the search bar's place.
    private val drawn: List<View> = listOf(
        binding.dockBar, binding.dockSwipeIndicator, binding.desktopSearchBar, binding.desktopSearchWidget
    )

    // Drawn anew: the pages that show it are drawn again (EditStage).
    var onDrawn: () -> Unit = {}

    // Drawing commands, so it stays sharp at any size and holds no bitmap.
    var picture: Picture? = null
        private set

    // At once: the drawing takes over in the same frame. The page dots, which
    // edit mode has its own of, fade.
    fun hide(fadeMs: Long) {
        record()
        drawn.forEach {
            it.animate().cancel()
            it.alpha = 0f
        }
        putAway()
        binding.pageIndicator.fade(0f, fadeMs)
    }

    // There to drop an icon on as soon as edit mode closes, seen once the
    // page is back at full size (reveal). What the home screen itself has
    // put away (a dock that is off) is GONE, and stays so.
    fun show(fadeMs: Long) {
        drawn.forEach { if (it.isInvisible) it.visibility = View.VISIBLE }
        binding.pageIndicator.fade(1f, fadeMs)
    }

    fun reveal() {
        drawn.forEach { it.alpha = 1f }
        picture = null
    }

    // Asked again when the home screen lays its chrome out with edit mode
    // open, which makes it visible.
    fun keepHidden() {
        if (!editing()) return
        putAway()
        refresh()
    }

    // The dock may have changed: drawn again once it is laid out.
    private fun refresh() {
        binding.root.removeCallbacks(again)
        binding.root.post(again)
    }

    private val again = Runnable {
        if (!editing()) return@Runnable
        record()
        onDrawn()
    }

    private fun putAway() = drawn.forEach {
        if (it.isVisible && it.alpha == 0f) it.visibility = View.INVISIBLE
    }

    // As they are now, in the window's own px.
    private fun record() {
        val root = binding.root
        if (root.width <= 0 || root.height <= 0) return
        val next = Picture()
        val canvas = next.beginRecording(root.width, root.height)
        drawn.filterNot { it.isGone }.forEach { draw(canvas, it) }
        next.endRecording()
        picture = next
    }

    // One that can't be drawn is left out.
    private fun draw(canvas: Canvas, view: View) =
        canvas.withTranslation(view.left.toFloat(), view.top.toFloat()) {
            runLogged("draw the dock for edit mode") { view.draw(this) }
        }
}
