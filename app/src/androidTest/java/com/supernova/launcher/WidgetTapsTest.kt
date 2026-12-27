package com.supernova.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ListView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.modes.HomePieceFrame
import com.supernova.launcher.widget.SupernovaWidgetHostView
import com.supernova.launcher.widget.WidgetTaps
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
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

    // A widget drawn as one picture, all of it one tap, with something on it
    // in its first corner alone (#25: KWGT).
    private fun picture(ground: Int, taps: () -> Unit = {}): SupernovaWidgetHostView {
        val big = context.resources.displayMetrics.density.let { (PICTURE_DP * it).toInt() }
        val drawn = Bitmap.createBitmap(big, big, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(drawn)
        canvas.drawColor(ground)
        val black = Paint().apply { color = Color.BLACK }
        for (line in 0 until big / 4 step 4) canvas.drawRect(0f, line.toFloat(), big / 4f, line + 2f, black)
        return SupernovaWidgetHostView(context).apply {
            val image = ImageView(context).apply {
                setImageBitmap(drawn)
                setOnClickListener { taps() }
            }
            addView(image, FrameLayout.LayoutParams(big, big))
            val exactly = MeasureSpec.makeMeasureSpec(big, MeasureSpec.EXACTLY)
            measure(exactly, exactly)
            layout(0, 0, big, big)
        }
    }

    private fun emptyAt(widget: View, part: Float): Boolean {
        val at = (widget.width * part).toInt()
        return WidgetTaps.emptyThough(widget, at, at)
    }

    @Test
    fun whereAPictureShowsNothingItIsTheHomeScreens() = instrumentation.runOnMainSync {
        listOf(Color.TRANSPARENT, Color.BLUE).forEach { ground ->
            val widget = picture(ground)
            assertTrue(emptyAt(widget, CLEAR))
            assertFalse(emptyAt(widget, DRAWN))
        }
    }

    // A button's own colour is no gap: only a tap that is the widget's whole
    // one has a plain background to be empty on.
    @Test
    fun aPlainButtonKeepsItsTap() = instrumentation.runOnMainSync {
        val big = context.resources.displayMetrics.density.let { (PICTURE_DP * it).toInt() }
        val widget = SupernovaWidgetHostView(context).apply {
            val button = View(context).apply {
                setBackgroundColor(Color.RED)
                setOnClickListener { }
            }
            addView(button, FrameLayout.LayoutParams(big / 2, big / 2))
            val exactly = MeasureSpec.makeMeasureSpec(big, MeasureSpec.EXACTLY)
            measure(exactly, exactly)
            layout(0, 0, big, big)
        }
        assertFalse(emptyAt(widget, 1 / 4f))
    }

    private fun tap(widget: View, part: Float) = instrumentation.runOnMainSync {
        val now = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
            val event = MotionEvent.obtain(now, now, action, widget.width * part, widget.height * part, 0)
            widget.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    // On the screen, as a click is posted to a view that is on one.
    private fun held(taps: () -> Unit, check: (View) -> Unit) {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            lateinit var widget: SupernovaWidgetHostView
            scenario.onActivity { activity ->
                widget = picture(Color.TRANSPARENT, taps)
                widget.holdTaps { x, y -> WidgetTaps.emptyThough(widget, x, y) }
                activity.addContentView(widget, FrameLayout.LayoutParams(widget.width, widget.height))
            }
            instrumentation.waitForIdleSync()
            check(widget)
        }
    }

    @Test
    fun oneTapOnAGapIsStillTheWidgetsAndTwoAreNot() {
        val taps = AtomicInteger()
        held({ taps.incrementAndGet() }) { widget ->
            tap(widget, CLEAR)
            assertEquals(0, taps.get())
            SystemClock.sleep(WAIT_MS)
            assertEquals(1, taps.get())
            tap(widget, CLEAR)
            tap(widget, CLEAR)
            SystemClock.sleep(WAIT_MS)
            assertEquals(1, taps.get())
            tap(widget, DRAWN)
            instrumentation.waitForIdleSync()
            assertEquals(2, taps.get())
        }
    }

    private companion object {
        const val PICTURE_DP = 200
        const val DRAWN = 0.12f
        const val CLEAR = 0.7f
        const val WAIT_MS = 700L
        const val SIZE = 200
        const val HALF = 100
        const val ON_PART = 50
        const val BESIDE = 150
    }
}
