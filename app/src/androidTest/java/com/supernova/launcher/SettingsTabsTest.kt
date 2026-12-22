package com.supernova.launcher

import android.graphics.Rect
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.google.android.material.appbar.AppBarLayout
import com.supernova.launcher.ui.settings.RowSpot
import com.supernova.launcher.ui.settings.SettingsAdapter
import com.supernova.launcher.ui.settings.SettingsTabBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the tabs are a bar at the foot of the screen (SettingsTabBar), and
// upstream's sideways swipe goes between them.
@RunWith(AndroidJUnit4::class)
class SettingsTabsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext

    @Test
    fun swipingAcrossRowsSwitchesTabsInBothDirections() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            swipe(toNext = true)
            assertTrue(shows(R.string.launcher_palette))
            scenario.onActivity { it.assertShows(1, R.string.style_tab) }

            swipe(toNext = false)
            assertTrue(shows(R.string.default_launcher))
            scenario.onActivity { it.assertShows(0, R.string.settings) }
        }
    }

    @Test
    fun aSwipeBringsBackATitleScrolledAway() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<AppBarLayout>(R.id.settingsAppBar).setExpanded(false, false)
                (activity.rows().layoutManager as LinearLayoutManager).scrollToPositionWithOffset(ROW_DOWN, 0)
            }
            instrumentation.waitForIdleSync()
            swipe(toNext = true)
            assertTrue(shows(R.string.launcher_palette))
            // The title has come all the way back.
            device.waitForIdle()
            scenario.onActivity { activity ->
                activity.assertShows(1, R.string.style_tab)
                assertEquals(0, activity.findViewById<View>(R.id.settingsAppBar).top)
                assertEquals(0, activity.rows().computeVerticalScrollOffset())
            }
        }
    }

    @Test
    fun themeOpensFromTheBarAndSurvivesRecreation() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val bar = activity.findViewById<View>(R.id.settingsTabs)
                assertTrue(bar.top >= activity.findViewById<View>(R.id.settingsCoordinator).bottom)
                activity.assertHas(R.string.settings_section_icons)
                // Theme keeps its row in the main list beside its tab.
                activity.assertHas(R.string.style_tab)
                activity.findViewById<View>(R.id.tabStyle).performClick()
                activity.assertShows(1, R.string.style_tab)
                activity.assertHas(R.string.launcher_palette)
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                activity.assertShows(1, R.string.style_tab)
                activity.assertHas(R.string.launcher_palette)
                activity.findViewById<View>(R.id.tabSettings).performClick()
                activity.assertShows(0, R.string.settings)
                activity.assertHas(R.string.default_launcher)
            }
        }
    }

    // Over the rows, clear of the screen's edges, which are Back's. The next
    // tab comes in from the end, which is the left in a right-to-left language.
    private fun swipe(toNext: Boolean) {
        val list = device.wait(Until.findObject(By.res(context.packageName, "settingsRecycler")), TIMEOUT_MS)
        val bounds: Rect = requireNotNull(list).visibleBounds
        val left = bounds.left + bounds.width() / EDGE_PART
        val right = bounds.right - bounds.width() / EDGE_PART
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val (from, to) = if (toNext != rtl) right to left else left to right
        assertTrue(device.swipe(from, bounds.centerY(), to, bounds.centerY(), SWIPE_STEPS))
    }

    private fun shows(text: Int) = device.wait(Until.hasObject(By.text(context.getString(text))), TIMEOUT_MS)

    private fun SettingsActivity.rows(): RecyclerView = findViewById(R.id.settingsRecycler)

    private fun SettingsActivity.assertHas(row: Int) =
        assertTrue((rows().adapter as SettingsAdapter).positionOf(RowSpot(row)) >= 0)

    // The bar on that tab, which a screen reader calls selected, and the title its name.
    private fun SettingsActivity.assertShows(tab: Int, title: Int) {
        assertEquals(tab, findViewById<SettingsTabBar>(R.id.settingsTabs).current)
        assertEquals(tab == 0, findViewById<View>(R.id.tabSettings).isSelected)
        assertEquals(tab == 1, findViewById<View>(R.id.tabStyle).isSelected)
        assertEquals(getString(title), findViewById<TextView>(R.id.rootTitle).text.toString())
    }

    private companion object {
        const val TIMEOUT_MS = 5000L
        const val SWIPE_STEPS = 30
        const val EDGE_PART = 5
        const val ROW_DOWN = 10
    }
}
