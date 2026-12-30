package com.jwlei.nebula.ui

import android.os.Parcelable
import android.widget.PopupWindow
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import kotlin.math.roundToInt

// Nebula: where a folder card's apps are scrolled to, or which page they are
// on, kept as a folder inside opens so Back finds the card as it was left
// (FolderBack). Each layout holds what is put back within what it shows now.
class FolderPlace(private val scrolled: Parcelable?, private val page: Float) {

    // Before the grid's first layout. paged: it rests on a whole page, the
    // nearest one, as a tap may land while a page still turns. Scrolled
    // sideways it rests anywhere.
    fun putBack(layout: RecyclerView.LayoutManager?, paged: Boolean) {
        if (layout is PagedGridLayoutManager) {
            layout.startPage = if (paged) page.roundToInt().toFloat() else page
        } else {
            layout?.onRestoreInstanceState(scrolled)
        }
    }

    companion object {
        fun of(card: PopupWindow?): FolderPlace? {
            val grid = card?.contentView?.findViewById<RecyclerView>(R.id.folderGrid)
            return grid?.layoutManager?.let {
                FolderPlace(it.onSaveInstanceState(), (it as? PagedGridLayoutManager)?.page ?: 0f)
            }
        }
    }
}
