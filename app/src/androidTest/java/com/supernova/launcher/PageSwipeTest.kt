package com.supernova.launcher

import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.view.Gravity
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.TopRowPins
import com.supernova.launcher.data.TopRowPlace
import com.supernova.launcher.data.supernovaStore
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.ExternalActions
import com.supernova.launcher.ui.ScrollEffect
import com.supernova.launcher.ui.currentWorkspaceCanvas
import com.supernova.launcher.ui.turnTo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sign

// Nebula: home page swipes with a real finger's timing (#29): where a swipe
// ends with animations off, and what a press while a page settles does with
// them on. Changes the layout and the settings and puts them back, as
// LayoutEditTest does; run it the way SmokeTest's header says.
@RunWith(AndroidJUnit4::class)
class PageSwipeTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val graph = context.appGraph
    private lateinit var storeBefore: Preferences
    private lateinit var pager: ViewPager2
    private val longPressBefore = device.executeShellCommand("settings get secure $LONG_PRESS").trim()

    // A slow emulator can take longer from a press to its first move than a
    // long press does, and the swipe then opened edit mode instead.
    @Before
    fun letNoPressBeALongOne() {
        device.executeShellCommand("settings put secure $LONG_PRESS $NO_LONG_PRESS_MS")
        await("the long press stayed short") { ViewConfiguration.getLongPressTimeout() == NO_LONG_PRESS_MS }
        showFourPages()
    }

    private fun showFourPages() {
        runBlocking {
            storeBefore = context.supernovaStore.data.first()
            graph.preferences.set(Pref.removeEmptyPages, false)
            graph.preferences.set(Pref.infiniteScroll, false)
            graph.preferences.set(Pref.feedEnabled, false)
            repeat(PAGES - graph.repository.modelFlow.first().pageCount) { graph.repository.addPage() }
        }
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue("the home screen didn't come", shows("workspacePager", START_MS))
        device.waitForIdle()
        pager = onMain {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().single().findViewById(R.id.workspacePager)
        }
        await("the pages didn't come") { pager.adapter?.itemCount == PAGES }
        startOn(0)
    }

    @After
    fun putTheLayoutBack() {
        device.executeShellCommand(
            if (longPressBefore == "null") "settings delete secure $LONG_PRESS"
            else "settings put secure $LONG_PRESS $longPressBefore"
        )
        runBlocking {
            context.supernovaStore.edit { store ->
                store.clear()
                store += storeBefore
            }
        }
    }

    @Test
    fun withAnimationsOffAFlingLandsWithTheLift() {
        animations(on = false)
        drag(FLICK, FLICK_MS)
        assertAtRestOn(1)
        val dots = onMain { pager.rootView.findViewById<View>(R.id.pageIndicator).accessibilityNodeProvider }
        assertTrue("the dots are behind", onMain { dots?.createAccessibilityNodeInfo(1)?.isSelected == true })
    }

    @Test
    fun withAnimationsOffASlowReleaseLandsWithTheLift() {
        animations(on = false)
        drag(FAR, SLOW_MS, restMs = REST_MS)
        assertAtRestOn(1)
        drag(FLICK, SLOW_MS, restMs = REST_MS)
        assertAtRestOn(1)
    }

    @Test
    fun withAnimationsOffALoopGoesRound() {
        animations(on = false)
        runBlocking { graph.preferences.set(Pref.infiniteScroll, true) }
        await("the pages don't loop") { checkNotNull(pager.adapter).itemCount == PAGES * COPIES }
        startOn(PAGES)
        repeat(PAGES + 1) { turn ->
            drag(-FLICK, FLICK_MS)
            // The middle copy again, so there is always a page beside it.
            val page = PAGES + Math.floorMod(-1 - turn, PAGES)
            await("not on $page but ${pager.currentItem}") { pager.currentItem == page && restsOn(page) }
        }
    }

    @Test
    fun withAnimationsOffAnEmptyPageLeftGoes() {
        animations(on = false)
        startOn(1)
        runBlocking { graph.preferences.set(Pref.removeEmptyPages, true) }
        drag(-FLICK, FLICK_MS)
        await("the empty pages stayed") { checkNotNull(pager.adapter).itemCount < PAGES && restsOn(pager.currentItem) }
        assertEquals(0, onMain { pager.currentItem })
    }

    @Test
    fun twoQuickSwipesTurnTwoPages() {
        animations(on = true)
        for (gap in listOf(30L, 60L, 100L, 200L)) {
            startOn(0)
            drag(FLICK, FLICK_MS)
            SystemClock.sleep(gap)
            awaitSettleTo(1)
            drag(FLICK, FLICK_MS)
            awaitRest()
            assertEquals("$gap ms apart", 2, onMain { pager.currentItem })
        }
    }

    @Test
    fun aTapWhileThePageSettlesPressesWhatIsOnIt() {
        animations(on = true)
        var clicks = 0
        val button = onMain {
            View(context).apply { setOnClickListener { clicks++ } }.also {
                val pages = pager.getChildAt(0) as RecyclerView
                val page = checkNotNull(pages.layoutManager).findViewByPosition(1) as ViewGroup
                page.addView(it, FrameLayout.LayoutParams(page.width, page.height))
                it.measure(exactly(page.width), exactly(page.height))
                it.layout(0, 0, page.width, page.height)
            }
        }
        try {
            for ((taps, gap) in listOf(30L, 100L, 250L).withIndex()) {
                startOn(0)
                drag(FLICK, FLICK_MS)
                SystemClock.sleep(gap)
                awaitSettleTo(1)
                drag(0f, TAP_MS)
                awaitRest()
                await("$gap ms after the swipe: $clicks clicks") { clicks == taps + 1 }
                assertEquals(1, onMain { pager.currentItem })
            }
        } finally {
            onMain { (button.parent as? ViewGroup)?.removeView(button) }
        }
    }

    @Test
    fun aSwipeUpWhileThePageSettlesOpensTheDrawer() {
        animations(on = true)
        drag(FLICK, FLICK_MS)
        SystemClock.sleep(TAP_MS)
        awaitSettleTo(1)
        drag(0f, SLOW_MS, up = HALF)
        assertTrue("the drawer didn't open", shows("drawerSheet"))
        assertEquals(1, onMain { pager.currentItem })
        device.pressBack()
    }

    @Test
    fun withAnimationsOffTheFeedIsPastTheFirstPage() {
        runBlocking { graph.preferences.set(Pref.feedEnabled, true) }
        animations(on = false)
        startOn(1)
        drag(-FLICK, FLICK_MS)
        assertAtRestOn(0)
        assertFalse("the feed came along", shows("feedPane", REST_MS))
        drag(-FAR, SLOW_MS)
        assertTrue("the feed didn't come", shows("feedPane"))
        device.pressBack()
    }

    @Test
    fun withAnimationsOffADrawerPageLandsWithTheLift() {
        runBlocking {
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.PAGED_GRID)
            graph.preferences.set(Pref.drawerInfiniteScroll, false)
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            // A new emulator's few apps fit on one page of the usual grid.
            graph.preferences.set(Pref.drawerColumns, 4)
            graph.preferences.set(Pref.drawerRows, 3)
        }
        animations(on = false)
        val home = pager
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        assertTrue(shows("drawerPager"))
        device.waitForIdle()
        pager = onMain { home.rootView.findViewById(R.id.drawerPager) }
        drag(FLICK, FLICK_MS)
        assertAtRestOn(1)
        drag(-FAR, SLOW_MS, restMs = REST_MS)
        assertAtRestOn(0)
        device.pressBack()
    }

    // A swipe begun towards one page and brought back before the lift, a
    // little short of the press, on it and a little past it.
    @Test
    fun aHomeSwipeBroughtBackStaysOnItsPage() {
        for (loops in listOf(false, true)) {
            runBlocking { graph.preferences.set(Pref.infiniteScroll, loops) }
            val page = if (loops) PAGES + 1 else 1
            await("the pages") { checkNotNull(pager.adapter).itemCount == if (loops) PAGES * COPIES else PAGES }
            for (effect in listOf(ScrollEffect.NONE, ScrollEffect.CUBE)) {
                runBlocking { graph.preferences.set(Pref.scrollEffect, effect) }
                for (on in listOf(true, false)) {
                    animations(on)
                    staysOn(page, "loops $loops, $effect, animations $on")
                }
            }
        }
        assertNoStrays()
    }

    @Test
    fun aHomeSwipeBroughtFarPastItsStartTurnsThePageThere() {
        for (on in listOf(true, false)) {
            animations(on)
            startOn(1)
            outAndBack(pager, out = -FLICK, past = FAR)
            awaitRest()
            assertEquals("animations $on", 2, onMain { pager.currentItem })
        }
    }

    @Test
    fun aDrawerPageSwipeBroughtBackStaysOnItsPage() {
        for (loops in listOf(false, true)) {
            openDrawer(DrawerStyle.PAGED_GRID) { set(Pref.drawerInfiniteScroll, loops) }
            val home = pager
            pager = onMain { home.rootView.findViewById(R.id.drawerPager) }
            val page = onMain { pager.currentItem } + 1
            for (on in listOf(true, false)) {
                animations(on)
                staysOn(page, "drawer, loops $loops, animations $on")
            }
            pager = home
            closeDrawer()
        }
        assertNoStrays()
    }

    @Test
    fun aDrawerSwipeBroughtBackStaysInItsTab() {
        for (style in listOf(DrawerStyle.PAGED_GRID, DrawerStyle.VERTICAL_GRID, DrawerStyle.VERTICAL_LIST)) {
            openDrawer(style) {
                val apps = someApps(TAB_APPS)
                set(Pref.drawerGroups, listOf("One", "Two").map { DrawerGroup(it, apps, id = it).encode() }.toSet())
                set(Pref.drawerDefaultTab, "One")
                set(Pref.drawerTabsNoSwipe, false)
                set(Pref.drawerExtras, DrawerExtras(drawerPagesSwipeTabs = true).encode())
            }
            val tabs = onMain { pager.rootView.findViewById<TabLayout>(R.id.drawerTabs) }
            val touched = onMain {
                val id = if (style == DrawerStyle.PAGED_GRID) R.id.drawerPager else R.id.drawerRecycler
                pager.rootView.findViewById<View>(id)
            }
            animations(on = true)
            await("$style: not on the middle of three tabs") { tabs.tabCount == 3 && tabs.selectedTabPosition == 1 }
            for (out in listOf(OUT, -OUT)) for (past in PASTS) {
                outAndBack(touched, out, past)
                SystemClock.sleep(SETTLED_MS)
                val now = onMain { tabs.selectedTabPosition }
                if (now != 1) strays += "$style, out $out and $past past: on tab $now, not 1"
                onMain { tabs.getTabAt(1)?.takeUnless { it.isSelected }?.select() }
                SystemClock.sleep(SETTLED_MS)
            }
            // Brought on past half the width it does change tab.
            outAndBack(touched, out = -FLICK, past = FAR)
            SystemClock.sleep(SETTLED_MS)
            assertEquals("$style, far past", 2, onMain { tabs.selectedTabPosition })
            drag(-FLICK, FLICK_MS, on = touched)
            SystemClock.sleep(SETTLED_MS)
            assertEquals("$style, flung", 1, onMain { tabs.selectedTabPosition })
            closeDrawer()
        }
        assertNoStrays()
    }

    // Horizontal pages with Swipe between tabs on: past a tab's last page the
    // next tab's first comes in with the finger, and back from there its last.
    @Test
    fun theNextTabsPageComesInUnderTheFinger() {
        openDrawer(DrawerStyle.PAGED_GRID) {
            set(Pref.drawerInfiniteScroll, false)
            set(Pref.drawerGroups, setOf(DrawerGroup("One", someApps(TAB_APPS), id = "One").encode()))
            set(Pref.drawerDefaultTab, "")
            set(Pref.drawerTabsLoop, false)
            set(Pref.drawerExtras, DrawerExtras(drawerPagesSwipeTabs = true).encode())
        }
        animations(on = true)
        val home = pager
        val tabs = onMain { home.rootView.findViewById<TabLayout>(R.id.drawerTabs) }
        pager = onMain { home.rootView.findViewById(R.id.drawerPager) }
        val list = pager.parent as ViewGroup
        val last = onMain { checkNotNull(pager.adapter).itemCount - 1 }
        assertTrue("one page only", last > 0)

        // Between the tab's own pages the pager turns, and nothing else moves.
        startOn(last - 1)
        drag(FAR, SLOW_MS, restMs = REST_MS) { assertEquals(0f, onMain { list.translationX }) }
        awaitRest()
        assertEquals(last to 0, onMain { pager.currentItem to tabs.selectedTabPosition })

        // Halfway to the next tab, and let go short of it.
        drag(OUT, SLOW_MS, restMs = REST_MS) { assertNeighbourIn(list, side = 1) }
        SystemClock.sleep(SETTLED_MS)
        assertEquals("let go short", last to 0, onMain { pager.currentItem to tabs.selectedTabPosition })
        assertEquals(0f, onMain { list.translationX })

        drag(FAR, SLOW_MS, restMs = REST_MS) { assertNeighbourIn(list, side = 1) }
        SystemClock.sleep(SETTLED_MS)
        assertEquals("the next tab's first", 0 to 1, onMain { pager.currentItem to tabs.selectedTabPosition })

        // Nothing past the last tab: the pages give a little and come back.
        drag(FAR, SLOW_MS)
        SystemClock.sleep(SETTLED_MS)
        assertEquals("the last tab", 0 to 1, onMain { pager.currentItem to tabs.selectedTabPosition })

        drag(-FAR, SLOW_MS, restMs = REST_MS) { assertNeighbourIn(list, side = -1) }
        SystemClock.sleep(SETTLED_MS)
        assertEquals("All's last", last to 0, onMain { pager.currentItem to tabs.selectedTabPosition })
        pager = home
        closeDrawer()
    }

    // Every icon and name of the page that comes in stands where it stays once
    // the tab is there: with the favorites row on the first page at either end,
    // and a dock that one tab has and the other hasn't.
    @Test
    fun theNextTabsPageStaysWhereItCameIn() {
        val pins = graph.catalog.listLaunchableApps().take(2)
        for (place in TopRowPlace.entries) {
            openDrawer(DrawerStyle.PAGED_GRID) {
                set(Pref.drawerInfiniteScroll, false)
                set(Pref.drawerRows, 4)
                set(Pref.drawerGroups, setOf(DrawerGroup("One", someApps(TAB_APPS), id = "One").encode()))
                set(Pref.drawerDefaultTab, "")
                set(Pref.drawerFrequentRow, true)
                val docked = pins.map { DrawerDock.appKey(it.userSerial, it.packageName, it.className) }
                val keys = pins.map(TopRowPins::keyOf)
                val row = TopRowPins(pins = keys, perTab = true, tabs = mapOf("One" to keys), place = place)
                val dock = DrawerDock(enabled = true, perTab = true, entries = mapOf("One" to docked))
                set(Pref.drawerExtras, DrawerExtras(drawerPagesSwipeTabs = true, topRow = row, dock = dock).encode())
            }
            animations(on = true)
            val home = pager
            pager = onMain { home.rootView.findViewById(R.id.drawerPager) }
            val list = pager.parent as ViewGroup
            startOn(onMain { checkNotNull(pager.adapter).itemCount - 1 })
            for (way in listOf(FAR, -FAR)) {
                var came = emptyList<String>()
                drag(way, SLOW_MS, restMs = REST_MS) {
                    came = onMain { standing(list, list.getChildAt(list.indexOfChild(pager) + 1)) }
                }
                SystemClock.sleep(SETTLED_MS)
                val stays = onMain {
                    val pages = (pager.getChildAt(0) as RecyclerView).layoutManager
                    standing(list, checkNotNull(pages?.findViewByPosition(pager.currentItem)))
                }
                assertTrue("nothing came in", came.isNotEmpty())
                assertEquals("$place, $way", came.joinToString("\n"), stays.joinToString("\n"))
            }
            pager = home
            closeDrawer()
        }
    }

    // What a page draws, each with its place in the drawer's list.
    private fun standing(list: ViewGroup, page: View): List<String> {
        if (page.visibility != View.VISIBLE) return emptyList()
        if (page is ViewGroup && page.childCount > 0) {
            return (0 until page.childCount).flatMap { standing(list, page.getChildAt(it)) }
        }
        val at = Rect(0, 0, page.width, page.height).also { list.offsetDescendantRectToMyCoords(page, it) }
        return listOf("${(page as? TextView)?.text ?: page.javaClass.simpleName} ${at.toShortString()}")
    }

    // The next tab's page stands a width beside the pager, with apps on it,
    // both as far over as the finger went.
    private fun assertNeighbourIn(list: ViewGroup, side: Int) = onMain {
        val page = list.getChildAt(list.indexOfChild(pager) + 1) as RecyclerView
        assertTrue("the pages didn't follow: ${list.translationX}", list.translationX * -side > list.width / 10f)
        assertTrue("no page beside them", page.isShown && page.childCount > 0)
        assertEquals(side * list.width.toFloat(), page.translationX)
        assertEquals("not the pager's place", pager.paddingTop to pager.getChildAt(0).height, page.top to page.height)
    }

    private fun someApps(count: Int): Set<String> = graph.catalog.listLaunchableApps().take(count)
        .map { "${it.userSerial}/${it.packageName}/${it.className}" }.toSet()

    // Every way that went wrong, not only the first.
    private val strays = mutableListOf<String>()

    private fun assertNoStrays() = assertTrue(strays.joinToString("\n"), strays.isEmpty())

    private fun staysOn(page: Int, how: String) {
        for (out in listOf(OUT, -OUT)) for (past in PASTS) {
            startOn(page)
            outAndBack(pager, out, past)
            awaitRest()
            val now = onMain { pager.currentItem }
            if (now != page) strays += "$how, out $out and $past past: on $now, not $page"
        }
    }

    private fun openDrawer(style: DrawerStyle, more: suspend LauncherPreferences.() -> Unit) {
        runBlocking {
            graph.preferences.set(Pref.drawerStyle, style)
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            graph.preferences.set(Pref.drawerRememberPosition, false)
            // A new emulator's few apps fit on one page of the usual grid.
            graph.preferences.set(Pref.drawerColumns, 3)
            graph.preferences.set(Pref.drawerRows, 2)
            graph.preferences.more()
        }
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        assertTrue(shows(if (style == DrawerStyle.PAGED_GRID) "drawerPager" else "drawerRecycler"))
        device.waitForIdle()
    }

    private fun closeDrawer() {
        device.pressBack()
        assertTrue(device.wait(Until.gone(By.res(context.packageName, "drawerSheet")), WAIT_MS))
    }

    // The stretch at the last page's edge drew the pages cut at the pager's
    // own top, so a widget reaching up behind the status bar lost that part.
    @Test
    fun aWidgetBehindTheStatusBarStaysWholeAtTheLastPagesEdge() {
        animations(on = true)
        startOn(PAGES - 1)
        withAWidgetBehindTheStatusBar { pagerTop ->
            var held = 0
            drag(FAR, SLOW_MS, restMs = REST_MS) { held = colorAt(pagerTop / 2) }
            assertEquals("cut while the finger pulls", Color.MAGENTA, held)
        }
    }

    // A page's layer and the picture a fading page is drawn into were its own
    // size, and Wipe cut it at its top. Effects that keep the leaving page
    // upright and at its height, so the widget stays where it is measured.
    @Test
    fun aWidgetBehindTheStatusBarStaysWholeWhileAnEffectTurnsThePage() {
        animations(on = true)
        val cut = mutableListOf<String>()
        for (effect in listOf(ScrollEffect.SIMPLE, ScrollEffect.GLASS, ScrollEffect.WIPE)) {
            runBlocking { graph.preferences.set(Pref.scrollEffect, effect) }
            SystemClock.sleep(REST_MS)
            startOn(PAGES - 2)
            withAWidgetBehindTheStatusBar { pagerTop ->
                drag(OUT, SLOW_MS, restMs = REST_MS) {
                    assertTrue("$effect: not mid-turn", onMain { !restsOn(PAGES - 2) })
                    val behind = magentaIn(colorAt(pagerTop / 2))
                    val below = magentaIn(colorAt(pagerTop * 3 / 2))
                    if (below < SEEN || behind < below - NEAR) cut += "$effect: behind $behind, below $below"
                }
                awaitRest()
            }
        }
        assertTrue(cut.joinToString("\n"), cut.isEmpty())
    }

    // On the page in view, two status bars tall, the upper half behind the bar.
    private fun withAWidgetBehindTheStatusBar(check: (pagerTop: Int) -> Unit) {
        val pagerTop = onMain { IntArray(2).also(pager::getLocationOnScreen)[1] }
        assumeTrue("no status bar to reach behind", pagerTop > 0)
        val widget = onMain {
            val canvas = checkNotNull(pager.currentWorkspaceCanvas())
            View(context).apply { setBackgroundColor(Color.MAGENTA) }.also {
                val params = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, pagerTop * 2, Gravity.TOP)
                params.topMargin = -canvas.top - pagerTop
                canvas.addView(it, params)
            }
        }
        try {
            await("the widget isn't laid out") { widget.height > 0 && !widget.isLayoutRequested }
            awaitBehindTheBar(pagerTop)
            check(pagerTop)
        } finally {
            onMain { (widget.parent as? ViewGroup)?.removeView(widget) }
        }
    }

    // Laid out is not yet on the screen: a frame took up to a second on
    // GitHub's emulator.
    private fun awaitBehindTheBar(pagerTop: Int) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        while (true) {
            val shown = colorAt(pagerTop / 2)
            if (shown == Color.MAGENTA) return
            if (SystemClock.uptimeMillis() > deadline) assertEquals("not behind the status bar", Color.MAGENTA, shown)
        }
    }

    private fun magentaIn(color: Int) = minOf(Color.red(color), Color.blue(color)) - Color.green(color)

    // What the screen shows at this height, clear of the bar's clock, icons
    // and camera, once the pages are drawn as they are now.
    private fun colorAt(y: Int): Int {
        awaitFrame()
        val shot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        return shot.getPixel((shot.width * CLEAR_X).toInt(), y).also { shot.recycle() }
    }

    private fun awaitFrame() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val drawn = CountDownLatch(1)
        onMain {
            pager.viewTreeObserver.registerFrameCommitCallback(drawn::countDown)
            pager.invalidate()
        }
        assertTrue("no frame was drawn", drawn.await(WAIT_MS, TimeUnit.MILLISECONDS))
    }

    private fun shows(viewId: String, waitMs: Long = WAIT_MS): Boolean =
        device.wait(Until.hasObject(By.res(context.packageName, viewId)), waitMs) == true

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    private fun animations(on: Boolean) {
        runBlocking { graph.preferences.set(Pref.disableAnimations, !on) }
        device.waitForIdle()
        SystemClock.sleep(REST_MS)
    }

    private fun startOn(position: Int) {
        onMain { pager.turnTo(position, false) }
        await("not on $position") { restsOn(position) }
    }

    // A finger that goes the part of a page's width to the left (or right,
    // below 0) and the part `up` of its height, then lies still for restMs
    // before it lifts.
    private fun drag(
        part: Float, ms: Long, restMs: Long = 0L, up: Float = 0f, on: View = pager, beforeLift: () -> Unit = {}
    ) = trace(on, HALF + part / 2, ms, restMs, beforeLift) { moved -> part * moved to up * moved }

    // One that goes `out` that way first, and is brought back as fast to where
    // it was pressed and `past` it, the lift still at speed.
    private fun outAndBack(on: View, out: Float, past: Float) {
        val back = -sign(out) * past
        val turnAt = abs(out) / (abs(out) + abs(back - out))
        trace(on, HALF + (out + back) / 2, OUT_AND_BACK_MS) { moved ->
            val part = if (moved < turnAt) out * moved / turnAt else out + (back - out) * (moved - turnAt) / (1 - turnAt)
            part to 0f
        }
    }

    // `path`: how far the finger is, left and up in parts of the view, by the
    // part of the time gone. The events carry the times they were due, not
    // when they got sent: a busy emulator sends them late, and a flick with a
    // gap before its lift is a finger that stopped, which rightly turns no page.
    //
    // The first moves wait for the launcher as well, a frame each. The one that
    // starts a drag moves nothing yet, and moves sent during one slow frame come
    // as one: all of a flick then only started a drag, and turned no page.
    private fun trace(
        on: View, start: Float, ms: Long, restMs: Long = 0L, beforeLift: () -> Unit = {},
        path: (Float) -> Pair<Float, Float>
    ) {
        val (left, width, y) = onMain {
            val at = IntArray(2).also(on::getLocationOnScreen)
            Triple(at[0], on.width, at[1] + on.height * PRESS_Y)
        }
        val down = SystemClock.uptimeMillis()
        val starts = ViewConfiguration.get(context).scaledPagingTouchSlop * START_SLOPS
        fun send(action: Int, moved: Float, atMs: Long) {
            val (part, up) = path(moved)
            val x = left + width * (start - part)
            val starting = hypot(width * part, on.height * up) < starts
            val event = MotionEvent.obtain(down, down + atMs, action, x, y - on.height * up, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            // The lift waits until the launcher is done with it.
            instrumentation.uiAutomation.injectInputEvent(event, starting || action == MotionEvent.ACTION_UP)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, 0f, atMs = 0)
        val steps = (ms / STEP_MS).toInt()
        val moves = path(1f) != 0f to 0f || path(HALF) != 0f to 0f
        for (step in 1..steps) {
            SystemClock.sleep(STEP_MS)
            if (moves) send(MotionEvent.ACTION_MOVE, step / steps.toFloat(), step * STEP_MS)
        }
        if (restMs > 0) {
            SystemClock.sleep(restMs)
            send(MotionEvent.ACTION_MOVE, 1f, ms + restMs)
        }
        beforeLift()
        send(MotionEvent.ACTION_UP, 1f, ms + restMs)
    }

    private fun restsOn(position: Int): Boolean {
        val pages = pager.getChildAt(0) as RecyclerView
        return pager.scrollState == ViewPager2.SCROLL_STATE_IDLE && !pages.isLayoutRequested &&
            pages.layoutManager?.findViewByPosition(position)?.left == 0
    }

    // Now, not soon.
    private fun assertAtRestOn(position: Int) = onMain {
        assertEquals("still moving", ViewPager2.SCROLL_STATE_IDLE, pager.scrollState)
        assertEquals(position, pager.currentItem)
        assertTrue("not in place", restsOn(position))
    }

    // The settle has taken its first step, which names the page it goes to. A
    // slow frame can hold that back past the gap a test leaves.
    private fun awaitSettleTo(position: Int) =
        await("the swipe turned no page") { pager.currentItem == position }

    private fun awaitRest() {
        // Past the longest a press is held.
        SystemClock.sleep(REST_MS)
        await("the pager never came to rest") { restsOn(pager.currentItem) }
    }

    private fun await(message: String, holds: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        while (!onMain(holds)) {
            if (SystemClock.uptimeMillis() > deadline) throw AssertionError(message)
            SystemClock.sleep(STEP_MS)
        }
    }

    private fun <T> onMain(read: () -> T): T {
        var result: Result<T>? = null
        instrumentation.runOnMainSync { result = runCatching(read) }
        return checkNotNull(result).getOrThrow()
    }

    private companion object {
        const val PAGES = 4
        const val COPIES = 3
        const val WAIT_MS = 5_000L
        // The first test starts the launcher cold, on an emulator still busy.
        const val START_MS = 20_000L
        const val STEP_MS = 8L
        const val LONG_PRESS = "long_press_timeout"
        const val NO_LONG_PRESS_MS = 10_000
        const val FLICK = 0.15f
        const val FLICK_MS = 48L
        const val FAR = 0.65f
        const val SLOW_MS = 160L
        const val REST_MS = 300L
        const val TAP_MS = 24L
        const val HALF = 0.5f
        // How far a drag has surely started, in the slops it takes to.
        const val START_SLOPS = 2
        const val OUT = 0.3f
        const val OUT_AND_BACK_MS = 240L
        val PASTS = listOf(-0.05f, 0f, 0.08f)
        const val TAB_APPS = 4
        // Past a tab's settle.
        const val SETTLED_MS = 900L
        const val CLEAR_X = 0.35f
        // Of the widget's colour, half faded or not, and how even it is.
        const val SEEN = 100
        const val NEAR = 25
        // Low on the page, off a new layout's icons.
        const val PRESS_Y = 0.6f
    }
}
