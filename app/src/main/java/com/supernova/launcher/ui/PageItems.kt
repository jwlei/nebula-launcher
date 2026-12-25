package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.graphics.Matrix
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R

// Nebula: a page effect that moves what stands on a page, not the page.
internal interface ItemEffect {
    // Where an item is with its page at `position`, as a page transformer
    // has it: 0 in view, towards -1 leaving, from 1 coming in.
    fun place(item: ItemPlace, position: Float, into: ItemSpot)
}

// Where an item stands on its page: the first column it is in, in reading
// order, and how many it takes, both in parts of one too. large: too big to
// shrink to nothing, a widget or a whole row.
internal class ItemPlace {
    var column = 0f
    var span = 1f
    var columns = 1
    var large = false

    fun set(column: Float, span: Float, columns: Int, large: Boolean) {
        this.column = column
        this.span = span
        this.columns = columns
        this.large = large
    }
}

// Where an effect has it, from its own place: x in page widths, towards the
// next page's side.
internal class ItemSpot {
    var x = 0f
    var scale = 1f
    var alpha = 1f
}

// The items of one page, for the effects that move them (ItemEffect). Found by
// a tag on the page; a page without one slides plainly.
//
// Moved by the view's animation matrix and transition alpha, which the system
// applies on top of its translation, scale and alpha. Those stay with
// whoever sets them: a drag's displacement, a press, an icon coming home, a
// drop still in flight. Touches go by the layout, as the pager takes every
// touch while it moves.
internal abstract class PageItems(protected val holder: ViewGroup) {

    private val place = ItemPlace()
    private val spot = ItemSpot()
    private val matrix = Matrix()

    // What moves the items now; null at rest, with every item as laid out.
    private var effect: ItemEffect? = null
    private var position = 0f
    private var width = 0f
    private var mirrored = false
    private var placing = false

    // Once each: a frame of a swipe makes nothing new.
    private val move: (View) -> Unit = ::moveOne
    private val clear: (View) -> Unit = ::clearOne

    val moving: Boolean get() = effect != null

    init {
        holder.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) = placeNew()

            // Off to another page, or into a pool: with nothing of this swipe.
            override fun onChildViewRemoved(parent: View?, child: View?) {
                if (moving && child != null) clearOne(child)
            }
        })
    }

    protected abstract fun forEach(action: (View) -> Unit)

    // Columns count from the left.
    protected abstract fun locate(item: View, into: ItemPlace)

    // The items start to move, or are back.
    protected open fun onMoving() = Unit

    // Whether the items stand by the effect: not at rest, where they are put
    // back, nor on a system that can't move them so.
    fun follow(effect: ItemEffect, position: Float, page: View): Boolean {
        if (position == 0f || page.width == 0 || !supported) {
            putBack()
            return false
        }
        val starts = !moving
        this.effect = effect
        this.position = position
        width = page.width.toFloat()
        mirrored = PageTransformers.side(page) < 0
        forEach(move)
        if (!supported) putBack() else if (starts) onMoving()
        return supported
    }

    fun putBack() {
        if (!moving) return
        effect = null
        forEach(clear)
        onMoving()
    }

    // An item added mid-swipe (a widget taken back from the page's other copy,
    // the next tab's rows) is placed once it has its size, before it is drawn.
    // Asked of the root, which stays in the window whatever becomes of the page.
    private fun placeNew() {
        if (!moving || placing) return
        placing = true
        holder.rootView.beforeDraw {
            placing = false
            if (moving) forEach(move)
            false
        }
    }

    private fun moveOne(item: View) {
        val effect = effect ?: return
        locate(item, place)
        if (mirrored) place.column = place.columns - place.column - place.span
        effect.place(place, position, spot)
        matrix.setScale(spot.scale, spot.scale, item.width / 2f, item.height / 2f)
        matrix.postTranslate(if (mirrored) -spot.x * width else spot.x * width, 0f)
        draw(item, matrix, spot.alpha)
    }

    private fun clearOne(item: View) = draw(item, null, 1f)

    // Android 9 has both methods too, only hidden, and androidx's own
    // transitions call them there the same way.
    @SuppressLint("NewApi")
    private fun draw(item: View, matrix: Matrix?, alpha: Float) {
        if (!supported) return
        try {
            item.setAnimationMatrix(matrix)
            item.transitionAlpha = alpha
        } catch (ignored: NoSuchMethodError) {
            supported = false
        }
    }

    companion object {
        private var supported = true

        fun of(page: View): PageItems? = page.getTag(R.id.tag_page_items) as? PageItems

        fun give(page: View, items: PageItems) = page.setTag(R.id.tag_page_items, items)
    }
}

// A home page's icons and widgets.
internal class WorkspaceItems(canvas: WorkspaceCanvas) : PageItems(canvas) {

    override fun forEach(action: (View) -> Unit) {
        for (i in 0 until holder.childCount) action(holder.getChildAt(i))
    }

    override fun locate(item: View, into: ItemPlace) {
        when (val at = item.layoutParams) {
            is WorkspaceCanvas.IconParams -> {
                val span = at.span.toFloat()
                into.set(at.centerX * at.cols - span / 2f, span, at.cols.coerceAtLeast(1), large = false)
            }
            is WorkspaceCanvas.WidgetParams ->
                into.set(at.cellX, at.spanX, at.cols.coerceAtLeast(1), large = at.spanX > 1f || at.spanY > 1f)
            else -> into.set(0f, 1f, 1, large = true)
        }
    }
}

// The rows of a drawer page, or of a tab's list.
internal class GridItems private constructor(private val list: RecyclerView) : PageItems(list) {

    override fun forEach(action: (View) -> Unit) {
        for (i in 0 until list.childCount) action(list.getChildAt(i))
    }

    override fun locate(item: View, into: ItemPlace) {
        val columns = (list.layoutManager as? GridLayoutManager)?.spanCount ?: 1
        val at = item.layoutParams as? GridLayoutManager.LayoutParams
        val span = (at?.spanSize ?: columns).coerceAtLeast(1)
        val column = (at?.spanIndex ?: 0).coerceAtLeast(0)
        into.set(column.toFloat(), span.toFloat(), columns, large = span > 1 || columns == 1)
    }

    // The lines between its rows (RestLine) can't follow them.
    override fun onMoving() = list.invalidate()

    companion object {
        fun on(list: RecyclerView) {
            if (of(list) == null) give(list, GridItems(list))
        }
    }
}
