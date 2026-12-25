package com.supernova.launcher.ui.settings

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

// Nebula: a bar being dragged or stepped shows in the preview what it does,
// as does a switch or choice only the preview shows: a folded one opens. The
// list is scrolled by as much as the preview pushes it down, before each
// frame, so the row stays under the finger, till the preview's foot reaches
// it; from there it is pushed down in front of it. So too when the preview
// changes its height over the row (Rows shown).
internal class HeldRow(
    private val list: RecyclerView,
    private val fold: PreviewFold,
    // Which row a view of the list shows, and the place of a row in it, -1
    // for one it doesn't show. A row's view can go to another row while it is
    // held, so the row is known by this alone.
    private val rowAt: (Int) -> RowSpot?,
    private val placeOf: (RowSpot) -> Int,
    // What of the list is in sight, from under a group label stuck over it.
    private val shown: () -> IntRange,
    // The bar is held, not only stepped.
    private val held: () -> Boolean
) {
    // Where the row was when it was taken hold of. What of its view counts
    // goes from title's top, then at startY on the screen, to bar's foot;
    // span: that part, down the view. out: what of it was out of sight
    // already, over the start and past the end.
    private class Hold(
        val row: RowSpot,
        val title: Int,
        val bar: Int,
        val startY: Int,
        val span: IntRange,
        val out: Pair<Int, Int>
    )

    private var hold: Hold? = null
    private val time = HoldTime()

    // The row was gone from its place and the list was asked to lay it out.
    private var fetched = false

    // title and bar: the row's, which are kept in sight together.
    fun take(title: View, bar: View) {
        val at = list.findContainingViewHolder(title)?.bindingAdapterPosition ?: RecyclerView.NO_POSITION
        if (at != RecyclerView.NO_POSITION) rowAt(at)?.let { take(it, title, bar) }
    }

    // A whole row, out of sight or not. While another is held over an open
    // preview, the change is that one's own doing, and it stays the one held:
    // a bar let go at 0 also changes what the row over it reads.
    fun take(row: RowSpot) {
        if (fold.open && hold?.row.let { it != null && it != row }) return
        val view = viewOf(row)
        if (view == null) fold.show() else take(row, view, view)
    }

    private fun take(row: RowSpot, title: View, bar: View) {
        time.taken(SystemClock.uptimeMillis())
        // Still held, and the preview not folded by hand meanwhile.
        if (hold?.row == row && fold.open) return
        val top = downTheList(title)
        val height = downTheList(bar) + bar.height - top
        val sight = shown()
        if (!fold.open && !FoldOnScroll.roomFor(height, sight, fold.growth)) return
        val inside = list.findContainingItemView(title)?.let { title.onScreen() - it.onScreen() } ?: 0
        if (hold == null) list.viewTreeObserver.addOnPreDrawListener(keeper)
        hold = Hold(
            row, title.id, bar.id, title.onScreen(), inside..inside + height,
            out = (sight.first - top).coerceAtLeast(0) to (top + height - sight.last).coerceAtLeast(0)
        )
        fetched = false
        // The list grows shorter as the preview opens, in one frame if it is
        // a slow one: the row stays laid out, and a finger on it in touch.
        (list.layoutManager as? RoomBelow)?.past = fold.openHeight
        fold.show()
    }

    // Another page has the list.
    fun drop() {
        if (hold == null) return
        hold = null
        (list.layoutManager as? RoomBelow)?.past = 0
        list.viewTreeObserver.removeOnPreDrawListener(keeper)
    }

    private val keeper = ViewTreeObserver.OnPreDrawListener {
        val now = hold
        // A finger on the list, or what it set going, has it from here.
        val free = list.scrollState == RecyclerView.SCROLL_STATE_IDLE
        if (now != null && free && time.frame(SystemClock.uptimeMillis(), held(), fold.moving)) {
            keep(now)
        } else {
            drop()
            true
        }
    }

    // Whether the frame can be drawn: not while the row is on its way back.
    private fun keep(hold: Hold): Boolean {
        val view = viewOf(hold.row)
        if (view == null) return fetch(hold)
        fetched = false
        val top = downTheList(view.part(hold.title))
        val foot = view.part(hold.bar).let { downTheList(it) + it.height }
        val by = FoldOnScroll.kept(top - wanted(hold), top..foot, sight(hold))
        if (by != 0) {
            fold.keeping = true
            list.scrollBy(0, by)
            fold.keeping = false
        }
        return true
    }

    // Its view went to another row all the same: laid out where it belongs.
    private fun fetch(hold: Hold): Boolean {
        val place = placeOf(hold.row)
        val drawn = fetched || place < 0
        if (place < 0) drop()
        if (drawn) return true
        fetched = true
        val top = FoldOnScroll.placed(wanted(hold), hold.span.last - hold.span.first, sight(hold))
        (list.layoutManager as? LinearLayoutManager)
            ?.scrollToPositionWithOffset(place, top - hold.span.first - list.paddingTop)
        return false
    }

    // Down the list, where the row was on the screen.
    private fun wanted(hold: Hold): Int = hold.startY - list.onScreen()

    private fun sight(hold: Hold): IntRange = shown().let { it.first - hold.out.first..it.last + hold.out.second }

    private fun viewOf(row: RowSpot): View? =
        placeOf(row).takeIf { it >= 0 }?.let(list::findViewHolderForAdapterPosition)?.itemView

    private fun downTheList(view: View): Int = view.onScreen() - list.onScreen()
}

// A whole row has no part named.
private fun View.part(id: Int): View = findViewById(id) ?: this

private fun View.onScreen(): Int = IntArray(2).also(::getLocationInWindow)[1]

// For how long a row is held, told by the frames drawn: a slow one, late
// after the row was taken, has the most to make up for.
internal class HoldTime {
    private var until = 0L
    private var unsettled = false

    fun taken(now: Long) {
        until = now + LINGER_MS
        unsettled = true
    }

    // Before a frame: whether the row is kept in it. Once the preview is at
    // rest a frame more is, then as long as the value written can still
    // change the preview.
    fun frame(now: Long, held: Boolean, moving: Boolean): Boolean {
        val changing = held || moving || unsettled
        if (changing) until = now + LINGER_MS
        unsettled = moving
        return now <= until
    }

    private companion object {
        const val LINGER_MS = 600L
    }
}

// Lays out rows for so many px past the list's end, 0 for none.
internal class RoomBelow(context: Context) : LinearLayoutManager(context) {
    var past = 0

    override fun calculateExtraLayoutSpace(state: RecyclerView.State, extraLayoutSpace: IntArray) {
        super.calculateExtraLayoutSpace(state, extraLayoutSpace)
        extraLayoutSpace[1] = maxOf(extraLayoutSpace[1], past)
    }
}
