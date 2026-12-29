package com.supernova.launcher

import android.content.Intent
import android.graphics.Color
import android.os.SystemClock
import android.view.Gravity
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.supernovaStore
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.DrawerTransition
import com.supernova.launcher.ui.ExternalActions
import com.supernova.launcher.ui.currentWorkspaceCanvas
import com.supernova.launcher.ui.turnTo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the home screen fading behind the app drawer or the feed keeps a
// widget that reaches up behind the status bar whole: the fade drew the pages
// into a picture of the pager's size, and cut it there. Changes the settings
// and puts them back, as PageSwipeTest does; run it the way SmokeTest's header
// says.
@RunWith(AndroidJUnit4::class)
class HomeFadeTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val preferences = context.appGraph.preferences
    private lateinit var storeBefore: Preferences
    private lateinit var pager: ViewPager2
    private lateinit var widget: View
    private var pagerTop = 0

    @Before
    fun hangAWidgetBehindTheStatusBar() {
        runBlocking {
            storeBefore = context.supernovaStore.data.first()
            preferences.set(Pref.disableAnimations, false)
            preferences.set(Pref.feedEnabled, true)
            preferences.set(Pref.drawerStyle, DrawerStyle.entries.first { it != DrawerStyle.PAGED_GRID })
            preferences.set(Pref.drawerTransition, DrawerTransition.SLIDE_UP)
            preferences.set(Pref.drawerAutoKeyboard, false)
            // From the top of its list, a swipe down moves the drawer.
            preferences.set(Pref.drawerRememberPosition, false)
        }
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue("the home screen didn't come", shows("workspacePager"))
        device.waitForIdle()
        SystemClock.sleep(REST_MS)
        widget = onMain {
            pager = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().single().findViewById(R.id.workspacePager)
            pager.turnTo(0, false)
            pagerTop = IntArray(2).also(pager::getLocationOnScreen)[1]
            View(context).apply { setBackgroundColor(Color.MAGENTA) }
        }
        assumeTrue("no status bar to reach behind", pagerTop > 0)
        SystemClock.sleep(REST_MS)
        onMain {
            val canvas = checkNotNull(pager.currentWorkspaceCanvas())
            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, pagerTop * WIDGET_BARS, Gravity.TOP
            )
            params.topMargin = -canvas.top - pagerTop
            canvas.addView(widget, params)
        }
        // A slow emulator draws it a while after it is laid out.
        val deadline = SystemClock.uptimeMillis() + START_MS
        while (magentaAt(behindTheBar()) != FULL) {
            assertTrue("not behind the status bar", SystemClock.uptimeMillis() < deadline)
            SystemClock.sleep(STEP_MS)
        }
    }

    @After
    fun putTheSettingsBack() {
        if (::widget.isInitialized) onMain { (widget.parent as? ViewGroup)?.removeView(widget) }
        device.pressHome()
        runBlocking {
            context.supernovaStore.edit { store ->
                store.clear()
                store += storeBefore
            }
        }
    }

    @Test
    fun whileTheDrawerIsPulledOpen() = drag(HALF, LOW, HALF, LOW - PULL) { assertWhole() }

    @Test
    fun whileTheDrawerIsSwipedShut() {
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        assertTrue("the drawer didn't open", shows("drawerSheet"))
        // All the way up: the home screen follows a swipe down only once the
        // opening has played out, which takes as long as the device's animator
        // scale makes it.
        val sheet = onMain { pager.rootView.findViewById<View>(R.id.drawerSheet) }
        await("the drawer didn't come to rest") { sheet.translationY == 0f }
        SystemClock.sleep(REST_MS)
        drag(HALF, HIGH, HALF, HIGH + SHUT) { assertWhole() }
    }

    @Test
    fun whileTheFeedIsPulledIn() = drag(HALF, LOW, HALF + FEED, LOW) { assertWhole() }

    // Behind the bar it shows as much as below it, on the page.
    private fun assertWhole() {
        val alpha = onMain { pager.alpha }
        assertTrue("not in the middle of the fade: $alpha", alpha in FADING)
        val below = magentaAt(pagerTop * 2)
        val behind = magentaAt(behindTheBar())
        assertTrue("cut behind the status bar: $behind, below it $below", behind > below - NEAR)
    }

    // Near the very top: the fading pages drift up, and their edge with them.
    private fun behindTheBar() = pagerTop / 16

    // How much of the widget's colour the screen shows at this height, clear
    // of the bar's clock, icons and camera, and of the feed.
    private fun magentaAt(y: Int): Int {
        val shot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        val color = shot.getPixel((shot.width * CLEAR_X).toInt(), y)
        shot.recycle()
        return minOf(Color.red(color), Color.blue(color)) - Color.green(color)
    }

    // A finger from one place to another, in parts of the screen, that lies
    // still there for the check before it lifts.
    private fun drag(fromX: Float, fromY: Float, toX: Float, toY: Float, held: () -> Unit) {
        val down = SystemClock.uptimeMillis()
        fun send(action: Int, moved: Float) {
            val x = device.displayWidth * (fromX + (toX - fromX) * moved)
            val y = device.displayHeight * (fromY + (toY - fromY) * moved)
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            instrumentation.uiAutomation.injectInputEvent(event, true)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, 0f)
        for (step in 1..STEPS) {
            SystemClock.sleep(STEP_MS)
            send(MotionEvent.ACTION_MOVE, step / STEPS.toFloat())
        }
        SystemClock.sleep(REST_MS)
        try {
            held()
        } finally {
            send(MotionEvent.ACTION_UP, 1f)
        }
    }

    private fun await(message: String, holds: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + START_MS
        while (!onMain(holds)) {
            if (SystemClock.uptimeMillis() > deadline) throw AssertionError(message)
            SystemClock.sleep(STEP_MS)
        }
    }

    private fun shows(viewId: String): Boolean =
        device.wait(Until.hasObject(By.res(context.packageName, viewId)), START_MS) == true

    private fun <T> onMain(read: () -> T): T {
        var result: Result<T>? = null
        instrumentation.runOnMainSync { result = runCatching(read) }
        return checkNotNull(result).getOrThrow()
    }

    private companion object {
        // The first test starts the launcher cold, on an emulator still busy.
        const val START_MS = 20_000L
        const val REST_MS = 500L
        const val STEP_MS = 16L
        const val STEPS = 30
        // As tall as this many status bars, the first of them behind it.
        const val WIDGET_BARS = 4
        const val FULL = 255
        const val NEAR = 25
        val FADING = 0.2f..0.8f
        const val CLEAR_X = 0.6f
        const val HALF = 0.5f
        const val LOW = 0.6f
        const val HIGH = 0.07f
        const val PULL = 0.13f
        const val SHUT = 0.915f
        const val FEED = 0.45f
    }
}
