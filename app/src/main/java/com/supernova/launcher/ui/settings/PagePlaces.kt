package com.supernova.launcher.ui.settings

import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout

// Nebula: where each settings page was scrolled to when another one took its
// place in the list, for Back to return to: the row at the top and how far
// it was past it, the header out or away, and the preview folded or not.
class PagePlaces(
    private val list: RecyclerView,
    private val header: AppBarLayout,
    private val tuck: PreviewTuck
) {

    // The row at the top, how far it stood from the list's top, the header
    // scrolled away, the preview folded.
    private class Place(val row: Int, val offset: Int, val away: Boolean, val folded: Boolean)

    private val left = mutableMapOf<String, Place>()

    // page is about to be replaced. A list not laid out since its last change
    // has no place of page's to tell, so one kept before stands.
    fun leave(page: String) {
        if (list.isLayoutRequested || !list.isVisible) return
        val manager = list.layoutManager as? LinearLayoutManager
        val row = manager?.findFirstVisibleItemPosition() ?: RecyclerView.NO_POSITION
        manager?.findViewByPosition(row)?.let {
            left[page] = Place(row, it.top - list.paddingTop, away = header.top < 0, folded = tuck.tucked)
        }
    }

    // page shows again, its rows already in the list; a page not left before
    // stays as it is.
    fun back(page: String) {
        val place = left[page] ?: return
        if (place.folded) tuck.fold()
        header.setExpanded(!place.away, false)
        (list.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(place.row, place.offset)
    }

    // Across a recreate, which a new accent or theme makes.
    fun save(): Bundle = Bundle().apply {
        left.forEach { (page, at) ->
            putBundle(page, bundleOf(ROW to at.row, OFFSET to at.offset, AWAY to at.away, FOLDED to at.folded))
        }
    }

    fun restore(saved: Bundle?) {
        saved?.keySet()?.forEach { page ->
            saved.getBundle(page)?.let {
                left[page] = Place(it.getInt(ROW), it.getInt(OFFSET), it.getBoolean(AWAY), it.getBoolean(FOLDED))
            }
        }
    }

    private companion object {
        const val ROW = "row"
        const val OFFSET = "offset"
        const val AWAY = "away"
        const val FOLDED = "folded"
    }
}
