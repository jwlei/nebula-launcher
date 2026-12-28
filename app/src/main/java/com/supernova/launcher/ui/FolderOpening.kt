package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.graphics.Matrix
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.children
import com.supernova.launcher.R
import kotlin.math.min

// Nebula: a folder's window coming out of its icon and going back into it,
// one class for each FolderAnimation. FolderPopup runs it, with the shade, the
// blur and the arrow beside it.
interface FolderOpening {

    // How long each way takes, before the animation speed.
    val openMs: Long
    val closeMs: Long

    // The card moves on its own until it is open.
    val isRunning: Boolean

    // After each frame's move, in the same frame: the folder's blur follows
    // the card with it.
    var onFrame: (() -> Unit)?

    // Once, as an opening card is all but its whole shape and clipped by
    // nothing: its arrow comes then.
    var onShaped: (() -> Unit)?

    // In the icon, for the frames before open().
    fun prepare()

    fun open(durationMs: Long, onOpen: () -> Unit)

    // Back into the icon from wherever the card is, still opening or not. Not
    // started.
    fun close(durationMs: Long): Animator

    companion object {
        // Without an icon to come from (a search result's row, a gesture), or
        // for Apps fly out none of whose apps the icon shows, it is the default.
        fun of(animation: FolderAnimation, scene: FolderScene): FolderOpening {
            val known = scene.icon.image != null
            return when {
                known && animation == FolderAnimation.UNFOLD -> FolderUnfold(scene)
                known && animation == FolderAnimation.FAN -> FolderFan(scene)
                known && animation == FolderAnimation.FLY ->
                    scene.flying().takeIf { it.isNotEmpty() }?.let { FolderFly(scene, it) }
                else -> null
            } ?: FolderReveal(scene.card, scene.icon, scene.cornerPx)
        }
    }
}

// What an opening moves. card: laid out, and where it rests. cornerPx: its
// own corners, the smallest of them, so no outline cuts into what it ends as.
class FolderScene(
    val card: ViewGroup,
    val icon: FolderIconPlace,
    val cornerPx: Float,
    val apps: Apps
) {
    // An app on the card: its tile, with the icon and the label in it.
    class Tile(val id: String, val view: View, val icon: View, val label: View)

    interface Apps {
        // The tiles in view on the card now, in the folder's order.
        fun tiles(): List<Tile>

        // Whether the tile still shows its app: they are used again.
        fun holds(tile: Tile): Boolean

        // What stands on the card besides them: its name, its page dots.
        val beside: List<View>

        // What the tiles are cut by at rest; null for nothing.
        val frame: View?

        // The apps the folder's icon draws, by id, in its order.
        fun inIcon(): List<String>
    }

    // The apps to fly from the icon, or back to it, as both are now.
    internal fun flying(): List<FolderFlight> = FolderFlight.of(apps.inIcon(), icon.appsShown())
}

// The folder's icon in the coordinates of the card's parent: its middle, not
// its label's or its cell's, and its side. image: null where there is none.
class FolderIconPlace(val x: Float, val y: Float, val side: Float, val image: ImageView?) {

    // The icon as it is drawn now, null for one that is no picture of its
    // apps (a picked icon, a swipe folder's first app) or is gone.
    private fun drawn(): FolderIconDrawable? {
        val shown = image?.takeIf { it.isAttachedToWindow }?.drawable
        return (if (shown is BadgeDrawable) shown.icon else shown) as? FolderIconDrawable
    }

    internal fun appsShown(): FolderFlight.Shown? {
        val icon = drawn() ?: return null
        val values = FloatArray(MATRIX_SIZE).also(checkNotNull(image).imageMatrix::getValues)
        return FolderFlight.Shown(icon.appsDrawn, icon.memberCount, icon.intrinsicWidth * values[Matrix.MSCALE_X])
    }

    companion object {
        private const val FALLBACK_DP = 48
        private const val MATRIX_SIZE = 9

        // The icon alone, not its label or the rest of its cell. A folder
        // opened from somewhere else (a search result) comes out of the
        // middle of it, at an icon's size.
        fun of(anchor: View, card: View): FolderIconPlace {
            val icon = iconOf(anchor)
            val from = icon ?: anchor
            val at = IntArray(2).also(from::getLocationOnScreen)
            // Where the icon is when it isn't pushed in: its press is about its
            // centre.
            val x = at[0] + from.width * from.scaleX / 2f
            val y = at[1] + from.height * from.scaleY / 2f
            val fallback = card.resources.displayMetrics.density * FALLBACK_DP
            val side = icon?.let { min(it.width, it.height).toFloat() }?.takeIf { it > 0f } ?: fallback
            val parentAt = IntArray(2).also((card.parent as View)::getLocationOnScreen)
            return FolderIconPlace(x - parentAt[0], y - parentAt[1], side, icon as? ImageView)
        }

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
    }
}

// The animator an opening runs on, one way at a time. pictures: what is on the
// card only fades, so it is kept as pictures meanwhile (FullRate).
internal class FolderClock(private val card: ViewGroup, private val pictures: Boolean) {

    private var running: ValueAnimator? = null

    val isRunning: Boolean get() = running != null

    fun stop() {
        running?.cancel()
    }

    // Not started. onEnd: not run for one that is stopped.
    fun run(
        way: ClosedFloatingPointRange<Float>,
        durationMs: Long,
        curve: TimeInterpolator?,
        frame: (Float) -> Unit,
        onEnd: () -> Unit
    ): ValueAnimator = ValueAnimator.ofFloat(way.start, way.endInclusive).apply {
        duration = durationMs
        interpolator = curve
        addUpdateListener { frame(it.animatedValue as Float) }
        addListener(object : AnimatorListenerAdapter() {
            private var cancelled = false

            override fun onAnimationStart(animation: Animator) = FullRate.begin(card, pictures)

            override fun onAnimationCancel(animation: Animator) {
                cancelled = true
            }

            override fun onAnimationEnd(animation: Animator) {
                FullRate.end(card, pictures)
                if (running === animation) running = null
                if (!cancelled) onEnd()
            }
        })
        running = this
    }
}

// An opening told by the clock in milliseconds, each part of it on a curve of
// its own; the close takes every part from wherever it is.
internal abstract class FolderStaged(
    protected val scene: FolderScene,
    final override val openMs: Long,
    final override val closeMs: Long,
    pictures: Boolean
) : FolderOpening {

    protected val card: ViewGroup = scene.card

    // Where the card rests.
    protected var restX = card.translationX
        private set
    protected var restY = card.translationY
        private set

    private val clock = FolderClock(card, pictures)
    private var open = false
    private var shaping = false

    override val isRunning: Boolean get() = clock.isRunning
    override var onFrame: (() -> Unit)? = null
    override var onShaped: (() -> Unit)? = null

    // Whether the card is all but its whole shape.
    protected abstract val shaped: Boolean

    // The tiles that move are taken, before the first frame.
    protected open fun start() = Unit

    // The picture this many ms into the opening.
    protected abstract fun opening(ms: Float)

    // The card is clipped by nothing from here on.
    protected open fun unclip() = Unit

    // Nothing on the card is moved or faded any longer.
    protected open fun putBack() = Unit

    // The close starts. fromOpen: at rest, scrolled anywhere, its apps changed
    // maybe; else from the middle of the opening.
    protected abstract fun leave(fromOpen: Boolean)

    // The picture with this much of the close done, 0 to 1.
    protected abstract fun leaving(done: Float)

    override fun prepare() = opening(0f)

    override fun open(durationMs: Long, onOpen: () -> Unit) {
        shaping = true
        start()
        clock.run(0f..openMs.toFloat(), durationMs, null, ::openTo) {
            open = true
            putBack()
            onOpen()
        }.start()
    }

    private fun openTo(ms: Float) {
        opening(ms)
        if (shaping && shaped) {
            shaping = false
            unclip()
            onShaped?.invoke()
        }
        onFrame?.invoke()
    }

    override fun close(durationMs: Long): Animator {
        clock.stop()
        shaping = false
        // Only an open card is ever lifted clear of the keyboard, or moved as
        // it resized.
        if (open) {
            restX = card.translationX
            restY = card.translationY
        }
        leave(open)
        open = false
        return clock.run(0f..1f, durationMs, null, {
            leaving(it)
            onFrame?.invoke()
        }, ::putBack)
    }
}

// How far a part of an opening is, 0 to 1, when it runs from one time to
// another.
internal fun partOf(now: Float, from: Float, to: Float, ease: (Float) -> Float = { it }): Float =
    ease(((now - from) / (to - from)).coerceIn(0f, 1f))

internal fun mix(from: Float, to: Float, at: Float): Float = from + (to - from) * at
