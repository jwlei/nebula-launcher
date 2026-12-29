package com.supernova.launcher

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import androidx.core.view.isVisible
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.WidgetStackView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a widget stack keeps the widget a swipe turned to when its page is
// built again before the turn has come to rest, and one brought back past its
// start stays on the widget it began on.
@RunWith(AndroidJUnit4::class)
class WidgetStackTurnTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun aPageBuiltAgainDuringATurnKeepsTheWidgetTurnedTo() {
        // Past half the width, so it turns whatever its speed.
        assertShownAfterSwipe(1, WIDTH - 10f, WIDTH - 100f, 100f)
    }

    // Out to either side, and the lift at speed a little past the press.
    @Test
    fun aSwipeBroughtBackStaysOnItsWidget() {
        assertShownAfterSwipe(0, 500f, 400f, 300f, 400f, 500f, 600f)
        assertShownAfterSwipe(0, 500f, 600f, 700f, 600f, 500f, 400f)
    }

    // The stack is built again right after the lift. xs: the press, then
    // where the finger goes.
    private fun assertShownAfterSwipe(expected: Int, vararg xs: Float) = instrumentation.runOnMainSync {
        val context = instrumentation.targetContext
        // As WidgetController keeps it: what the stack last said it shows.
        var shown = 0
        val stack = WidgetStackView(context) { shown = it }
        // A widget's host view takes the press, and the stack the swipe from it.
        val pages = List(PAGES) { View(context).apply { isClickable = true } }
        stack.show(pages) { shown }
        stack.measure(exactly(WIDTH), exactly(HEIGHT))
        stack.layout(0, 0, WIDTH, HEIGHT)

        swipe(stack, xs)
        stack.show(pages) { shown }

        assertEquals(expected, shown)
        assertEquals(listOf(expected), pages.indices.filter { pages[it].isVisible })
    }

    private fun swipe(stack: View, xs: FloatArray) {
        val start = SystemClock.uptimeMillis()
        val moves = xs.drop(1).map { MotionEvent.ACTION_MOVE to it }
        val touches = listOf(MotionEvent.ACTION_DOWN to xs.first()) + moves + (MotionEvent.ACTION_UP to xs.last())
        touches.forEachIndexed { step, (action, x) ->
            val event = MotionEvent.obtain(start, start + step * STEP_MS, action, x, HEIGHT / 2f, 0)
            stack.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    private fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)

    private companion object {
        const val PAGES = 3
        const val WIDTH = 1000
        const val HEIGHT = 400
        const val STEP_MS = 16L
    }
}
