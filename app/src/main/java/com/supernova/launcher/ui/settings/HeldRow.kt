package com.supernova.launcher.ui.settings

import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.RecyclerView

// Nebula: a bar being dragged or stepped shows in the preview what it does: a
// folded one opens as the bar is taken hold of. The list is scrolled by as
// much as the preview pushes it down, before each frame, so the bar stays
// under the finger, till the preview's foot reaches its row; from there the
// row is pushed down in front of it. So too when the preview changes its
// height under the bar (Rows shown).
internal class HeldRow(
    private val list: RecyclerView,
    private val fold: PreviewFold,
    // What of the list is in sight, from under a group label stuck over it.
    private val shown: () -> IntRange,
    // The bar is held, not only stepped.
    private val held: () -> Boolean
) {
    // Where the row was when it was taken hold of: its place on the screen,
    // and as much of the list as shows, with what of the row was out already.
    private class Hold(val holder: RecyclerView.ViewHolder, val title: Int, val bar: Int, val startY: Int) {
        var position = holder.bindingAdapterPosition
        var before = 0
        var after = 0
    }

    private var hold: Hold? = null

    // A step's last moment; the value it wrote draws the preview once more.
    private var until = 0L

    // title and bar: the row's, which are kept in sight together.
    fun take(title: View, bar: View) {
        until = SystemClock.uptimeMillis() + LINGER_MS
        val holder = list.findContainingViewHolder(title)
        if (holder != null && !follows(holder)) begin(Hold(holder, title.id, bar.id, onScreen(title)))
    }

    private fun follows(holder: RecyclerView.ViewHolder): Boolean {
        val at = holder.bindingAdapterPosition
        return at != RecyclerView.NO_POSITION && at == hold?.position
    }

    private fun begin(taken: Hold) {
        val row = rowOf(taken) ?: return
        val sight = shown()
        taken.before = (sight.first - row.first).coerceAtLeast(0)
        taken.after = (row.last - sight.last).coerceAtLeast(0)
        val growth = if (fold.open) 0 else fold.growth
        if (!fold.open && !FoldOnScroll.roomFor(row.last - row.first, sight, growth)) return
        if (hold == null) list.viewTreeObserver.addOnPreDrawListener(keeper)
        hold = taken
        // Opened at once, the preview would push the row out of the list, and
        // the touch with it, before there is a frame to keep it in.
        if (!fold.open && fold.opensAtOnce) scroll(taken, row, sight.first..sight.last - growth, moved = growth)
        fold.show()
    }

    // Another page has the list.
    fun drop() {
        if (hold == null) return
        hold = null
        list.viewTreeObserver.removeOnPreDrawListener(keeper)
    }

    private val keeper = ViewTreeObserver.OnPreDrawListener {
        val now = hold
        val over = !held() && !fold.moving && SystemClock.uptimeMillis() > until
        // A finger on the list has it from here.
        if (now == null || over || list.scrollState == RecyclerView.SCROLL_STATE_DRAGGING) drop() else keep(now)
        true
    }

    private fun keep(hold: Hold) {
        val row = rowOf(hold)
        val title = viewOf(hold)?.findViewById<View>(hold.title)
        if (row != null && title != null) scroll(hold, row, shown(), moved = onScreen(title) - hold.startY)
    }

    private fun scroll(hold: Hold, row: IntRange, sight: IntRange, moved: Int) {
        val by = FoldOnScroll.kept(moved, row, sight.first - hold.before..sight.last + hold.after)
        if (by == 0) return
        fold.keeping = true
        list.scrollBy(0, by)
        fold.keeping = false
    }

    // From the title's top to the bar's foot, down the list.
    private fun rowOf(hold: Hold): IntRange? {
        val view = viewOf(hold)
        val title = view?.findViewById<View>(hold.title)
        val bar = view?.findViewById<View>(hold.bar)
        return if (title == null || bar == null) null else downTheList(title)..downTheList(bar) + bar.height
    }

    // A change to the row can give it another view.
    private fun viewOf(hold: Hold): View? {
        val at = hold.holder.bindingAdapterPosition
        if (at != RecyclerView.NO_POSITION && hold.holder.itemView.parent === list) {
            hold.position = at
            return hold.holder.itemView
        }
        return list.findViewHolderForAdapterPosition(hold.position)?.itemView
    }

    private fun downTheList(view: View): Int = onScreen(view) - onScreen(list)

    private fun onScreen(view: View): Int = IntArray(2).also(view::getLocationInWindow)[1]

    private companion object {
        const val LINGER_MS = 600L
    }
}
