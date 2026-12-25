package com.supernova.launcher

import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.settings.PreviewSwipe.Way
import com.supernova.launcher.ui.settings.preview.PreviewPane
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a swipe up or down on a settings page's preview is the pane's,
// whatever it starts on, and a tap is still what the preview shows'.
@RunWith(AndroidJUnit4::class)
class PreviewSwipeTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext
    private val swipes = mutableListOf<Way>()
    private var taps = 0

    // The app bar the pane sits in, which takes any drag up or down for its
    // own unless it is told not to.
    private class Bar(context: Context) : FrameLayout(context) {
        private var told = false
        override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
            told = disallowIntercept
            super.requestDisallowInterceptTouchEvent(disallowIntercept)
        }

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (ev.actionMasked == MotionEvent.ACTION_DOWN) told = false
            return !told && ev.actionMasked == MotionEvent.ACTION_MOVE
        }
    }

    // A preview half as tall as its card, all of it to tap, and nothing above
    // or below. The pane goes by the height a preview asks for itself, and
    // puts it in the middle.
    private fun pane(): View {
        val pane = PreviewPane(context).apply { onSwipe = { swipes += it } }
        val button = View(context).apply {
            minimumHeight = SIZE / 2
            setOnTouchListener { _, event -> tapped(event) }
        }
        pane.addView(button)
        return Bar(context).apply {
            addView(pane, FrameLayout.LayoutParams(SIZE, SIZE))
            measure(
                MeasureSpec.makeMeasureSpec(SIZE, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(SIZE, MeasureSpec.EXACTLY)
            )
            layout(0, 0, SIZE, SIZE)
        }
    }

    private fun tapped(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) taps++
        return true
    }

    private fun View.drag(from: Float, vararg to: Float) {
        val now = SystemClock.uptimeMillis()
        fun send(action: Int, y: Float) = MotionEvent.obtain(now, now, action, SIZE / 2f, y, 0).let {
            dispatchTouchEvent(it)
            it.recycle()
        }
        send(MotionEvent.ACTION_DOWN, from)
        to.forEach { send(MotionEvent.ACTION_MOVE, it) }
        send(MotionEvent.ACTION_UP, to.lastOrNull() ?: from)
    }

    @Test
    fun aSwipeIsThePanesWhereverItStarts() = instrumentation.runOnMainSync {
        val pane = pane()
        pane.drag(from = 400f, 300f, 200f, 100f)
        assertEquals(listOf(Way.UP), swipes)
        pane.drag(from = 100f, 300f)
        assertEquals(listOf(Way.UP, Way.DOWN), swipes)
        assertEquals(0, taps)
    }

    @Test
    fun aTapIsStillWhatThePreviewShows() = instrumentation.runOnMainSync {
        pane().drag(from = 500f)
        assertEquals(1, taps)
        assertEquals(emptyList<Way>(), swipes)
    }

    private companion object {
        const val SIZE = 1000
    }
}
