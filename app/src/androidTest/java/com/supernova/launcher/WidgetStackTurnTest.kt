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
// built again before the turn has come to rest.
@RunWith(AndroidJUnit4::class)
class WidgetStackTurnTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun aPageBuiltAgainDuringATurnKeepsTheWidgetTurnedTo() = instrumentation.runOnMainSync {
        val context = instrumentation.targetContext
        // As WidgetController keeps it: what the stack last said it shows.
        var shown = 0
        val stack = WidgetStackView(context) { shown = it }
        // A widget's host view takes the press, and the stack the swipe from it.
        val pages = List(PAGES) { View(context).apply { isClickable = true } }
        stack.show(pages) { shown }
        stack.measure(exactly(WIDTH), exactly(HEIGHT))
        stack.layout(0, 0, WIDTH, HEIGHT)

        swipeLeft(stack)
        stack.show(pages) { shown }

        assertEquals(1, shown)
        assertEquals(listOf(1), pages.indices.filter { pages[it].isVisible })
    }

    // Past half the width, so it turns whatever its speed.
    private fun swipeLeft(stack: View) {
        val start = SystemClock.uptimeMillis()
        listOf(
            MotionEvent.ACTION_DOWN to WIDTH - 10f,
            MotionEvent.ACTION_MOVE to WIDTH - 100f,
            MotionEvent.ACTION_MOVE to 100f,
            MotionEvent.ACTION_UP to 100f
        ).forEachIndexed { step, (action, x) ->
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
