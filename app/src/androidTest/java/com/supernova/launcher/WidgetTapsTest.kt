package com.supernova.launcher

import android.content.Context
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.ListView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.modes.HomePieceFrame
import com.supernova.launcher.widget.SupernovaWidgetHostView
import com.supernova.launcher.widget.WidgetTaps
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: where in a widget two taps are the home screen's Double tap: a
// widget SIZE square with one part in its first HALF.
@RunWith(AndroidJUnit4::class)
class WidgetTapsTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    private fun widget(part: View): View = SupernovaWidgetHostView(context).apply {
        setOnLongClickListener { true }
        val content = FrameLayout(context).apply { addView(part, FrameLayout.LayoutParams(HALF, HALF)) }
        addView(content, FrameLayout.LayoutParams(SIZE, SIZE))
        val exactly = MeasureSpec.makeMeasureSpec(SIZE, MeasureSpec.EXACTLY)
        measure(exactly, exactly)
        layout(0, 0, SIZE, SIZE)
    }

    private fun takes(widget: View, at: Int) = WidgetTaps.takes(widget, at, at)

    @Test
    fun aPartWithATapOfItsOwnKeepsItAndTheRestIsTheHomeScreens() = instrumentation.runOnMainSync {
        val widget = widget(View(context).apply { setOnClickListener { } })
        assertTrue(takes(widget, ON_PART))
        assertFalse(takes(widget, BESIDE))
    }

    @Test
    fun aPictureWithNoTapIsTheHomeScreens() = instrumentation.runOnMainSync {
        assertFalse(takes(widget(View(context)), ON_PART))
    }

    @Test
    fun aListKeepsItsTaps() = instrumentation.runOnMainSync {
        assertTrue(takes(widget(ListView(context)), ON_PART))
    }

    @Test
    fun aHiddenPartTakesNothing() = instrumentation.runOnMainSync {
        val hidden = View(context).apply {
            setOnClickListener { }
            visibility = View.INVISIBLE
        }
        assertFalse(takes(widget(hidden), ON_PART))
    }

    // The letter column answers through onTouchEvent, with no click listener.
    @Test
    fun aPieceOfNebulasOwnTakesEveryTap() = instrumentation.runOnMainSync {
        val piece = HomePieceFrame(context).apply {
            addView(View(context), FrameLayout.LayoutParams(HALF, HALF))
            layout(0, 0, SIZE, SIZE)
        }
        assertTrue(takes(piece, ON_PART))
        assertTrue(takes(piece, BESIDE))
    }

    private companion object {
        const val SIZE = 200
        const val HALF = 100
        const val ON_PART = 50
        const val BESIDE = 150
    }
}
