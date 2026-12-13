package com.supernova.launcher.ui.settings

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator

// Nebula: one row's part in a settings list's motion (FoldAnimator). A row
// that comes or goes slides out from under, or back in under, the row it
// stands below (over), in step with the rows further down; one that stays
// moves to its new place; one that grew or shrank (the Icon labels card)
// opens or closes at its foot by stretch.
class FoldTrack(val holder: RecyclerView.ViewHolder, val kind: Kind) {
    enum class Kind { ADD, REMOVE, MOVE }

    val view: View get() = holder.itemView
    var from = 0f
    var to = 0f
    var stretch = 0f
    var over: View? = null
    var placed = kind == Kind.MOVE

    var progress = 0f
        private set

    // How open the group this row shows is: 0 folded, 1 open.
    val openness: Float
        get() = if (kind == Kind.REMOVE || stretch > 0f) 1f - progress else progress

    // The room its foot still has to lose (or, below 0, to gain).
    val foot: Float get() = stretch * (1f - progress)

    // The line it comes out from under, in the list.
    val edge: Float? get() = over?.let { it.bottom + it.translationY }

    fun move(progress: Float) {
        this.progress = progress
        view.translationY = from + (to - from) * progress
    }

    // After every row has moved: what shows of this one.
    fun clip() {
        val hidden = edge?.let { (it - view.top - view.translationY).toInt().coerceAtLeast(0) } ?: 0
        val bottom = view.height + foot.coerceAtMost(0f).toInt()
        view.alpha = if (hidden >= bottom) 0f else 1f
        view.clipBounds = if (hidden > 0 || bottom < view.height) Rect(0, hidden, view.width, bottom) else null
    }

    // At rest, and the list told so.
    fun finish(animator: SimpleItemAnimator) {
        view.translationY = 0f
        view.alpha = 1f
        view.clipBounds = null
        when (kind) {
            Kind.ADD -> animator.dispatchAddFinished(holder)
            Kind.REMOVE -> animator.dispatchRemoveFinished(holder)
            Kind.MOVE -> animator.dispatchMoveFinished(holder)
        }
    }
}

// Where the rows that come and go slide from and to, once the list has laid
// out: as far as the row after them moves, so the two never part.
class FoldPlaces(private val list: RecyclerView, private val tracks: List<FoldTrack>) {

    fun settle() {
        val waiting = tracks.filterNot { it.placed }
        val added = waiting.filter { it.kind == FoldTrack.Kind.ADD }.sortedBy { it.holder.layoutPosition }
        runs(added.map { it.holder.layoutPosition }).forEach { run -> added(added.subList(run.first, run.last + 1)) }
        // A row taken out holds the position of the one over it.
        waiting.filter { it.kind == FoldTrack.Kind.REMOVE }.groupBy { it.holder.layoutPosition }
            .forEach { (over, rows) -> removed(over, rows) }
        waiting.forEach { it.placed = true }
        tracks.forEach { it.move(it.progress) }
        tracks.forEach(FoldTrack::clip)
    }

    private fun added(rows: List<FoldTrack>) {
        val over = viewAt(rows.first().holder.layoutPosition - 1) ?: return
        val shift = moveOf(rows.last().holder.layoutPosition + 1)?.from ?: (fromOf(over) - span(rows))
        rows.forEach {
            it.over = over
            it.from = shift
        }
    }

    private fun removed(position: Int, rows: List<FoldTrack>) {
        val over = viewAt(position) ?: return
        val shift = moveOf(position + 1)?.from ?: (fromOf(over) + span(rows))
        rows.forEach {
            it.over = over
            it.to = -shift
        }
    }

    private fun viewAt(position: Int): View? = list.findViewHolderForLayoutPosition(position)?.itemView

    private fun moveOf(position: Int): FoldTrack? =
        list.findViewHolderForLayoutPosition(position)?.let { holder ->
            tracks.firstOrNull { it.holder === holder && it.kind == FoldTrack.Kind.MOVE }
        }

    private fun fromOf(view: View): Float =
        tracks.firstOrNull { it.view === view && it.kind == FoldTrack.Kind.MOVE }?.from ?: 0f

    private fun span(rows: List<FoldTrack>): Float =
        rows.sumOf { list.layoutManager?.getDecoratedMeasuredHeight(it.view) ?: it.view.height }.toFloat()

    companion object {
        // The index ranges of positions (rising) that follow one another.
        fun runs(positions: List<Int>): List<IntRange> {
            val starts = positions.indices.filter { it == 0 || positions[it] != positions[it - 1] + 1 }
            return starts.mapIndexed { i, start -> start until (starts.getOrNull(i + 1) ?: positions.size) }
        }
    }
}
