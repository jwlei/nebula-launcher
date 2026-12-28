package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.view.children
import androidx.core.view.isVisible

// Nebula: when each row of a cascading menu comes in. Pure, for tests.
internal object CascadeMath {
    private const val FIRST_MS = 14L
    private const val STEP_MS = 22L
    private const val ROW_MS = 120L

    // The rows past the last step come with it.
    private const val STEPS = 6

    // A row's top and bottom down the menu's rows. rule: a line or gap
    // between two groups, which comes with the row after it.
    data class Piece(val top: Int, val bottom: Int, val rule: Boolean = false)

    // Each piece's step, for a menu whose arrow is on top (fromTop) or at its
    // foot. inView: the part of the rows in sight; those scrolled out of it on
    // the arrow's side take no step, or the menu would stand empty for them.
    fun steps(pieces: List<Piece>, inView: IntRange, fromTop: Boolean): List<Int> {
        val steps = IntArray(pieces.size)
        var step = 0
        for (index in if (fromTop) pieces.indices else pieces.indices.reversed()) {
            val piece = pieces[index]
            steps[index] = step.coerceAtMost(STEPS - 1)
            val outOfSight = if (fromTop) piece.bottom <= inView.first else piece.top >= inView.last
            if (!piece.rule && !outOfSight) step++
        }
        return steps.toList()
    }

    fun startMs(step: Int): Long = FIRST_MS + STEP_MS * step

    fun lastsMs(steps: Collection<Int>): Long = startMs(steps.maxOrNull() ?: 0) + ROW_MS

    // How far along a row is, 0 to 1, before its easing.
    fun along(ms: Float, step: Int): Float = ((ms - startMs(step)) / ROW_MS).coerceIn(0f, 1f)
}

// Nebula: where each row of an opening menu is now. Only the drawing goes by
// it (MenuRows): the rows are laid out, take touches and are read out where
// they end up from the first frame, and none has anything to be put back.
// fromPx: how far off its place, down the menu, a row starts.
internal class MenuCascade(private val steps: Map<View, Int>, private val fromPx: Float) {

    var ms = 0f

    // How much of it is there, 0 to 1. A row that came since (a fold opened)
    // is all there.
    fun shown(row: View): Float =
        steps[row]?.let { Motion.OUT.getInterpolation(CascadeMath.along(ms, it)) } ?: 1f

    fun shift(shown: Float): Float = fromPx * (1f - shown)
}

private const val AWAY_DP = 10

// Has the menu's rows come in one after the other. scroller: what they scroll
// in. above: the menu stands over what it was opened from.
internal fun MenuRows.cascadeIn(scroller: View, above: Boolean, speed: Float) {
    val groups = children.filterIsInstance<MenuRows>().filter { it.isVisible }.toList()
    val rows = children.filter { it.isVisible }.flatMap { child ->
        if (child is MenuRows) child.children.map { it to child.top } else sequenceOf(child to 0)
    }.toList()
    val pieces = rows.map { (row, down) ->
        // A row holds its icon and label; a line or gap is a bare view.
        CascadeMath.Piece(down + row.top, down + row.bottom, rule = row !is android.view.ViewGroup)
    }
    val inView = scroller.scrollY..scroller.scrollY + scroller.height
    val steps = CascadeMath.steps(pieces, inView, fromTop = !above)
    val away = AWAY_DP * resources.displayMetrics.density
    val moving = MenuCascade(rows.map { it.first }.zip(steps).toMap(), fromPx = if (above) away else -away)
    val parts = groups + this
    parts.forEach { it.cascade = moving }
    val lasts = CascadeMath.lastsMs(steps)
    val done = { parts.forEach { it.cascade = null } }
    playOpening((lasts * speed).toLong(), LinearInterpolator(), done) { share ->
        moving.ms = lasts * share
        parts.forEach(View::invalidate)
    }
}

// Runs step from 0 to 1 while the view is in its window: closed or taken over
// before the end, it goes to the end at once.
internal fun View.playOpening(ms: Long, curve: TimeInterpolator, done: () -> Unit, step: (Float) -> Unit) {
    val animator = ValueAnimator.ofFloat(0f, 1f).setDuration(ms)
    val gone = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) = animator.end()
    }
    addOnAttachStateChangeListener(gone)
    animator.interpolator = curve
    animator.addUpdateListener { step(it.animatedValue as Float) }
    animator.addListener(object : AnimatorListenerAdapter() {
        override fun onAnimationEnd(animation: Animator) {
            removeOnAttachStateChangeListener(gone)
            done()
        }
    })
    animator.start()
}
