package com.supernova.launcher.ui

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2

// Nebula: the drawer's effect (drawerEffect) on a swipe between its tabs.
// The list and the neighbour beside it (DrawerController's peek) turn as a
// pager turns two pages: the list at the swipe's offset, the neighbour a
// page to its side, with the same transformers (PageTransformers). None
// leaves the plain slide as it always was.
internal class TabSwipeEffect {

    private var turn: ViewPager2.PageTransformer? = null

    private var movesItems = false

    fun use(effect: ScrollEffect) {
        movesItems = effect.movesItems
        turn = PageTransformers.forEffect(effect)
    }

    // offset: how far the list's container has moved (TabSwipeDrag); delta:
    // the side the neighbour comes from, 1 for the right.
    fun follow(list: RecyclerView, peek: RecyclerView, offset: Float, delta: Int) {
        val turn = turn ?: return
        val width = list.width.toFloat()
        if (width <= 0f) return
        if (movesItems) {
            GridItems.on(list)
            GridItems.on(peek)
        }
        val position = offset / width
        turn.transformPage(list, position)
        // Turned where it lies, a page to the side.
        peek.translationX = 0f
        turn.transformPage(peek, position + delta)
        peek.translationX += delta * width
    }

    // Both back to a plain list, once the swipe lands or goes back.
    fun reset(list: View, peek: View?) {
        if (turn == null) return
        PageTransformers.resetTransforms(list)
        peek?.let(PageTransformers::resetTransforms)
    }
}
