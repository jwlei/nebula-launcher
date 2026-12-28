package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.ui.ItemPlace
import com.supernova.launcher.ui.PageItems
import com.supernova.launcher.ui.PageTransformers
import com.supernova.launcher.ui.ScrollEffect

// The Page scroll effect picker's preview (#260): two mini home pages in a
// real ViewPager2 with the real PageTransformers, swiped back and forth on
// a loop by a fake drag, so each effect looks as it does on the home screen.
// Built in code with its icons, never from a layout. Nebula: for the
// drawer's swipes, two full drawer pages on the drawer's surface. A page
// follows the finger and the scroller, which no speed setting reaches
// (Animations.pageEffects), so it plays at one speed and has no pill.
@android.annotation.SuppressLint("ViewConstructor")
class PageEffectPreviewView(
    context: Context,
    icons: List<Drawable>,
    columns: Int,
    // The drawer's surface colour, for its pages; null for home pages.
    drawerSurface: Int? = null
) : FrameLayout(context) {

    private val pager = ViewPager2(context).apply {
        isUserInputEnabled = false
        offscreenPageLimit = 1
        // The see-through pages must not draw past the box's rounded edge.
        clipChildren = true
    }

    private var effect: ScrollEffect = ScrollEffect.NONE
    private val ease = AccelerateDecelerateInterpolator()
    // How far the fake drag has gone, in pixels, toward the second page.
    private var dragged = 0f
    private val clock = PreviewClock(this, ::onFrame)

    init {
        // Most of the second page empty, as a newer page usually is; a
        // drawer's pages are full of apps up to its last.
        val second = (icons.size * SECOND_PAGE_SHARE).toInt().coerceAtLeast(1)
        val pages = listOf(icons, if (drawerSurface != null) icons.reversed() else icons.takeLast(second))
        pager.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount(): Int = pages.size
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
                object : RecyclerView.ViewHolder(FrameLayout(parent.context).apply {
                    val match = ViewGroup.LayoutParams.MATCH_PARENT
                    layoutParams = ViewGroup.LayoutParams(match, match)
                }) {}

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val frame = holder.itemView as FrameLayout
                frame.removeAllViews()
                // Each page gets icons of its own: one drawable can't sit in
                // two views.
                val own = pages[position].map { it.constantState?.newDrawable(context.resources)?.mutate() ?: it }
                frame.addView(MotionPreviewParts.page(context, own, columns))
                if (PageItems.of(frame) == null) PageItems.give(frame, PreviewItems(frame))
                letItemsOut(frame)
            }
        }
        // The sheet scrolls the first nested-scrolling view it finds, and
        // the pager's list comes before the sheet's options: left on, the
        // options never scrolled and the last ones stayed below the screen.
        pager.getChildAt(0)?.isNestedScrollingEnabled = false
        // The drawer's sheet stays while its pages turn over it.
        drawerSurface?.let { surface ->
            addView(View(context).apply { setBackgroundColor(surface) }, LayoutParams(MATCH, MATCH))
        }
        addView(pager, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    fun show(effect: ScrollEffect) {
        if (effect != this.effect) {
            this.effect = effect
            (pager.getChildAt(0) as? RecyclerView)?.let { recycler ->
                for (index in 0 until recycler.childCount) PageTransformers.resetTransforms(recycler.getChildAt(index))
            }
            pager.setPageTransformer(PageTransformers.forEffect(effect))
        }
        replay()
    }

    // From the first page again.
    fun replay() {
        if (pager.isFakeDragging) pager.endFakeDrag()
        dragged = 0f
        pager.setCurrentItem(0, false)
        if (isAttachedToWindow) clock.restart()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        clock.restart()
    }

    override fun onDetachedFromWindow() {
        clock.stop()
        super.onDetachedFromWindow()
    }

    // One loop: rest on the first page, swipe to the second, rest, swipe back.
    private fun onFrame(elapsed: Long) {
        val width = pager.width.toFloat()
        val t = elapsed % LOOP_MS
        val target = when {
            t < REST_MS -> 0f
            t < REST_MS + SWIPE_MS -> ease.getInterpolation((t - REST_MS) / SWIPE_MS.toFloat())
            t < 2 * REST_MS + SWIPE_MS -> 1f
            else -> 1f - ease.getInterpolation((t - 2 * REST_MS - SWIPE_MS) / SWIPE_MS.toFloat())
        } * width
        val moves = width > 0f && target != dragged && (pager.isFakeDragging || pager.beginFakeDrag())
        if (moves) {
            // A drag toward the next page moves the finger left: negative.
            pager.fakeDragBy(dragged - target)
            dragged = target
        }
        // Let go at either page, as a finger would.
        if (pager.isFakeDragging && (target == 0f || target == width)) pager.endFakeDrag()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw) post { replay() }
    }

    private companion object {
        const val REST_MS = 700L
        const val SWIPE_MS = 650L
        const val LOOP_MS = 2 * (REST_MS + SWIPE_MS)
        const val SECOND_PAGE_SHARE = 0.4f
        const val MATCH = LayoutParams.MATCH_PARENT
    }
}

// An icon on its way across is outside its row, which would cut it there.
private fun letItemsOut(group: ViewGroup) {
    group.clipChildren = false
    group.clipToPadding = false
    for (i in 0 until group.childCount) (group.getChildAt(i) as? ViewGroup)?.let(::letItemsOut)
}

// A mini page's icons: MotionPreviewParts.page's column of rows.
private class PreviewItems(frame: ViewGroup) : PageItems(frame) {

    private val rows: ViewGroup? get() = (holder.getChildAt(0) as? ViewGroup)?.getChildAt(0) as? ViewGroup

    override fun forEach(action: (View) -> Unit) {
        val rows = rows ?: return
        for (i in 0 until rows.childCount) {
            val row = rows.getChildAt(i) as ViewGroup
            for (column in 0 until row.childCount) action(row.getChildAt(column))
        }
    }

    override fun locate(item: View, into: ItemPlace) {
        val row = item.parent as ViewGroup
        into.set(row.indexOfChild(item).toFloat(), 1f, row.childCount, large = false)
    }
}
