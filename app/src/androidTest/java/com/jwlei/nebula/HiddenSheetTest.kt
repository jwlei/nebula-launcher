package com.jwlei.nebula

import android.content.Context
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.jwlei.nebula.ui.AddSheetBehavior
import com.jwlei.nebula.ui.WidgetStackView
import com.jwlei.nebula.ui.keepOutWhileHidden
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a swipe up over a list in a widget stack that turns sideways
// scrolls the list, and leaves a hidden sheet of the home screen hidden
// (keepOutWhileHidden). So does one over a list beside the sheet, as the
// drawer's is beside edit mode's (AddSheetBehavior, #62).
@RunWith(AndroidJUnit4::class)
class HiddenSheetTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private class Rows : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = ROWS
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            object : RecyclerView.ViewHolder(
                View(parent.context).apply {
                    layoutParams = ViewGroup.LayoutParams(SIDE, ROW)
                    // As an icon is: the list then takes the swipe from it
                    // one move later than it would take its own.
                    isClickable = true
                }
            ) {}
    }

    private fun list(context: Context) = RecyclerView(context).apply {
        layoutManager = LinearLayoutManager(context)
        adapter = Rows()
    }

    private fun filling() =
        ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

    private fun swipeUp(over: View) {
        val start = SystemClock.uptimeMillis()
        fun send(action: Int, step: Int) {
            val y = SIDE * 0.75f - step * STEP
            val event = MotionEvent.obtain(start, start + step * STEP_MS, action, SIDE / 2f, y, 0)
            over.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, 0)
        (1..STEPS).forEach { send(MotionEvent.ACTION_MOVE, it) }
        send(MotionEvent.ACTION_UP, STEPS)
    }

    @Test
    fun aSwipeInAStackLeavesItHidden() = swipeLeavesItHidden(::BottomSheetBehavior) { list ->
        val lists = listOf(list, list(list.context)).onEach { it.isNestedScrollingEnabled = false }
        WidgetStackView(list.context) {}.apply { show(lists) { 0 } }
    }

    @Test
    fun aSwipeInAnotherListLeavesItHidden() = swipeLeavesItHidden(::AddSheetBehavior) { it }

    private fun swipeLeavesItHidden(
        behaviorOf: (Context, AttributeSet?) -> BottomSheetBehavior<View>,
        under: (RecyclerView) -> View
    ) {
        // In a window: a sheet that isn't in one is asked about no touches.
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            lateinit var shown: RecyclerView
            lateinit var home: CoordinatorLayout
            lateinit var behavior: BottomSheetBehavior<View>
            scenario.onActivity { activity ->
                shown = list(activity)
                behavior = behaviorOf(activity, null).apply { hide() }
                home = home(activity, under(shown), behavior)
                activity.addContentView(home, FrameLayout.LayoutParams(SIDE, SIDE))
            }
            val deadline = SystemClock.uptimeMillis() + TIMEOUT_MS
            var laidOut = false
            while (!laidOut && SystemClock.uptimeMillis() < deadline) {
                instrumentation.waitForIdleSync()
                scenario.onActivity { laidOut = home.isLaidOut && shown.childCount > 0 }
                if (!laidOut) SystemClock.sleep(POLL_MS)
            }
            assertTrue("laid out", laidOut)
            scenario.onActivity { swipeUp(home) }
            SystemClock.sleep(SETTLE_MS)
            scenario.onActivity {
                assertEquals(BottomSheetBehavior.STATE_HIDDEN, behavior.state)
                assertTrue("the list scrolled", shown.computeVerticalScrollOffset() > 0)
            }
        }
    }

    // As the drawer's and edit mode's are set up.
    private fun BottomSheetBehavior<View>.hide() {
        isHideable = true
        skipCollapsed = true
        state = BottomSheetBehavior.STATE_HIDDEN
        keepOutWhileHidden()
    }

    // What is swiped, under a sheet with a list of its own.
    private fun home(context: Context, under: View, behavior: BottomSheetBehavior<View>): CoordinatorLayout {
        val sheet = FrameLayout(context).apply {
            addView(RecyclerView(context).apply { layoutManager = LinearLayoutManager(context) }, filling())
        }
        return CoordinatorLayout(context).apply {
            addView(under, CoordinatorLayout.LayoutParams(filling()))
            addView(sheet, CoordinatorLayout.LayoutParams(filling()).also { it.behavior = behavior })
        }
    }

    private companion object {
        const val SIDE = 1000
        const val ROW = 200
        const val ROWS = 20
        const val STEPS = 10
        const val STEP = 50f
        const val STEP_MS = 10L
        const val SETTLE_MS = 600L
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 50L
    }
}
