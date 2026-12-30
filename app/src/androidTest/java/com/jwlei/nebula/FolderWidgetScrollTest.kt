package com.jwlei.nebula

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.ui.BoundedRecyclerView
import com.jwlei.nebula.ui.FolderHint
import com.jwlei.nebula.ui.FolderHintMarks
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.ui.FolderWidgetGrid
import com.jwlei.nebula.ui.FolderWidgetScroll
import com.jwlei.nebula.widget.FolderWidgetSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: which way a Folder widget's icons scroll, and which sideways
// swipes it leaves to the home pages (FolderWidgetScroll).
@RunWith(AndroidJUnit4::class)
class FolderWidgetScrollTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    // What is round the widget, up to the home pages: whether it was told to
    // leave the swipe to the list.
    private class Around(context: Context) : FrameLayout(context) {
        var kept = false
        override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
            kept = disallowIntercept
            super.requestDisallowInterceptTouchEvent(disallowIntercept)
        }
    }

    private class Tiles : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = ICONS
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            object : RecyclerView.ViewHolder(
                View(parent.context).apply { layoutParams = ViewGroup.LayoutParams(CELL, CELL) }
            ) {}
    }

    private val around by lazy { Around(context) }
    private val list by lazy { BoundedRecyclerView(context) }

    // Five icons, two to a page.
    private fun laid(
        sideways: Boolean = false,
        from: Int = 0,
        set: FolderWidgetSettings = FolderWidgetSettings(),
        place: FolderWidgetScroll.Place = FolderWidgetScroll.Place(from)
    ): FolderWidgetScroll {
        val scroll = FolderWidgetScroll(list)
        scroll.sideways = sideways
        scroll.settings = set
        val grid = FolderWidgetGrid(2, 1, CELL, CELL, scrolls = true)
        val page = FolderWidgetGrid.Box(2 * CELL, CELL)
        scroll.lay(grid, page, place, smooth = false)
        list.adapter = Tiles()
        around.addView(list, FrameLayout.LayoutParams(2 * CELL, CELL))
        around.measure(
            MeasureSpec.makeMeasureSpec(2 * CELL, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(CELL, MeasureSpec.EXACTLY)
        )
        around.layout(0, 0, 2 * CELL, CELL)
        return scroll
    }

    // Whether the list took a swipe that far, right positive.
    private fun takes(dx: Float): Boolean {
        val now = SystemClock.uptimeMillis()
        fun send(action: Int, x: Float) = MotionEvent.obtain(now, now, action, x, CELL / 2f, 0).let {
            around.dispatchTouchEvent(it)
            it.recycle()
        }
        around.kept = false
        send(MotionEvent.ACTION_DOWN, CELL.toFloat())
        send(MotionEvent.ACTION_MOVE, CELL + dx)
        val taken = around.kept
        send(MotionEvent.ACTION_CANCEL, CELL + dx)
        return taken
    }

    private val far: Float get() = ViewConfiguration.get(context).scaledTouchSlop * 2f

    @Test
    fun unstackedItScrollsUpAndDown() = instrumentation.runOnMainSync {
        val scroll = laid(sideways = false)
        assertTrue(list.canScrollVertically(1))
        assertFalse(scroll.turns(-1f))
        assertFalse(takes(-far))
    }

    @Test
    fun sidewaysItTurnsPagesAndNothingElse() = instrumentation.runOnMainSync {
        val scroll = laid(sideways = true)
        assertFalse(list.canScrollVertically(1))
        assertTrue(scroll.turns(-1f))
        assertTrue(takes(-far))
    }

    @Test
    fun aSwipeOnFromAnEndIsTheHomePages() = instrumentation.runOnMainSync {
        val scroll = laid(sideways = true)
        assertFalse("before the first page", takes(far))
        list.scrollBy(4 * CELL, 0)
        assertFalse(scroll.turns(-1f))
        assertFalse("after the last page", takes(-far))
        assertTrue("back from the last page", takes(far))
    }

    @Test
    fun aNewLayoutStaysOnItsPage() = instrumentation.runOnMainSync {
        val scroll = laid(sideways = true, from = 3)
        assertEquals(2, scroll.place.icon)
    }

    // The arrows, as they are drawn: whether anything is at the middle of
    // each edge.
    private fun arrows(): Map<String, Boolean> {
        val hint = FolderHintMarks(context, list).apply { wear(FolderHint.SOFT_ARROW, Color.WHITE) }
        around.addView(hint, FrameLayout.LayoutParams(2 * CELL, CELL))
        hint.layout(0, 0, 2 * CELL, CELL)
        val drawn = Bitmap.createBitmap(2 * CELL, CELL, Bitmap.Config.ARGB_8888)
        hint.draw(Canvas(drawn))
        around.removeView(hint)
        val near = (12 * context.resources.displayMetrics.density).toInt()
        fun inked(xs: IntRange, ys: IntRange) = xs.any { x -> ys.any { y -> Color.alpha(drawn.getPixel(x, y)) > 0 } }
        val midX = CELL - near..CELL + near
        val midY = CELL / 2 - near..CELL / 2 + near
        return mapOf(
            "up" to inked(midX, 0 until near), "down" to inked(midX, CELL - near until CELL),
            "left" to inked(0 until near, midY), "right" to inked(2 * CELL - near until 2 * CELL, midY)
        )
    }

    private fun pointed() = arrows().filterValues { it }.keys

    @Test
    fun anArrowStandsAtEachEdgeWithMorePastIt() = instrumentation.runOnMainSync {
        laid(sideways = false)
        assertEquals(setOf("down"), pointed())
        list.scrollBy(0, CELL)
        assertEquals(setOf("up", "down"), pointed())
        list.scrollBy(0, 4 * CELL)
        assertEquals(setOf("up"), pointed())
    }

    @Test
    fun sidewaysTheArrowsPointAtThePages() = instrumentation.runOnMainSync {
        laid(sideways = true)
        assertEquals(setOf("right"), pointed())
        list.scrollBy(2 * CELL, 0)
        assertEquals(setOf("left", "right"), pointed())
    }

    @Test
    fun withoutTheHintNoEdgeFades() = instrumentation.runOnMainSync {
        laid(sideways = false)
        assertTrue(list.fadeBottom > 0)
        around.removeAllViews()
        laid(set = FolderWidgetSettings(scrollHint = false))
        assertEquals(0, list.fadeBottom)
    }

    // Each way an open folder can move, picked for the widget.
    @Test
    fun itMovesTheWayPicked() = instrumentation.runOnMainSync {
        FolderScroll.entries.forEach { way ->
            around.removeAllViews()
            val scroll = laid(set = FolderWidgetSettings(scroll = way))
            assertEquals("$way up and down", way.vertical, list.canScrollVertically(1))
            assertEquals("$way sideways", !way.vertical, scroll.turns(-1f))
            assertEquals("$way settles on pages", way.paged, list.onFlingListener != null)
        }
    }

    @Test
    fun aPickedPageUpAndDownStaysInViewWhenLaidOutAgain() = instrumentation.runOnMainSync {
        val scroll = laid(from = 3, set = FolderWidgetSettings(scroll = FolderScroll.VERTICAL_PAGES))
        assertEquals(2, scroll.place.icon)
    }

    // One and a half pages in.
    @Test
    fun scrolledSidewaysItStaysBetweenTwoPagesWhenLaidOutAgain() = instrumentation.runOnMainSync {
        val set = FolderWidgetSettings(scroll = FolderScroll.HORIZONTAL_SCROLL)
        val before = laid(set = set)
        list.scrollBy(3 * CELL, 0)
        val place = before.place
        around.removeAllViews()
        laid(set = set, place = place)
        assertEquals(3 * CELL, list.computeHorizontalScrollOffset())
    }

    @Test
    fun sidewaysTheSidesFadeAndNotTheTop() = instrumentation.runOnMainSync {
        laid(set = FolderWidgetSettings(scroll = FolderScroll.HORIZONTAL))
        assertTrue(list.fadeSides > 0)
        assertEquals(0, list.fadeBottom)
    }

    private companion object {
        const val ICONS = 5
        const val CELL = 300
    }
}
