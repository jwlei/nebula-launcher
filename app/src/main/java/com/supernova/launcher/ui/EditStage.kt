package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.core.animation.doOnEnd
import androidx.core.graphics.withClip
import androidx.core.graphics.withSave
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.databinding.ActivityLauncherBinding
import com.supernova.launcher.runLogged
import kotlin.math.roundToInt

// Nebula: the home pages in edit mode, each a small home screen of its own:
// the wallpaper, the page and the dock and search bar, at one scale. The page
// itself stays the pager's live one, put on its card with the pager; a view
// under the pager draws the wallpaper (EditStageBack), one over it the dock
// and what marks a page out (EditStageFront). Both are made the first time
// edit mode opens and stay, GONE while it is closed.
class EditStage(binding: ActivityLauncherBinding, internal val chrome: EditHomeChrome) {

    private val root = binding.root
    private val pager = binding.workspacePager
    private val density = root.resources.displayMetrics.density

    private val back = EditStageBack(root.context, this)
    private val front = EditStageFront(root.context, this)
    internal val cells = EditCells(pager) { back.invalidate() }

    internal var card = EditCard.FULL
        private set
    internal var open = 0f
        private set
    private var motion: ValueAnimator? = null

    // Where the pages are headed with edit mode open; null while it closes.
    private var target: EditCard? = null

    // What the last frame was laid out from.
    private var laidOut = 0
    private val shown get() = back.isVisible

    // Before every frame while it shows: a swipe moves the pager's pages, and
    // a page bound anew comes without its place.
    private val follow = ViewTreeObserver.OnPreDrawListener {
        if (shown) place()
        true
    }

    // A page that leaves the pager while the stage shows goes into the pager's
    // cache, and hide() only reaches the pages still there: it would come back
    // on the home screen small and shifted, as the stage last held it.
    private val leaving = object : RecyclerView.OnChildAttachStateChangeListener {
        override fun onChildViewAttachedToWindow(view: View) = Unit

        override fun onChildViewDetachedFromWindow(view: View) {
            if (shown) view.release()
        }
    }

    init {
        (pager.getChildAt(0) as? RecyclerView)?.addOnChildAttachStateChangeListener(leaving)
        val fill = ViewGroup.LayoutParams.MATCH_PARENT
        listOf(back, front).forEach { it.visibility = View.GONE }
        root.addView(back, root.indexOfChild(pager), ViewGroup.LayoutParams(fill, fill))
        root.addView(front, root.indexOfChild(pager) + 1, ViewGroup.LayoutParams(fill, fill))
        root.watchTreeWhileInWindow(
            add = { addOnPreDrawListener(follow) },
            remove = { removeOnPreDrawListener(follow) }
        )
    }

    // The pages go to card, opening or from where they are now. The scroll
    // effect is off meanwhile: these are the places the pages have.
    internal fun show(card: EditCard, durationMs: Long) {
        if (!shown) {
            pager.setPageTransformer(null)
            back.wallpaper.refresh()
            back.visibility = View.VISIBLE
            front.visibility = View.VISIBLE
        }
        // On their way there already: left to arrive.
        if (card == target) return
        target = card
        move(card, 1f, durationMs) {}
    }

    // Back to the home screen as it was; closed runs once it is there.
    internal fun hide(durationMs: Long, closed: () -> Unit) {
        target = null
        cells.goOut()
        move(EditCard.FULL, 0f, durationMs) {
            back.visibility = View.GONE
            front.visibility = View.GONE
            pager.forEachPage { it.release() }
            closed()
        }
    }

    private fun move(to: EditCard, openTo: Float, durationMs: Long, arrived: () -> Unit) {
        // Let go of first: cut short, it must not finish as if it had arrived.
        motion.also { motion = null }?.cancel()
        val from = card
        val openFrom = open
        if (durationMs <= 0L || (from == to && openFrom == openTo)) {
            set(to, openTo)
            arrived()
            return
        }
        motion = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = Motion.OUT
            addUpdateListener {
                val share = it.animatedValue as Float
                set(from.toward(to, share), openFrom + (openTo - openFrom) * share)
            }
            doOnEnd {
                if (motion === it) {
                    motion = null
                    set(to, openTo)
                    arrived()
                }
            }
            start()
        }
    }

    private fun set(card: EditCard, open: Float) {
        this.card = card
        this.open = open
        place()
    }

    internal fun carousel() =
        EditCarousel(root.width, root.height, card, EditCarousel.GAP_DP * density, open)

    // The page a point of the window is on: 0 the one in view, -1 and 1 those
    // left and right of it, null for none, or no page there.
    fun pageAt(x: Float, y: Float): Int? =
        carousel().pageAt(x, y)?.takeIf { p -> places().any { it.roundToInt() == p } }

    // The pages the pager has, as places from the one in view. None while
    // PageDragController shows its own pictures of them over a clear pager.
    internal fun places(): List<Float> {
        val width = pager.width
        if (width <= 0 || pager.alpha == 0f) return emptyList()
        return buildList { pager.forEachPage { add(it.left / width.toFloat()) } }
    }

    private fun place() {
        val carousel = carousel()
        val width = pager.width.coerceAtLeast(1)
        val shift = carousel.pager(pager.left, pager.top, width)
        pager.pivotX = width / 2f
        pager.pivotY = 0f
        pager.take(shift)
        var now = listOf(card, open, pager.alpha).hashCode()
        pager.forEachPage {
            it.flatten()
            it.take(carousel.inPager(it.left / width.toFloat(), it.left, pager.left, pager.top))
            now = HASH * now + it.left
        }
        if (now == laidOut) return
        laidOut = now
        redraw()
    }

    fun redraw() {
        back.invalidate()
        front.invalidate()
    }

    // A page's corners at full size.
    internal val corner: Float get() = back.corner()

    // A whole small home screen, for a picture of a page being carried
    // (PageDragController), on a canvas in the window's px.
    internal fun drawScreen(canvas: Canvas, page: View) = canvas.withClip(back.outline(1f)) {
        if (!back.drawUnder(this)) drawColor(PLATE)
        cells.drawPage(this, page, card.scale, 0f, open)
        logged("draw dragged page") {
            translate(pager.left.toFloat(), pager.top.toFloat())
            page.draw(this)
        }
        logged("draw dragged page's dock") { chrome.picture?.let { drawPicture(it) } }
    }

    private companion object {
        const val HASH = 31

        // Under a carried page's picture with no wallpaper to draw on it.
        const val PLATE = 0x33FFFFFF
    }
}

// A view that can't be drawn to a picture is left out of it, and leaves the
// canvas as it was.
private inline fun Canvas.logged(what: String, draw: () -> Unit) {
    withSave { runLogged(what) { draw() } }
}

private inline fun ViewPager2.forEachPage(action: (View) -> Unit) {
    val list = getChildAt(0) as? ViewGroup ?: return
    for (i in 0 until list.childCount) action(list.getChildAt(i))
}

private fun View.take(shift: EditCarousel.Shift) {
    scaleX = shift.scale
    scaleY = shift.scale
    translationX = shift.x
    translationY = shift.y
}

// What a scroll effect may have left on a page, off again: a page taken from
// the pager's cache comes back as its last swipe left it, clear or turned.
private fun View.flatten() {
    PageItems.of(this)?.putBack()
    pivotX = 0f
    pivotY = 0f
    alpha = 1f
    rotation = 0f
    rotationX = 0f
    rotationY = 0f
    translationZ = 0f
    val sides = clipBounds
    // Wipe cuts a page part way across; cut at its own sides, as the
    // adapter has it.
    if (sides != null && (sides.left != 0 || sides.right != width)) {
        clipBounds = Rect(0, -height, width, height * 2)
    }
}

private fun View.release() {
    flatten()
    take(EditCarousel.Shift(1f, 0f, 0f))
    resetPivot()
}
