package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.graphics.Outline
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.core.view.children
import com.supernova.launcher.R
import kotlin.math.min

// A folder's card coming out of its icon, and going back into it.
//
// It starts as a round tile over the icon, at the icon's size, and opens out
// into the card. Its edges and corners move on their own, as its outline, so
// nothing in it is stretched, and its contents fade in on the way. The
// shadow follows the outline.
//
// card: laid out, and where it rests. cornerPx: its own corners, the
// smallest of them, so the outline never cuts into what it ends as.
class FolderReveal(private val card: ViewGroup, anchor: View, private val cornerPx: Float) {

    private var restX = card.translationX
    private var restY = card.translationY

    // The icon's centre, in the card's parent, and its size.
    private val iconX: Float
    private val iconY: Float
    private val iconPx: Float

    // 0 in the icon, 1 the open card; a little past 1 on the way.
    private var progress = 0f
    private var running: ValueAnimator? = null

    // The card moves on its own until it is open.
    val isRunning: Boolean get() = running != null

    // After each frame's move, in the same frame: the folder's blur follows
    // the card with it.
    var onFrame: (() -> Unit)? = null

    // Nebula: once, as an opening card is all but its whole shape
    // (SHAPED_AT). That is little over a third through its time: the rest
    // is the last of the way, the spring's small step past the end and
    // back. From then it is clipped by nothing (the few pixels its edges
    // gain at once are lost in the move), so what its plate draws outside
    // it (its arrow) can show, and comes with the card, not after it.
    var onShaped: (() -> Unit)? = null
    private var shaping = false

    init {
        // The icon alone, not its label or the rest of its cell. A folder
        // opened from somewhere else (a search result) comes out of the
        // middle of it, at an icon's size.
        val icon: View? = iconOf(anchor)
        val from = icon ?: anchor
        val at = IntArray(2).also(from::getLocationOnScreen)
        // Where the icon is when it isn't pushed in: its press is about its
        // centre.
        val fromX = at[0] + from.width * from.scaleX / 2f
        val fromY = at[1] + from.height * from.scaleY / 2f
        val fallback = card.resources.displayMetrics.density * FALLBACK_ICON_DP
        iconPx = icon?.let { min(it.width, it.height).toFloat() }?.takeIf { it > 0f } ?: fallback
        val parentAt = IntArray(2).also((card.parent as View)::getLocationOnScreen)
        iconX = fromX - parentAt[0]
        iconY = fromY - parentAt[1]
    }

    private val outline = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val shape = progress.coerceIn(0f, 1f)
            val side = min(view.width, view.height).toFloat()
            val halfWidth = mix(side, view.width.toFloat(), shape) / 2f
            val halfHeight = mix(side, view.height.toFloat(), shape) / 2f
            val centerX = view.width / 2f
            val centerY = view.height / 2f
            outline.setRoundRect(
                (centerX - halfWidth).toInt(), (centerY - halfHeight).toInt(),
                (centerX + halfWidth).toInt(), (centerY + halfHeight).toInt(),
                mix(side / 2f, cornerPx, shape)
            )
        }
    }

    // In the icon, for the frames before open().
    fun prepare() {
        card.outlineProvider = outline
        card.clipToOutline = true
        apply(0f)
    }

    fun open(durationMs: Long, onOpen: () -> Unit) {
        shaping = true
        run(1f, durationMs, SPRING) {
            unclip()
            onOpen()
        }.start()
    }

    // The card's own background shapes it again, as it resizes.
    private fun unclip() {
        card.outlineProvider = ViewOutlineProvider.BACKGROUND
        card.clipToOutline = false
    }

    // Back into the icon, from wherever the card is: still opening, lifted
    // clear of the keyboard, or moved as it resized. Not started.
    fun close(durationMs: Long): Animator {
        running?.cancel()
        shaping = false
        // Only an open card is ever lifted or moved.
        if (progress >= 1f) {
            restX = card.translationX
            restY = card.translationY
        }
        card.outlineProvider = outline
        card.clipToOutline = true
        return run(0f, durationMs, CLOSE) {}
    }

    private fun run(to: Float, durationMs: Long, curve: TimeInterpolator, onEnd: () -> Unit): ValueAnimator =
        ValueAnimator.ofFloat(progress, to).apply {
            duration = durationMs
            interpolator = curve
            addUpdateListener { apply(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationStart(animation: Animator) = FullRate.begin(card)

                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    FullRate.end(card)
                    if (running === animation) running = null
                    if (!cancelled) onEnd()
                }
            })
            running = this
        }

    private fun apply(value: Float) {
        progress = value
        val side = min(card.width, card.height).coerceAtLeast(1)
        val scale = mix(min(iconPx / side, 1f), 1f, value)
        card.pivotX = card.width / 2f
        card.pivotY = card.height / 2f
        card.scaleX = scale
        card.scaleY = scale
        // From where the card rests at its size now: it resizes as apps are
        // taken out of it.
        card.translationX = mix(iconX - card.left - card.width / 2f, restX, value)
        card.translationY = mix(iconY - card.top - card.height / 2f, restY, value)
        val contents = ((value - CONTENTS_FROM) / (CONTENTS_TO - CONTENTS_FROM)).coerceIn(0f, 1f)
        card.children.forEach { it.alpha = contents }
        card.invalidateOutline()
        if (shaping && value >= SHAPED_AT) {
            shaping = false
            unclip()
            onShaped?.invoke()
        }
        onFrame?.invoke()
    }

    companion object {
        // Nebula: on the shared motion scale.
        const val OPEN_MS = Motion.LONG_MS
        const val CLOSE_MS = Motion.MEDIUM_MS

        private const val FALLBACK_ICON_DP = 48

        // How far open a card is taken as shaped (onShaped).
        const val SHAPED_AT = 0.9f

        // The part of the way over which the contents fade in, or out.
        private const val CONTENTS_FROM = 0.15f
        private const val CONTENTS_TO = 0.65f

        private fun mix(from: Float, to: Float, at: Float) = from + (to - from) * at

        // An icon tile's own image: the anchor itself, or a child of it. A
        // search through everything under it found, for an anchor that is a
        // whole page (a folder opened from search, Private apps from a
        // gesture), the first home icon on it, often off-screen.
        private fun iconOf(anchor: View): View? =
            if (anchor.id == R.id.icon || anchor.id == R.id.appIcon) {
                anchor
            } else {
                (anchor as? ViewGroup)?.children?.firstOrNull { it.id == R.id.icon || it.id == R.id.appIcon }
            }

        // Quick away, and one small step past the end (about 1.5%) before it
        // settles. Halfway by about a fifth of its time, so the growth shows.
        private val SPRING = TimeInterpolator { t -> FolderSpring.at(t) }

        // Away at once, without being over in the first few frames. Nebula:
        // the launcher's own out curve, as everything else that goes.
        private val CLOSE: TimeInterpolator = Motion.OUT
    }
}

// The opening's curve: a damped spring let go at 0, settling on 1.
object FolderSpring {
    private const val DECAY = 6.2
    private const val SWING = 4.65

    fun at(t: Float): Float = when {
        t <= 0f -> 0f
        t >= 1f -> 1f
        else -> {
            val swing = kotlin.math.cos(SWING * t) + DECAY / SWING * kotlin.math.sin(SWING * t)
            (1.0 - kotlin.math.exp(-DECAY * t) * swing).toFloat()
        }
    }
}
