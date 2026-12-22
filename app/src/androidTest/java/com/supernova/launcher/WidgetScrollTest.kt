package com.supernova.launcher

import android.content.Context
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.widget.scrollsVertically
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: what in a widget keeps a swipe from the home screen
// (SupernovaWidgetHostView.contentOwnsTouch).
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

    private companion object {
        const val SIZE = 200
    }
}
