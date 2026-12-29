package com.supernova.launcher

import android.view.MotionEvent
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.DockBar
import com.supernova.launcher.ui.DockPageDrag
import com.supernova.launcher.ui.DockSlide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DockPageDragTest {
    private val host = object : DockPageDrag.Host {
        override val dockPage = 0
        override val dockPages = 2
        override val dockWraps = false
        override val settleMs = 0L
        override val touchSlop = 8
        override val flingVelocity = 500f
        override val travel = 400f
        override fun showDockPage(page: Int) = Unit
        override fun landed(page: Int) {
            landed += page
        }
    }
    private val landed = mutableListOf<Int>()

    @Test
    fun dismissingMenuAtEdgeCannotContinueDockPress() = InstrumentationRegistry.getInstrumentation().runOnMainSync {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val drag = DockPageDrag(DockSlide(DockBar(instrumentation.targetContext)), host)
        touch(100L, MotionEvent.ACTION_DOWN, 350f) { drag.onDown(it, canStart = true) }

        // The menu takes the next down. Only a move from that tap
        // reaches the dock, with the same pointer id as the long press.
        touch(900L, MotionEvent.ACTION_MOVE, 10f) { assertFalse(drag.onMoveBeforeOwned(it)) }

        // The same travel within a fresh dock gesture is a swipe.
        touch(1200L, MotionEvent.ACTION_DOWN, 350f) { drag.onDown(it, canStart = true) }
        touch(1200L, MotionEvent.ACTION_MOVE, 10f) { assertTrue(drag.onMoveBeforeOwned(it)) }
        touch(1200L, MotionEvent.ACTION_CANCEL, 10f) { drag.onOwned(it) }
    }

    // Nebula: out to the right, where there is no page, and the lift at speed a
    // little left of the press, where the next page is.
    @Test
    fun aDragBroughtBackPastItsStartStaysOnItsPage() = InstrumentationRegistry.getInstrumentation().runOnMainSync {
        val bar = DockBar(InstrumentationRegistry.getInstrumentation().targetContext)
        bar.addView(View(bar.context))
        val size = View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY)
        bar.measure(size, size)
        bar.layout(0, 0, 400, 400)
        val drag = DockPageDrag(DockSlide(bar), host)
        fun swipe(vararg xs: Float) {
            touch(100L, MotionEvent.ACTION_DOWN, xs.first()) { drag.onDown(it, canStart = true) }
            xs.drop(1).forEachIndexed { step, x ->
                touch(100L, MotionEvent.ACTION_MOVE, x, step) {
                    if (drag.owns) drag.onOwned(it) else drag.onMoveBeforeOwned(it)
                }
            }
            touch(100L, MotionEvent.ACTION_UP, xs.last(), xs.size) { drag.onOwned(it) }
        }

        swipe(200f, 240f, 280f, 240f, 200f, 160f)
        assertEquals(emptyList<Int>(), landed)
        swipe(200f, 180f, 160f, 140f)
        assertEquals(listOf(1), landed)
    }

    private fun touch(down: Long, action: Int, x: Float, step: Int = 0, send: (MotionEvent) -> Unit) {
        val time = if (action == MotionEvent.ACTION_DOWN) down else down + 16 * (step + 1)
        val event = MotionEvent.obtain(down, time, action, x, 50f, 0)
        try {
            send(event)
        } finally {
            event.recycle()
        }
    }
}
