package com.supernova.launcher.ui.settings

import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

// Nebula: where each settings page was scrolled to when another one took its
// place in the list, for Back to return to: the row at the top and how far
// it was past it.
class PagePlaces(private val list: RecyclerView) {

    // The row at the top, and how far it stood from the list's top.
    private class Place(val row: Int, val offset: Int)

    private val left = mutableMapOf<String, Place>()

    // page is about to be replaced. A list not laid out since its last change
    // has no place of page's to tell, so one kept before stands.
    fun leave(page: String) {
        if (list.isLayoutRequested || !list.isVisible) return
        val manager = list.layoutManager as? LinearLayoutManager
        val row = manager?.findFirstVisibleItemPosition() ?: RecyclerView.NO_POSITION
        manager?.findViewByPosition(row)?.let {
            left[page] = Place(row, it.top - list.paddingTop)
        }
    }

    // page shows again, its rows already in the list; a page not left before
    // stays as it is.
    fun back(page: String) {
        val place = left[page] ?: return
        // Changed settings is shorter once a row of it was reset.
        val last = (list.adapter?.itemCount ?: 0) - 1
        if (last < 0) return
        (list.layoutManager as? LinearLayoutManager)
            ?.scrollToPositionWithOffset(place.row.coerceAtMost(last), place.offset)
    }

    // Across a recreate, which a new accent or theme makes.
    fun save(): Bundle = Bundle().apply {
        left.forEach { (page, at) ->
            putBundle(page, bundleOf(ROW to at.row, OFFSET to at.offset))
        }
    }

    fun restore(saved: Bundle?) {
        saved?.keySet()?.forEach { page ->
            saved.getBundle(page)?.let {
                left[page] = Place(it.getInt(ROW), it.getInt(OFFSET))
            }
        }
    }

    private companion object {
        const val ROW = "row"
        const val OFFSET = "offset"
    }
}
