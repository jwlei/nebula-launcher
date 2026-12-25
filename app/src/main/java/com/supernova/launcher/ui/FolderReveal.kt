package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.TimeInterpolator
import android.graphics.Outline
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.core.view.children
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
class FolderReveal(
    private val card: ViewGroup,
    private val icon: FolderIconPlace,
    private val cornerPx: Float
) : FolderOpening {

    override val openMs = OPEN_MS
    override val closeMs = CLOSE_MS

    private var restX = card.translationX
    private var restY = card.translationY

    // 0 in the icon, 1 the open card; a little past 1 on the way.
    private var progress = 0f
    private val clock = FolderClock(card, pictures = true)

    override val isRunning: Boolean get() = clock.isRunning
    override var onFrame: (() -> Unit)? = null

    // Nebula: once, as an opening card is all but its whole shape
    // (SHAPED_AT), little over a third through its time. From then it is
    // clipped by nothing (the few pixels its edges gain at once are lost in
    // the move), so what its plate draws outside it (its arrow) comes with
    // the card, not after it.
    override var onShaped: (() -> Unit)? = null
    private var shaping = false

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

    override fun prepare() {
        card.outlineProvider = outline
        card.clipToOutline = true
        apply(0f)
    }

    override fun open(durationMs: Long, onOpen: () -> Unit) {
        shaping = true
        clock.run(progress..1f, durationMs, SPRING, ::apply) {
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
    override fun close(durationMs: Long): Animator {
        clock.stop()
        shaping = false
        // Only an open card is ever lifted or moved.
        if (progress >= 1f) {
            restX = card.translationX
            restY = card.translationY
        }
        card.outlineProvider = outline
        card.clipToOutline = true
        return clock.run(progress..0f, durationMs, CLOSE, ::apply) {}
    }

    private fun apply(value: Float) {
        progress = value
        val side = min(card.width, card.height).coerceAtLeast(1)
        val scale = mix(min(icon.side / side, 1f), 1f, value)
        card.pivotX = card.width / 2f
        card.pivotY = card.height / 2f
        card.scaleX = scale
        card.scaleY = scale
        // From where the card rests at its size now: it resizes as apps are
        // taken out of it.
        card.translationX = mix(icon.x - card.left - card.width / 2f, restX, value)
        card.translationY = mix(icon.y - card.top - card.height / 2f, restY, value)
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

        // How far open a card is taken as shaped (onShaped).
        const val SHAPED_AT = 0.9f

        // The part of the way over which the contents fade in, or out.
        private const val CONTENTS_FROM = 0.15f
        private const val CONTENTS_TO = 0.65f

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
