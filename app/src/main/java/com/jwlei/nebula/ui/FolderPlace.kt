package com.jwlei.nebula.ui

import android.os.Parcelable
import android.widget.PopupWindow
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R

// Nebula: where a folder card's apps are scrolled to, or which page they are
// on, kept as a folder inside opens so Back finds the card as it was left
// (FolderBack). Each layout holds what is put back within what it shows now.
class FolderPlace(private val scrolled: Parcelable?, private val page: Int) {

    // Before the grid's first layout.
    fun putBack(layout: RecyclerView.LayoutManager?) {
        if (layout is PagedGridLayoutManager) layout.startPage = page else layout?.onRestoreInstanceState(scrolled)
    }

    companion object {
        fun of(card: PopupWindow?): FolderPlace? {
            val grid = card?.contentView?.findViewById<RecyclerView>(R.id.folderGrid)
            return grid?.layoutManager?.let { FolderPlace(it.onSaveInstanceState(), pageOf(grid)) }
        }

        // The nearest page: a tap may land while a page still turns.
        private fun pageOf(grid: RecyclerView): Int {
            if (grid.layoutManager?.canScrollVertically() == true) {
                val height = grid.computeVerticalScrollExtent().coerceAtLeast(1)
                return (grid.computeVerticalScrollOffset() + height / 2) / height
            }
            val width = grid.computeHorizontalScrollExtent().coerceAtLeast(1)
            return (grid.computeHorizontalScrollOffset() + width / 2) / width
        }
    }
}
