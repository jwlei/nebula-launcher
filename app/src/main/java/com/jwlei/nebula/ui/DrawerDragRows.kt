package com.jwlei.nebula.ui

import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2

// Nebula: where the drawer's items are on the screen while one is dragged
// among them (DrawerReorderDrag): the rows of its list, or the tiles of the
// page in view. What the drag does with them is the same for both. A point is
// in area's coordinates, and a row is named by its item's key
// (AppDrawerAdapter.itemKeyAt).
interface DrawerDragRows {
    val area: ViewGroup

    // Which way the rows go by under a finger that stays, below 0 for back;
    // 0 while they stand still.
    val going: Int

    // moved: the rows went by or changed places under the finger. attached: a
    // row came on screen, or one off it is to be seen again.
    fun begin(moved: () -> Unit, attached: (row: View, on: Boolean) -> Unit)
    fun end()

    fun shown(): List<View>
    fun under(x: Float, y: Float): View?
    fun keyOf(row: View): String?

    // Whose place an item takes held where there is no row; null for none.
    fun placeWithout(held: String): String?

    // The finger is there: near an end, what is past it comes in. top: how
    // far down the area something lies over it.
    fun near(x: Float, y: Float, top: Int)
    fun still()

    // The drag gave the adapter's items another order.
    fun reordered()
}

// The row an item's view is in, or is.
internal fun DrawerDragRows.rowOf(anchor: View): View? {
    val rows = shown().toSet()
    return generateSequence(anchor) { it.parent as? View }.firstOrNull { it in rows }
}

// The drawer's list. Near its top or foot it scrolls while the finger stays.
internal class ListDragRows(private val list: RecyclerView, private val adapter: AppDrawerAdapter) : DrawerDragRows {

    private val handler = Handler(Looper.getMainLooper())
    private var moved: () -> Unit = {}
    private var attached: AttachedRows? = null
    private var scrollBy = 0

    override val area: ViewGroup get() = list
    override val going: Int get() = scrollBy.takeIf(list::canScrollVertically) ?: 0

    private val scroll = object : Runnable {
        override fun run() {
            if (scrollBy == 0) return
            list.scrollBy(0, scrollBy)
            moved()
            handler.postDelayed(this, SCROLL_FRAME_MS)
        }
    }

    override fun begin(moved: () -> Unit, attached: (row: View, on: Boolean) -> Unit) {
        this.moved = moved
        this.attached = AttachedRows(attached).also(list::addOnChildAttachStateChangeListener)
    }

    override fun end() {
        still()
        attached?.let(list::removeOnChildAttachStateChangeListener)
        attached = null
    }

    override fun shown(): List<View> = list.children.toList()
    override fun under(x: Float, y: Float): View? = list.findChildViewUnder(x, y)
    override fun keyOf(row: View): String? = adapter.itemKeyAt(list.getChildAdapterPosition(row))
    override fun placeWithout(held: String): String? = null

    override fun near(x: Float, y: Float, top: Int) {
        val edge = list.context.dp(SCROLL_EDGE_DP)
        val foot = list.height - ((list as? EdgeFadeRecyclerView)?.bottomCut ?: 0)
        val wanted = when {
            y > foot - edge -> list.context.dp(SCROLL_STEP_DP)
            y < top + edge -> -list.context.dp(SCROLL_STEP_DP)
            else -> 0
        }
        if (wanted == scrollBy) return
        scrollBy = wanted
        handler.removeCallbacks(scroll)
        if (wanted != 0) handler.post(scroll)
    }

    override fun still() {
        scrollBy = 0
        handler.removeCallbacks(scroll)
    }

    // The adapter is the list's own.
    override fun reordered() = Unit

    private companion object {
        const val SCROLL_EDGE_DP = 56
        const val SCROLL_STEP_DP = 10
        const val SCROLL_FRAME_MS = 16L
    }
}

// The paged style: each page a list of its own, cut from the drawer's. Held at
// a side of the screen, the page there comes in (DrawerDragPages).
internal class PageDragRows(
    private val pager: ViewPager2,
    pages: () -> Int,
    motion: () -> Boolean,
    // Cuts the pages again from the drawer's list.
    private val cut: () -> Unit
) : DrawerDragRows {

    private val outer = pager.getChildAt(0) as RecyclerView
    private val turns = PageTurns(pager, pages, motion)
    private var tiles: PageTiles? = null

    override val area: ViewGroup get() = pager
    override val going: Int get() = 0

    override fun begin(moved: () -> Unit, attached: (row: View, on: Boolean) -> Unit) {
        tiles = PageTiles(outer, AttachedRows(attached)).also { it.watch() }
        turns.begin(moved)
    }

    override fun end() {
        turns.end()
        tiles?.leave()
        tiles = null
    }

    override fun shown(): List<View> =
        outer.children.filterIsInstance<RecyclerView>().flatMap { it.children }.toList()

    // The page in view; none while one turns: the tiles it carries past the
    // finger are not where the item is held.
    private fun page(): RecyclerView? = pager.takeIf { it.scrollState == ViewPager2.SCROLL_STATE_IDLE }
        ?.let { outer.findViewHolderForAdapterPosition(it.currentItem)?.itemView as? RecyclerView }

    override fun under(x: Float, y: Float): View? {
        val page = page() ?: return null
        val at = Rect().also { pager.offsetDescendantRectToMyCoords(page, it) }
        return page.findChildViewUnder(x - at.left, y - at.top)
    }

    override fun keyOf(row: View): String? {
        val page = row.parent as? RecyclerView ?: return null
        return (page.adapter as? AppDrawerAdapter)?.itemKeyAt(page.getChildAdapterPosition(row))
    }

    // Past the last tile of a page the item is not on, it goes at its end.
    override fun placeWithout(held: String): String? {
        val keys = page()?.children?.mapNotNull(::keyOf)?.toList().orEmpty()
        return keys.lastOrNull()?.takeIf { held !in keys }
    }

    override fun near(x: Float, y: Float, top: Int) =
        turns.at(DrawerDragPages.side(x, pager.width, pager.context.dp(EDGE_DP)))

    override fun still() = turns.at(side = 0)

    override fun reordered() = cut()

    private companion object {
        // As for a drag over the home screen (LiveDragController).
        const val EDGE_DP = 22
    }
}

// Every page's tiles, watched as they come and go: a page can come in, or be
// drawn again, with the held item on it.
private class PageTiles(private val outer: RecyclerView, private val rows: AttachedRows) :
    RecyclerView.OnChildAttachStateChangeListener {

    private val pages = mutableSetOf<RecyclerView>()

    fun watch() {
        outer.children.forEach(::onChildViewAttachedToWindow)
        outer.addOnChildAttachStateChangeListener(this)
    }

    fun leave() {
        outer.removeOnChildAttachStateChangeListener(this)
        pages.forEach { it.removeOnChildAttachStateChangeListener(rows) }
        pages.clear()
    }

    override fun onChildViewAttachedToWindow(view: View) {
        if (view !is RecyclerView) return
        if (pages.add(view)) view.addOnChildAttachStateChangeListener(rows)
        view.children.forEach(rows::onChildViewAttachedToWindow)
    }

    override fun onChildViewDetachedFromWindow(view: View) = Unit
}

// Turns the drawer's page while an item is held at a side, and again for as
// long as it stays there.
private class PageTurns(
    private val pager: ViewPager2,
    private val pages: () -> Int,
    private val motion: () -> Boolean
) : ViewPager2.OnPageChangeCallback() {

    private val handler = Handler(Looper.getMainLooper())
    private var landed: () -> Unit = {}
    private var side = 0

    private val turn = object : Runnable {
        override fun run() {
            if (turnPage()) handler.postDelayed(this, HoldDelay.wait(AGAIN_MS))
        }
    }

    fun begin(landed: () -> Unit) {
        this.landed = landed
        pager.registerOnPageChangeCallback(this)
    }

    fun end() {
        at(side = 0)
        pager.unregisterOnPageChangeCallback(this)
        landed = {}
    }

    fun at(side: Int) {
        if (side == this.side) return
        this.side = side
        handler.removeCallbacks(turn)
        if (side != 0) handler.postDelayed(turn, HoldDelay.wait(HOLD_MS))
    }

    private fun turnPage(): Boolean {
        val step = DrawerDragPages.step(side, rtl = pager.layoutDirection == View.LAYOUT_DIRECTION_RTL)
        if (!DrawerDragPages.turns(pager.currentItem, pages(), step)) return false
        pager.turnTo(pager.currentItem + step, motion())
        pager.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        // At once with animations off: no scroll ends to say it has landed.
        if (!motion()) pager.post { landed() }
        return true
    }

    override fun onPageScrollStateChanged(state: Int) {
        if (state == ViewPager2.SCROLL_STATE_IDLE) landed()
    }

    private companion object {
        // As a drag over the home screen turns its pages (LiveDragController).
        const val HOLD_MS = 450L
        const val AGAIN_MS = 750L
    }
}

// Which page a held item brings in at a side of the paged drawer.
internal object DrawerDragPages {

    // The side a finger at x is held at: -1 left, 1 right, 0 neither.
    fun side(x: Float, width: Int, edge: Int): Int = when {
        x <= edge -> -1
        x >= width - edge -> 1
        else -> 0
    }

    // The way through the pages that side is.
    fun step(side: Int, rtl: Boolean): Int = if (rtl) -side else side

    // Whether there is a page that way from the pager's position. A drag never
    // wraps round, as on the home screen, though Loop drawer pages is on and
    // the pages are repeated over and over.
    fun turns(position: Int, pages: Int, step: Int): Boolean =
        step != 0 && pages > 0 && position % pages + step in 0 until pages
}

// Tells of each row that comes on screen, and of each that goes.
private class AttachedRows(private val attached: (row: View, on: Boolean) -> Unit) :
    RecyclerView.OnChildAttachStateChangeListener {
    override fun onChildViewAttachedToWindow(view: View) = attached(view, true)
    override fun onChildViewDetachedFromWindow(view: View) = attached(view, false)
}
