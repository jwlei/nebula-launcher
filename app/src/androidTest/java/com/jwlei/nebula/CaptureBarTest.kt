package com.jwlei.nebula

import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.ui.backdrop.CaptureBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

// The status bar is off the screen for the wallpaper's picture, nothing on the
// screen moves for it, and it comes back (#70).
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = Build.VERSION_CODES.R)
@RequiresApi(Build.VERSION_CODES.R)
class CaptureBarTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun theBarGoesAndComesBackAndNothingMoves() {
        val settings = Intent(instrumentation.targetContext, SettingsActivity::class.java)
        ActivityScenario.launch<SettingsActivity>(settings).use { scenario ->
            waitFor(scenario) { it.hasWindowFocus() && CaptureBar.isShown(it.window.decorView) }
            val before = places(scenario)
            val bar = CaptureBar()
            val told = CountDownLatch(1)
            scenario.onActivity { bar.hide(it.window) { told.countDown() } }
            assertTrue(told.await(2, TimeUnit.SECONDS))
            waitFor(scenario) { !CaptureBar.isShown(it.window.decorView) }
            instrumentation.waitForIdleSync()
            assertEquals(before, places(scenario))

            scenario.onActivity { bar.show() }
            waitFor(scenario) { CaptureBar.isShown(it.window.decorView) }
            instrumentation.waitForIdleSync()
            assertEquals(before, places(scenario))
        }
    }

    @Test
    fun calledOffItTellsNobody() {
        val settings = Intent(instrumentation.targetContext, SettingsActivity::class.java)
        ActivityScenario.launch<SettingsActivity>(settings).use { scenario ->
            waitFor(scenario) { it.hasWindowFocus() && CaptureBar.isShown(it.window.decorView) }
            val bar = CaptureBar()
            var shown = false
            var after = false
            scenario.onActivity {
                bar.hide(it.window) { if (shown) after = true }
                bar.show()
                shown = true
            }
            Thread.sleep(SETTLED_MS)
            assertFalse(after)
            waitFor(scenario) { CaptureBar.isShown(it.window.decorView) }
        }
    }

    // Where each view with an id stands.
    private fun places(scenario: ActivityScenario<SettingsActivity>): List<Rect> {
        val all = mutableListOf<Rect>()
        fun add(view: View) {
            if (view.id != View.NO_ID) all += Rect().also(view::getGlobalVisibleRect)
            (view as? android.view.ViewGroup)?.let { for (i in 0 until it.childCount) add(it.getChildAt(i)) }
        }
        scenario.onActivity { add(it.findViewById(android.R.id.content)) }
        return all
    }

    private fun waitFor(scenario: ActivityScenario<SettingsActivity>, met: (SettingsActivity) -> Boolean) {
        val end = System.currentTimeMillis() + WAIT_MS
        var done = false
        while (!done && System.currentTimeMillis() < end) {
            scenario.onActivity { done = met(it) }
            if (!done) Thread.sleep(50)
        }
        assertTrue(done)
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val SETTLED_MS = 800L
    }
}
