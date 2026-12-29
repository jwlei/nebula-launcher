package com.supernova.launcher.ui

import android.graphics.Rect
import android.view.View
import android.widget.EdgeEffect
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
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

// Nebula: for the fades behind the drawer, a search window and the feed, as
// they set the pager's alpha. A half faded view is drawn into a picture of its
// own size first, which cut the same widgets. With one in view everything on
// the pages fades by itself instead: items that overlap show through each
// other meanwhile, so other pages keep the picture.
internal fun ViewPager2.fadeWithOverhang() {
    val pages = getChildAt(0) as? RecyclerView ?: return
    val picture = !pages.showsOverhang()
    if (picture == getHasOverlappingRendering()) return
    forceHasOverlappingRendering(picture)
    // Only a view drawn anew takes it up; a change of alpha alone is not.
    invalidate()
}

// Nebula: the pages in view while a scroll effect turns them. Each is drawn
// once into a layer, and the effect moves that. A layer is a picture of the
// page's own size too, so a page with such a widget goes without: it is moved
// as it is, and where the effect fades it, its items fade by themselves, as
// in fadeWithOverhang. Asked on every step of a turn, as a page can come in
// and get its widgets during one.
internal fun RecyclerView.layerTurningPages() {
    for (page in children) {
        if (!inView(page)) continue
        val picture = !page.hasOverhang()
        val type = if (picture) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE
        if (page.layerType != type) page.setLayerType(type, null)
        if (page.getHasOverlappingRendering() != picture) {
            page.forceHasOverlappingRendering(picture)
            page.invalidate()
        }
    }
}

// Nebula: a home page is cut at its sides alone. A widget hanging over its
// top or foot (Fine positioning) shows there, behind the status bar or by the
// dock; one hanging over a side would show on the page beside it. Null for
// the drawer's pages, and before the page has a size.
internal fun homePageSides(page: View): Rect? =
    if (page.width > 0 && PageItems.of(page) is WorkspaceItems) {
        Rect(0, -page.height, page.width, page.height * 2)
    } else {
        null
    }

// Whether a page in view has an item reaching past its top or foot.
private fun RecyclerView.showsOverhang(): Boolean = children.any { page -> inView(page) && page.hasOverhang() }

private fun RecyclerView.inView(page: View): Boolean = page.right > 0 && page.left < width

private fun View.hasOverhang(): Boolean {
    val canvas = findViewById<WorkspaceCanvas>(R.id.workspaceCanvas) ?: return false
    return canvas.children.any { item -> canvas.top + item.top < 0 || canvas.top + item.bottom > height }
}
