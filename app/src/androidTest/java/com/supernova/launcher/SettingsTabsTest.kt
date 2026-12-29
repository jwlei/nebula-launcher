package com.supernova.launcher

import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.drawToBitmap
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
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
import com.supernova.launcher.ui.settings.SettingsTabTitles
import com.supernova.launcher.ui.theme.AccentTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the tabs are the large titles over the main lists
// (SettingsTabTitles), and upstream's sideways swipe goes between them.
@RunWith(AndroidJUnit4::class)
class SettingsTabsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext

    @Test
    fun swipingAcrossRowsSwitchesTabsInBothDirections() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            swipe(toNext = true)
            scenario.awaitTab(1)
            assertTrue(shows(R.string.launcher_palette))
            scenario.onActivity { it.assertShows(1) }

            swipe(toNext = false)
            scenario.awaitTab(0)
            assertTrue(shows(R.string.settings_section_home))
            scenario.onActivity { it.assertShows(0) }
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
            scenario.awaitTab(1)
            assertTrue(shows(R.string.launcher_palette))
            // The title comes all the way back.
            scenario.await("the title stayed away") { it.findViewById<View>(R.id.settingsAppBar).top == 0 }
            scenario.onActivity { activity ->
                activity.assertShows(1)
                assertEquals(0, activity.findViewById<View>(R.id.settingsAppBar).top)
                assertEquals(0, activity.rows().computeVerticalScrollOffset())
            }
        }
    }

    @Test
    fun theTitlesScrollAwayAndTheSearchStays() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { it.findViewById<AppBarLayout>(R.id.settingsAppBar).setExpanded(false, false) }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val shown = Rect()
                assertFalse(activity.findViewById<View>(R.id.settingsTabs).getGlobalVisibleRect(shown))
                val search = activity.findViewById<View>(R.id.rootSearch)
                assertTrue(search.getGlobalVisibleRect(shown))
                assertEquals(search.height, shown.height())
            }
        }
    }

    @Test
    fun theListHasTheScreenDownToTheNavigationBar() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val coordinator = activity.findViewById<View>(R.id.settingsCoordinator)
                val root = coordinator.parent as View
                val insets = requireNotNull(ViewCompat.getRootWindowInsets(root))
                val bar = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                assertEquals(root.height - root.paddingBottom, coordinator.bottom)
                // Buttons under the page, or a handle over it that the last row clears.
                assertTrue(root.paddingBottom + activity.rows().paddingBottom >= bar)
            }
        }
    }

    @Test
    fun theTitlesAreReadAsTabs() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val tabs = activity.findViewById<View>(R.id.settingsTabs).createAccessibilityNodeInfo()
                assertEquals(2, tabs.collectionInfo.columnCount)
                listOf(R.id.tabSettings, R.id.tabStyle).forEachIndexed { place, id ->
                    val title = activity.findViewById<View>(id)
                    val info = title.createAccessibilityNodeInfo()
                    assertEquals(place, info.collectionItemInfo.columnIndex)
                    assertEquals(place == 0, info.isSelected)
                    val role = AccessibilityNodeInfoCompat.wrap(info).roleDescription
                    assertEquals(activity.getString(R.string.tab_short), role)
                    assertTrue(title.isFocusable && title.isClickable)
                    assertTrue(title.height >= TOUCH_DP * activity.resources.displayMetrics.density)
                }
            }
        }
    }

    // The colours cross as the finger moves, and come back if it does.
    @Test
    fun theTitlesFollowTheSwipe() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val tabs = activity.findViewById<SettingsTabTitles>(R.id.settingsTabs)
                val (strong, dimmed) = activity.titleColors()
                tabs.follow(0.5f)
                val (first, second) = activity.titleColors()
                assertEquals(first, second)
                assertTrue(first != strong && first != dimmed)
                tabs.follow(1f)
                assertEquals(dimmed to strong, activity.titleColors())
                tabs.follow(0f)
                assertEquals(strong to dimmed, activity.titleColors())
            }
        }
    }

    // In the accent, under the middle of the title showing, and halfway between
    // the two halfway through a swipe.
    @Test
    fun theLineIsUnderTheTitleShowing() {
        val accent = AccentTheme.settingsColor(context, runBlocking { context.appGraph.preferences.snapshot() })
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val tabs = activity.findViewById<SettingsTabTitles>(R.id.settingsTabs)
                val (first, second) = listOf(R.id.tabSettings, R.id.tabStyle)
                    .map { id -> activity.findViewById<View>(id).run { (left + right) / 2 } }
                val between = (first + second) / 2
                val y = activity.findViewById<View>(R.id.tabSettings).run { bottom - paddingBottom / 2 }
                listOf(0f to listOf(first), 0.5f to listOf(between), 1f to listOf(second))
                    .forEach { (at, under) ->
                        tabs.follow(at)
                        val shown = tabs.drawToBitmap()
                        for (x in listOf(first, between, second)) {
                            assertEquals("at $at, $x", x in under, shown.getPixel(x, y) == accent)
                        }
                    }
            }
        }
    }

    // As wide as the two lock buttons under it, in the first row.
    @Test
    fun theSearchBarLinesUpWithTheLockButtons() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                fun edges(id: Int) = Rect().also { activity.findViewById<View>(id).getGlobalVisibleRect(it) }
                val search = edges(R.id.rootSearchPill)
                val locks = edges(R.id.lockHome).apply { union(edges(R.id.lockDrawer)) }
                assertEquals(locks.left to locks.right, search.left to search.right)
            }
        }
    }

    // Each half of the row takes its title's taps.
    @Test
    fun eachTitleHasItsHalf() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val (first, second) = listOf(R.id.tabSettings, R.id.tabStyle).map { activity.findViewById<View>(it) }
                assertEquals(first.width, second.width)
                assertTrue(first.width + second.width > activity.findViewById<View>(R.id.settingsTabs).width * 4 / 5)
            }
        }
    }

    // Without animations the line is there at once.
    @Test
    fun aTapMovesTheLineInTheTimeAnimationsHave() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val tabs = activity.findViewById<SettingsTabTitles>(R.id.settingsTabs)
                val ink = activity.getColor(R.color.settingsText)
                tabs.moveMs = { SLOW_MS }
                activity.findViewById<View>(R.id.tabStyle).performClick()
                assertNotEquals(ink, activity.titleColors().second)
                tabs.moveMs = { 0L }
                activity.findViewById<View>(R.id.tabSettings).performClick()
                activity.assertShows(0)
            }
        }
    }

    @Test
    fun themeOpensFromItsTitleAndSurvivesRecreation() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.assertHas(R.string.settings_section_icons)
                // Theme keeps its row in the main list beside its tab.
                activity.assertHas(R.string.style_tab)
                activity.tapAtOnce(R.id.tabStyle)
                activity.assertShows(1)
                activity.assertHas(R.string.launcher_palette)
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                activity.assertShows(1)
                activity.assertHas(R.string.launcher_palette)
                activity.tapAtOnce(R.id.tabSettings)
                activity.assertShows(0)
                activity.assertHas(R.string.settings_section_home)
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

    // The tab swiped to is there once its page has slid all the way in. Its rows
    // can be read from the screen before that, in the picture that slides.
    private fun ActivityScenario<SettingsActivity>.awaitTab(tab: Int) =
        await("the swipe didn't land on tab $tab") {
            it.findViewById<SettingsTabTitles>(R.id.settingsTabs).current == tab
        }

    private fun ActivityScenario<SettingsActivity>.await(message: String, holds: (SettingsActivity) -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + LAND_MS
        var held = false
        while (!held) {
            onActivity { held = holds(it) }
            if (!held && SystemClock.uptimeMillis() > deadline) throw AssertionError(message)
            if (!held) SystemClock.sleep(POLL_MS)
        }
    }

    private fun shows(text: Int) = device.wait(Until.hasObject(By.text(context.getString(text))), TIMEOUT_MS)

    private fun SettingsActivity.rows(): RecyclerView = findViewById(R.id.settingsRecycler)

    private fun SettingsActivity.assertHas(row: Int) =
        assertTrue((rows().adapter as SettingsAdapter).positionOf(RowSpot(row)) >= 0)

    // A tab's title tapped, its line there without a move to wait for.
    private fun SettingsActivity.tapAtOnce(title: Int) {
        findViewById<SettingsTabTitles>(R.id.settingsTabs).moveMs = { 0L }
        findViewById<View>(title).performClick()
    }

    // That tab's title the strong one, which a screen reader calls selected.
    private fun SettingsActivity.assertShows(tab: Int) {
        assertEquals(tab, findViewById<SettingsTabTitles>(R.id.settingsTabs).current)
        assertEquals(tab == 0, findViewById<View>(R.id.tabSettings).isSelected)
        assertEquals(tab == 1, findViewById<View>(R.id.tabStyle).isSelected)
        val ink = getColor(R.color.settingsText)
        val (first, second) = titleColors()
        assertEquals(tab == 0, first == ink)
        assertEquals(tab == 1, second == ink)
    }

    private fun SettingsActivity.titleColors(): Pair<Int, Int> =
        findViewById<TextView>(R.id.tabSettings).currentTextColor to
            findViewById<TextView>(R.id.tabStyle).currentTextColor

    private companion object {
        const val TIMEOUT_MS = 5000L
        // Long enough for a device whose animations are set to play slowly.
        const val LAND_MS = 20_000L
        const val POLL_MS = 16L
        const val SWIPE_STEPS = 30
        const val EDGE_PART = 5
        const val ROW_DOWN = 10
        const val TOUCH_DP = 48
        const val SLOW_MS = 5000L
    }
}
