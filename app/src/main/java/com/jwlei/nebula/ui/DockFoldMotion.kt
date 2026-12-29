package com.jwlei.nebula.ui

import android.animation.ValueAnimator
import android.graphics.Color
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import com.jwlei.nebula.R
import kotlin.math.abs

// Nebula: the home screen's dock as it expands and folds (DockFold): the bar
// grows upward over its upper rows and back down to the rows always showing
// (DockGridLayout.reveal), in a short move of its own, not under the finger.
// Expanded it lies over what stands above the folded dock: the page's
// bottom, the page dots, a search bar. All of that steps back behind it,
// darkened as far as the rows show (`dim`, a black view over the home
// screen and under the lifted bar), so the dock's upper rows read as the
// dock's with no background of its own too, and the page as out of reach.
class DockFoldMotion(private val bar: DockGridLayout, private val dim: View) {

    private var running: ValueAnimator? = null
    private var target = bar.reveal
    // How dark the home screen is behind the whole dock, 0 to 1.
    private var shade = 0f

    init {
        // Lifted over its neighbours, it casts no shadow of the system's:
        // the dock's own is drawn for it (CastShadow).
        bar.outlineAmbientShadowColor = Color.TRANSPARENT
        bar.outlineSpotShadowColor = Color.TRANSPARENT
    }

    // ms: the whole way's time, 0 to be there at once (animations off, a
    // dock just built). shadePercent: how dark the home screen gets behind
    // the expanded dock (DockFold.shadePercent).
    fun show(expanded: Boolean, ms: Long, shadePercent: Int = 0) {
        val to = if (expanded) 1f else 0f
        if (expanded) shade = shadePercent.coerceIn(0, PERCENT) / PERCENT.toFloat()
        if (target == to && (running != null || bar.reveal == to)) return
        target = to
        running?.cancel()
        running = null
        val way = abs(to - bar.reveal)
        val seen = bar.isLaidOut && bar.isShown
        if (ms <= 0L || way == 0f || !seen) {
            reveal(to)
            return
        }
        running = ValueAnimator.ofFloat(bar.reveal, to).apply {
            duration = (ms * way).toLong()
            interpolator = EASE
            addUpdateListener { reveal(it.animatedValue as Float) }
            start()
        }
    }

    // Folded this instant and laid out so, for what draws the bar before
    // the next layout pass (edit mode's picture of it, EditHomeChrome). Its
    // bottom edge stays where it is.
    fun foldNow() {
        running?.cancel()
        running = null
        target = 0f
        reveal(0f)
        if (!bar.isLaidOut) return
        bar.measure(
            View.MeasureSpec.makeMeasureSpec(bar.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        bar.layout(bar.left, bar.bottom - bar.measuredHeight, bar.right, bar.bottom)
    }

    // The bar stays lifted over the shade for as long as any of its upper
    // rows show.
    private fun reveal(part: Float) {
        bar.reveal = part
        bar.translationZ = if (part > 0f) bar.resources.displayMetrics.density * LIFT_DP else 0f
        dim.alpha = part * shade
        dim.visibility = if (part > 0f && shade > 0f) View.VISIBLE else View.GONE
    }

    private companion object {
        const val LIFT_DP = 1f
        const val PERCENT = 100
        val EASE = PathInterpolator(0.2f, 0f, 0f, 1f)
    }
}

// Nebula: the foldable dock for a screen reader, which keeps swipes for
// itself: the bar has an action that expands it and one that folds it, and
// says which it now is.
object DockFoldSpeech {

    // The action the dock has now: none for one that doesn't expand.
    fun sync(bar: View, fold: DockFold, expandable: Boolean) {
        (bar.getTag(R.id.tag_dock_fold_action) as? Int)?.let { ViewCompat.removeAccessibilityAction(bar, it) }
        bar.setTag(R.id.tag_dock_fold_action, null)
        if (!expandable) return
        val label = bar.context.getString(if (fold.expanded) R.string.dock_fold_action else R.string.dock_expand_action)
        val id = ViewCompat.addAccessibilityAction(bar, label) { _, _ -> fold.on(DockFold.Event.TOGGLE) }
        bar.setTag(R.id.tag_dock_fold_action, id)
        // The bar's own delegate (DockPageSpeech) is kept; this only makes
        // sure there is one to hand the action over.
        if (ViewCompat.getAccessibilityDelegate(bar) == null) {
            ViewCompat.setAccessibilityDelegate(bar, AccessibilityDelegateCompat())
        }
    }

    fun announce(bar: View, expanded: Boolean) {
        bar.announceForAccessibility(
            bar.context.getString(if (expanded) R.string.dock_expanded_desc else R.string.dock_folded_desc)
        )
    }
}
