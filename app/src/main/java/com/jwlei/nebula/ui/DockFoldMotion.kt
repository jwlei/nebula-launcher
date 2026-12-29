package com.jwlei.nebula.ui

import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import com.jwlei.nebula.R
import kotlin.math.abs
import kotlin.math.roundToInt

// Nebula: the home screen's dock as it expands and folds (DockFold): the bar
// grows upward over its upper rows and back down to the rows always showing
// (DockGridLayout.reveal), in a short move of its own, not under the finger.
// Expanded it lies over what stands above the folded dock: the page's
// bottom, the page dots, a search bar. All of that steps back behind it,
// darkened and blurred as far as the rows show and as the Dock page's Behind
// the expanded dock says (DockBehind): `dim`, a black view over the home
// screen and under the lifted bar and `arrow`, the swipe indicator that rides
// it, and a blur. That is two: one on the home screen's own views (`views`),
// from Android 12, and the window's on the wallpaper behind it (`wallpaper`,
// WindowBlur), where the phone blurs behind windows; elsewhere the wallpaper
// stays sharp. The dock is none of them and is never blurred. Folded, there
// is no shade and no blur.
class DockFoldMotion(
    private val bar: DockGridLayout,
    private val arrow: View,
    private val dim: View,
    private val behind: Behind
) {

    class Behind(val views: List<View>, val wallpaper: WindowBlur.Source)

    private var running: ValueAnimator? = null
    private var target = bar.reveal
    // How dark the home screen is behind the whole dock, 0 to 1.
    private var shade = 0f
    // How blurred it is there, as a radius in px, and the one its views have.
    private var blurPx = 0f
    private var blurred = 0

    init {
        // Lifted over its neighbours, it casts no shadow of the system's:
        // the dock's own is drawn for it (CastShadow).
        bar.outlineAmbientShadowColor = Color.TRANSPARENT
        bar.outlineSpotShadowColor = Color.TRANSPARENT
    }

    // ms: the whole way's time, 0 to be there at once (animations off, a
    // dock just built). dimPercent, blurPercent: how dark and how blurred
    // the home screen gets behind the expanded dock (DockBehind).
    fun show(expanded: Boolean, ms: Long, dimPercent: Int = 0, blurPercent: Int = 0) {
        val to = if (expanded) 1f else 0f
        shade = dimPercent.coerceIn(0, PERCENT) / PERCENT.toFloat()
        behind.wallpaper.setStrength(DockBehind.windowStrength(blurPercent))
        blurPx = if (DockBehind.canBlur) {
            blurPercent.coerceIn(0, PERCENT) / PERCENT.toFloat() *
                DockBehind.BLUR_MAX_DP * bar.resources.displayMetrics.density
        } else {
            0f
        }
        if (target == to && (running != null || bar.reveal == to)) {
            // Where it is already: the amounts alone may be new.
            if (running == null) reveal(to)
            return
        }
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

    // The bar and its arrow stay lifted over the shade for as long as any of
    // its upper rows show.
    private fun reveal(part: Float) {
        bar.reveal = part
        val lift = if (part > 0f) bar.resources.displayMetrics.density * LIFT_DP else 0f
        bar.translationZ = lift
        arrow.translationZ = lift
        // A search bar with a shadow is raised by more than that, over the
        // shade and the rows: it goes down among the rest behind them.
        behind.views.forEach { it.translationZ = if (part > 0f) -it.elevation else 0f }
        dim.alpha = part * shade
        dim.visibility = if (part > 0f && shade > 0f) View.VISIBLE else View.GONE
        blurViews((part * blurPx).roundToInt())
        behind.wallpaper.setProgress(part)
    }

    // The home screen's views blurred by so much, none at 0: a whole px at a
    // time, so a frame that changes nothing sets nothing.
    private fun blurViews(radius: Int) {
        if (radius == blurred || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        blurred = radius
        val effect = if (radius <= 0) {
            null
        } else {
            RenderEffect.createBlurEffect(radius.toFloat(), radius.toFloat(), Shader.TileMode.CLAMP)
        }
        behind.views.forEach { it.setRenderEffect(effect) }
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
