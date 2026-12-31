package com.jwlei.nebula

import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.widget.HostedContent
import com.jwlei.nebula.widget.HostedPages
import com.jwlei.nebula.widget.NebulaWidgetHostView
import com.jwlei.nebula.widget.scrollsVertically
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: what in a widget keeps a swipe from the home screen
// (NebulaWidgetHostView.hasScrollableContent and contentOwnsTouch).
@RunWith(AndroidJUnit4::class)
class WidgetScrollTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    private fun longText() = TextView(context).apply { text = "word ".repeat(200) }

    private fun laidOut(content: View): View = FrameLayout(context).apply {
        addView(content, FrameLayout.LayoutParams(SIZE, SIZE))
        measure(
            MeasureSpec.makeMeasureSpec(SIZE, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(SIZE, MeasureSpec.EXACTLY)
        )
        layout(0, 0, SIZE, SIZE)
    }

    @Test
    fun aTextCutOffLeavesTheSwipeToTheHomeScreen() = instrumentation.runOnMainSync {
        val text = longText()
        val widget = laidOut(text)
        assertTrue("the text has to be cut off", text.canScrollVertically(1))
        assertFalse(scrollsVertically(widget))
    }

    @Test
    fun aListThatScrollsKeepsTheSwipe() = instrumentation.runOnMainSync {
        val widget = laidOut(ScrollView(context).apply { addView(longText()) })
        assertTrue(scrollsVertically(widget))
    }

    // The home pages with one page, a widget whose list scrolls up and down.
    private class Page(private val widget: View) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = 1
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            object : RecyclerView.ViewHolder(widget) {}
    }

    private val widget by lazy {
        NebulaWidgetHostView(context).apply {
            layoutParams = ViewGroup.LayoutParams(PAGE, PAGE)
            val tall = View(context).apply { minimumHeight = 3 * PAGE }
            addView(ScrollView(context).apply { addView(tall) })
        }
    }

    private val pages by lazy { homePages(widget) }

    private fun homePages(widget: View) =
        RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            // As ViewPager2 has it.
            setScrollingTouchSlop(RecyclerView.TOUCH_SLOP_PAGING)
            adapter = Page(widget)
            measure(
                MeasureSpec.makeMeasureSpec(PAGE, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(PAGE, MeasureSpec.EXACTLY)
            )
            layout(0, 0, PAGE, PAGE)
        }

    // Drags from the middle of the widget, and reads who has the drag before
    // it ends: the pages, and the widget's own content.
    private fun drag(dx: Float, dy: Float): Pair<Boolean, Boolean> =
        pagesHave(pages, dx, dy) { widget.contentOwnsTouch }

    private fun <T> pagesHave(pages: RecyclerView, dx: Float, dy: Float, read: () -> T): Pair<Boolean, T> {
        val now = SystemClock.uptimeMillis()
        fun send(action: Int, x: Float, y: Float) = MotionEvent.obtain(now, now, action, x, y, 0).let {
            pages.dispatchTouchEvent(it)
            it.recycle()
        }
        val middle = PAGE / 2f
        send(MotionEvent.ACTION_DOWN, middle, middle)
        send(MotionEvent.ACTION_MOVE, middle + dx, middle + dy)
        val pagesHaveIt = pages.scrollState == RecyclerView.SCROLL_STATE_DRAGGING
        val contentHasIt = read()
        send(MotionEvent.ACTION_CANCEL, middle + dx, middle + dy)
        return pagesHaveIt to contentHasIt
    }

    private val far: Float get() = ViewConfiguration.get(context).scaledPagingTouchSlop * 2f

    @Test
    fun aSidewaysDragOverAListIsThePages() = instrumentation.runOnMainSync {
        assertEquals("right", true to false, drag(far, 0f))
        assertTrue("the list has to scroll", widget.hasScrollableContent())
        assertEquals("left", true to false, drag(-far, 0f))
    }

    @Test
    fun aDragUpOrDownOverAListIsTheLists() = instrumentation.runOnMainSync {
        assertEquals("up", false to true, drag(0f, -far))
        assertEquals("slanted", false to true, drag(far / 4f, -far))
    }

    // An open folder that moves sideways, three pages long, in its widget.
    private class Folder(context: Context) : FrameLayout(context), HostedContent {
        val list = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun getItemCount() = 3
                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = object : RecyclerView.ViewHolder(
                    View(parent.context).apply { layoutParams = ViewGroup.LayoutParams(PAGE, PAGE) }
                ) {}
            }
        }
        override val view: View get() = this
        override val holdsPress = false
        override var sideways = false
        override fun wear(text: Int) = Unit
        override fun turns(dx: Float) = list.canScrollHorizontally(if (dx < 0f) 1 else -1)

        private val pages = HostedPages(this, ViewConfiguration.get(context).scaledTouchSlop)

        init {
            layoutParams = ViewGroup.LayoutParams(PAGE, PAGE)
            addView(list, LayoutParams(PAGE, PAGE))
        }

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            pages.onIntercept(ev, this)
            return false
        }
    }

    // The home pages have a swipe left from the second move on: the first told
    // the folder's widget to let go of it.
    private fun givenBack(home: RecyclerView, folder: Folder): Boolean {
        val now = SystemClock.uptimeMillis()
        val xs = listOf(PAGE / 2f, PAGE / 2f - far, PAGE / 2f - 2 * far)
        xs.forEachIndexed { step, x ->
            val action = if (step == 0) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_MOVE
            MotionEvent.obtain(now, now + step, action, x, PAGE / 2f, 0).let {
                home.dispatchTouchEvent(it)
                it.recycle()
            }
        }
        return home.scrollState == RecyclerView.SCROLL_STATE_DRAGGING && !folder.turns(-1f)
    }

    // In one move past both slops, as a fast swipe is.
    @Test
    fun aFastSwipeIsTheFoldersUntilItsLastPage() = instrumentation.runOnMainSync {
        val folder = Folder(context)
        val home = homePages(folder)
        fun swipe(dx: Float) = pagesHave(home, dx, 0f) { folder.list.scrollState == RecyclerView.SCROLL_STATE_DRAGGING }
        assertEquals("on to the next page", false to true, swipe(-far))
        folder.list.scrollBy(2 * PAGE, 0)
        assertEquals("back from the last", false to true, swipe(far))
        folder.list.scrollBy(2 * PAGE, 0)
        assertFalse(folder.turns(-1f))
        assertTrue("on from the last", givenBack(home, folder))
    }

    private companion object {
        const val SIZE = 200
        const val PAGE = 600
    }
}
