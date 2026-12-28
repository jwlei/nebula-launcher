package com.supernova.launcher

import android.content.Intent
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.supernova.launcher.ui.FolderMoveMode
import com.supernova.launcher.ui.IndicatorStyle
import com.supernova.launcher.ui.PageIndicatorView
import com.supernova.launcher.ui.PagedGridLayoutManager
import com.supernova.launcher.ui.PlacementOverlay
import com.supernova.launcher.ui.WidgetPickerAdapter
import com.supernova.launcher.ui.WidgetPickerGroup
import com.supernova.launcher.ui.WidgetPickerContents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherAccessibilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun dotsAndLineExposeSelectablePagesEvenWhenAutoHidden() {
        instrumentation.runOnMainSync {
            val indicator = PageIndicatorView(context)
            indicator.layout(0, 0, 600, 60)
            var selected = -1
            indicator.onPageClick = { selected = it }
            val provider = checkNotNull(indicator.accessibilityNodeProvider)
            for (style in listOf(IndicatorStyle.DOTS, IndicatorStyle.LINE)) {
                indicator.configure(style, 3, autoHide = true, color = -1, motion = 0f)
                indicator.onPageScrolled(1, 0f)
                val page = checkNotNull(provider.createAccessibilityNodeInfo(1))
                assertEquals(context.getString(R.string.page_desc, 2, 3), page.contentDescription)
                assertTrue(page.isSelected)
                assertFalse(checkNotNull(provider.createAccessibilityNodeInfo(2)).isSelected)
                selected = -1
                assertTrue(provider.performAction(2, AccessibilityNodeInfo.ACTION_CLICK, null))
                assertEquals(2, selected)
            }
            // Nebula (Supernova #687): the home page is named, its dot marked or not.
            indicator.home = PageIndicatorView.HomePage(1, housed = false)
            val home = checkNotNull(provider.createAccessibilityNodeInfo(1))
            assertEquals(context.getString(R.string.page_desc_home, 2, 3), home.contentDescription)
            indicator.configure(IndicatorStyle.NONE, 3, false, -1, 0f)
            assertFalse(provider.performAction(2, AccessibilityNodeInfo.ACTION_CLICK, null))
        }
    }

    @Test
    fun pickerAnnouncesTheAppCountAndStateAsOneRow() {
        instrumentation.runOnMainSync {
            val parent = FrameLayout(ContextThemeWrapper(context, R.style.Theme_Supernova))
            val adapter = WidgetPickerAdapter({}, {})
            val group = WidgetPickerGroup("clock", "Clock", null, 2, 0) {
                WidgetPickerContents(emptyList(), emptyList())
            }
            adapter.submit(listOf(group), expandAll = false)
            val holder = adapter.createViewHolder(parent, adapter.getItemViewType(0))
            adapter.bindViewHolder(holder, 0)
            val icon = holder.itemView.findViewById<View>(R.id.headerIcon)
            assertNull(icon.contentDescription)
            assertFalse(icon.isImportantForAccessibility)
            val count = context.resources.getQuantityString(R.plurals.widget_count, 2, 2)
            val collapsed = context.getString(R.string.a11y_collapsed)
            // Nebula: open or closed is the row's state (SpokenRole.folds), which
            // a screen reader says with its name.
            assertEquals("Clock, $count", holder.itemView.contentDescription)
            assertEquals(collapsed, ViewCompat.getStateDescription(holder.itemView))
            var reset = false
            adapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
                override fun onChanged() { reset = true }
            })
            holder.itemView.performClick()
            assertFalse("expansion reset the whole list", reset)
            adapter.onBindViewHolder(holder, 0)
            val expanded = context.getString(R.string.a11y_expanded)
            assertEquals("Clock, $count", holder.itemView.contentDescription)
            assertEquals(expanded, ViewCompat.getStateDescription(holder.itemView))
        }
    }

    private fun launcher(): LauncherActivity {
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        // An idle window can still belong to the previous activity.
        val deadline = SystemClock.uptimeMillis() + 10_000
        var activity: LauncherActivity? = null
        do {
            instrumentation.runOnMainSync {
                activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<LauncherActivity>().singleOrNull { it.hasWindowFocus() }
            }
            if (activity == null) SystemClock.sleep(50)
        } while (activity == null && SystemClock.uptimeMillis() < deadline)
        return checkNotNull(activity) { "Launcher did not resume with window focus" }
    }

    @Test
    fun editHomeActionOpensTheWidgetSheet() {
        val activity = launcher()
        instrumentation.runOnMainSync {
            val pager = activity.findViewById<View>(R.id.workspacePager)
            val edit = pager.createAccessibilityNodeInfo().actionList.single {
                it.label == activity.getString(R.string.a11y_edit_home)
            }
            assertTrue(pager.performAccessibilityAction(edit.id, null))
            assertTrue(activity.findViewById<View>(R.id.editChipSettings).isShown)
            activity.onBackPressedDispatcher.onBackPressed()
        }
    }

    @Test
    fun folderSpotsFollowTheSettledPageInBothDirections() {
        val activity = launcher()
        lateinit var content: FrameLayout
        lateinit var grid: RecyclerView
        lateinit var layer: PlacementOverlay
        var picked = -1
        instrumentation.runOnMainSync {
            content = FrameLayout(activity)
            grid = RecyclerView(activity).apply {
                layoutManager = PagedGridLayoutManager(4, 7)
                adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                    override fun getItemCount() = 44
                    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
                        object : RecyclerView.ViewHolder(View(activity).apply {
                            layoutParams = RecyclerView.LayoutParams(60, 60)
                        }) {}
                    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
                }
            }
            content.addView(grid)
            activity.addContentView(content, ViewGroup.LayoutParams(400, 700))
        }
        fun awaitPosition(first: Int) {
            val deadline = SystemClock.uptimeMillis() + 5000
            val expected = activity.getString(R.string.a11y_spot_position, first, 44)
            var label: CharSequence? = null
            do {
                SystemClock.sleep(50)
                instrumentation.runOnMainSync {
                    label = layer.accessibilityNodeProvider?.createAccessibilityNodeInfo(0)?.contentDescription
                }
            } while (label != expected && SystemClock.uptimeMillis() < deadline)
            assertEquals(expected, label)
        }
        try {
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                FolderMoveMode.start(content, grid, "Test", 0) { picked = it }
                layer = content.getChildAt(1) as PlacementOverlay
            }
            awaitPosition(1)
            instrumentation.runOnMainSync { assertTrue(layer.onScroll!!.invoke(true)) }
            awaitPosition(29)
            instrumentation.runOnMainSync { assertTrue(layer.onScroll!!.invoke(false)) }
            awaitPosition(1)
            instrumentation.runOnMainSync {
                assertTrue(layer.accessibilityNodeProvider!!.performAction(1, AccessibilityNodeInfo.ACTION_CLICK, null))
                assertEquals(1, picked)
            }
        } finally {
            instrumentation.runOnMainSync { (content.parent as ViewGroup).removeView(content) }
        }
    }
}
