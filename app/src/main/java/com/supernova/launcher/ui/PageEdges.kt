package com.supernova.launcher.ui

import android.view.View
import android.widget.EdgeEffect
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R

// Nebula: what a pull past the first or last home page draws.
//
// Nothing at the left: a clearly horizontal drag there is the feed pull
// (FeedController.onTouch takes the stream before the pager can), and anything
// less horizontal is a vertical gesture that merely drifted.
//
// The system's own effect at the right. From Android 12 that is a stretch,
// which draws the whole list into a picture of the list's size: a widget
// hanging over the page's top, behind the status bar, or its foot was cut
// there for as long as the finger pulled. A page with one is not stretched.
internal class PageEdges : RecyclerView.EdgeEffectFactory() {

    override fun createEdgeEffect(view: RecyclerView, direction: Int): EdgeEffect =
        PageEdge(view) { direction != DIRECTION_LEFT && !view.showsOverhang() }

    private class PageEdge(list: RecyclerView, private val draws: () -> Boolean) : EdgeEffect(list.context) {

        override fun onPull(deltaDistance: Float) {
            if (draws()) super.onPull(deltaDistance)
        }

        override fun onPull(deltaDistance: Float, displacement: Float) {
            if (draws()) super.onPull(deltaDistance, displacement)
        }

        // A fling that runs into the edge.
        override fun onAbsorb(velocity: Int) {
            if (draws()) super.onAbsorb(velocity)
        }
    }
}

// Whether a page in view has an item reaching past its top or foot.
private fun RecyclerView.showsOverhang(): Boolean =
    children.any { page -> page.right > 0 && page.left < width && page.hasOverhang() }

private fun View.hasOverhang(): Boolean {
    val canvas = findViewById<WorkspaceCanvas>(R.id.workspaceCanvas) ?: return false
    return canvas.children.any { item -> canvas.top + item.top < 0 || canvas.top + item.bottom > height }
}
