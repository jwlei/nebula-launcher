package com.supernova.launcher.ui.settings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import androidx.core.view.doOnPreDraw
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.supernova.launcher.ui.Motion

// Nebula: the settings list's row animations, all in one motion. The stock
// animator takes turns: rows leave, then the rest move, then new rows fade
// in, over card and tint that were there from the first frame. Here the rows
// of a group slide out from under it while the ones below make room, and
// SettingsGroupDecoration draws the card and the tint from the same tracks.
class FoldAnimator(private val list: RecyclerView) : SimpleItemAnimator() {

    private val pending = ArrayList<FoldTrack>()
    private val running = HashMap<ValueAnimator, MutableList<FoldTrack>>()

    // How much taller each changed row was before the layout.
    private val shrunk = HashMap<RecyclerView.ViewHolder, Int>()

    val tracks: List<FoldTrack> get() = pending + running.values.flatten()

    override fun animateAdd(holder: RecyclerView.ViewHolder): Boolean = begin(FoldTrack(holder, FoldTrack.Kind.ADD))

    // A row still on the page that only went out of sight has nothing to play.
    override fun animateRemove(holder: RecyclerView.ViewHolder): Boolean {
        if (!(holder.itemView.layoutParams as RecyclerView.LayoutParams).isItemRemoved) {
            dispatchRemoveFinished(holder)
            return false
        }
        return begin(FoldTrack(holder, FoldTrack.Kind.REMOVE))
    }

    override fun animateMove(holder: RecyclerView.ViewHolder, fromX: Int, fromY: Int, toX: Int, toY: Int): Boolean {
        val stretch = shrunk.remove(holder) ?: 0
        // From where it shows, should it still be on its way.
        val from = fromY + holder.itemView.translationY - toY
        if (from == 0f && stretch == 0) {
            dispatchMoveFinished(holder)
            return false
        }
        val track = FoldTrack(holder, FoldTrack.Kind.MOVE)
        track.from = from
        track.stretch = stretch.toFloat()
        return begin(track)
    }

    // A changed row is rebound in its own view (the adapter's payloads), so
    // all it can do is move and grow.
    override fun animateChange(
        oldHolder: RecyclerView.ViewHolder,
        newHolder: RecyclerView.ViewHolder,
        preInfo: ItemHolderInfo,
        postInfo: ItemHolderInfo
    ): Boolean {
        shrunk[newHolder] = (preInfo.bottom - preInfo.top) - (postInfo.bottom - postInfo.top)
        return super.animateChange(oldHolder, newHolder, preInfo, postInfo)
    }

    override fun animateChange(
        oldHolder: RecyclerView.ViewHolder,
        newHolder: RecyclerView.ViewHolder?,
        fromLeft: Int,
        fromTop: Int,
        toLeft: Int,
        toTop: Int
    ): Boolean {
        if (oldHolder === newHolder) return animateMove(oldHolder, fromLeft, fromTop, toLeft, toTop)
        dispatchChangeFinished(oldHolder, true)
        newHolder?.let { dispatchChangeFinished(it, false) }
        return false
    }

    // Placed before this frame draws: the list starts the animation itself
    // on the next one.
    private fun begin(track: FoldTrack): Boolean {
        endAnimation(track.holder)
        if (pending.isEmpty()) list.doOnPreDraw { FoldPlaces(list, pending).settle() }
        pending += track
        return true
    }

    override fun runPendingAnimations() {
        shrunk.clear()
        if (pending.isEmpty()) return
        FoldPlaces(list, pending).settle()
        val batch = pending.toMutableList()
        pending.clear()
        val animator = ValueAnimator.ofFloat(0f, 1f)
        running[animator] = batch
        // The times the launcher's speed gives the three steps, for the one.
        animator.duration = removeDuration + moveDuration + addDuration
        animator.interpolator = Motion.OUT
        animator.addUpdateListener { now ->
            batch.forEach { it.move(now.animatedValue as Float) }
            batch.forEach(FoldTrack::clip)
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                running.remove(animator)
                batch.toList().forEach { it.finish(this@FoldAnimator) }
                batch.clear()
                if (!isRunning) dispatchAnimationsFinished()
            }
        })
        animator.start()
    }

    override fun endAnimation(item: RecyclerView.ViewHolder) {
        val track = tracks.firstOrNull { it.holder === item } ?: return
        pending.remove(track)
        running.values.forEach { it.remove(track) }
        track.finish(this)
        if (!isRunning) dispatchAnimationsFinished()
    }

    override fun endAnimations() {
        val waiting = pending.toList()
        pending.clear()
        waiting.forEach { it.finish(this) }
        // Ending one takes it out of running and finishes its rows.
        running.keys.toList().forEach(ValueAnimator::end)
        dispatchAnimationsFinished()
    }

    override fun isRunning(): Boolean = pending.isNotEmpty() || running.isNotEmpty()
}
