package com.supernova.launcher.ui

import android.view.View
import androidx.viewpager2.widget.ViewPager2

// Nebula: the recent-apps row over the Horizontal pages, with the drawer's
// Position of the apps at the bottom (DrawerGrow, #7). In the grid the row is
// part of the list and goes down with it; here it is a view of its own above
// the pager, so this moves it down as far as the page in view has its apps,
// and between two pages' distances as one is swiped to the other. Moved and
// not laid out: the pages keep their height, which their rows share out, and
// it can follow from inside a layout. The pager's own layout is the one place
// every change ends in (the apps, the rows, the insets, the keyboard), before
// the frame is drawn.
internal class DrawerHeaderRide(
    private val header: View,
    private val pager: ViewPager2,
    // Null while the row isn't over pages: it stays where it is laid out.
    private val stand: () -> PageStand?
) {
    private var pages: PageStand? = null
    private var position = 0
    private var offset = 0f

    init {
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
                this@DrawerHeaderRide.position = position
                offset = positionOffset
                move()
            }
        })
        pager.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> place() }
    }

    // After the row came or went, or the pages were cut anew.
    fun place() {
        pages = stand()
        // A page being turned reports itself; one just picked (a tab's first
        // or last) says so only once it is laid out.
        if (pager.scrollState == ViewPager2.SCROLL_STATE_IDLE) {
            position = pager.currentItem
            offset = 0f
        }
        move()
    }

    private fun move() {
        val down = pages?.pushAt(position, offset, pager.adapter?.itemCount ?: 0) ?: 0f
        header.translationY = down
        // Over the pager, which comes after it in the sheet and would take
        // its touches there. It has no background, so no shadow either.
        header.translationZ = if (down > 0f) 1f else 0f
    }
}

// The pages as DrawerLayoutManager lays them out, for how far down each has
// its apps, laid out yet or not. room: a page's height; covered: how much of
// its foot is under the keyboard; rowHeight: every row's; items: how many
// apps each page has.
internal data class PageStand(
    val grow: DrawerGrow,
    val room: Int,
    val covered: Int,
    val rowHeight: Int,
    val columns: Int,
    val items: List<Int>
) {
    fun pushOf(page: Int): Int {
        val rows = (items[page] + columns - 1) / columns
        return grow.push(room, rows * rowHeight, covered)
    }

    // Where the pager stands: offset of the way from a position to the next.
    // With Loop drawer pages the last page's next is the first.
    fun pushAt(position: Int, offset: Float, positions: Int): Float {
        if (items.isEmpty()) return 0f
        val page = drawerDotAt(position, items.size, positions)
        val from = pushOf(page)
        return from + (pushOf((page + 1) % items.size) - from) * offset
    }
}
