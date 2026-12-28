package com.supernova.launcher

import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Point
import android.os.Process
import android.os.SystemClock
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.TopRowPins
import com.supernova.launcher.data.supernovaStore
import com.supernova.launcher.data.supernovaUsageStore
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.ExternalActions
import com.supernova.launcher.ui.PopupExtraRow
import com.supernova.launcher.ui.PopupRows
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: an app is pinned to the drawer's favorites row from its long-press
// menu, and not by a drag. Changes the settings and puts them back, as
// PageSwipeTest does; run it the way SmokeTest's header says.
@RunWith(AndroidJUnit4::class)
class FavoritesRowPinTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val preferences = context.appGraph.preferences
    private lateinit var storeBefore: Preferences
    private lateinit var usageBefore: Preferences

    @Before
    fun openADrawerWithTheRow() {
        runBlocking {
            storeBefore = context.supernovaStore.data.first()
            usageBefore = context.supernovaUsageStore.data.first()
            openSomeApps()
            preferences.set(Pref.drawerStyle, DrawerStyle.entries.first { it != DrawerStyle.PAGED_GRID })
            preferences.set(Pref.drawerFrequentRow, true)
            preferences.set(Pref.drawerAutoKeyboard, false)
            preferences.set(Pref.popupItemsDrawer, "")
            // The row unpinned, full of other apps, and nothing locked.
            preferences.set(Pref.drawerExtras, DrawerExtras().encode())
        }
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        find("workspacePager")
        openDrawer()
    }

    @After
    fun putTheSettingsBack() {
        device.pressBack()
        device.pressHome()
        runBlocking {
            context.supernovaStore.edit { store ->
                store.clear()
                store += storeBefore
            }
            context.supernovaUsageStore.edit { usage ->
                usage.clear()
                usage += usageBefore
            }
        }
    }

    // The row shows the apps opened last: on a new emulator there are none,
    // and no row.
    private suspend fun openSomeApps() {
        context.getSystemService(LauncherApps::class.java).getActivityList(null, Process.myUserHandle())
            .take(OPENED)
            .forEach { preferences.recordLaunch("0/${it.componentName.packageName}/${it.componentName.className}") }
    }

    @Test
    fun theMenuPinsAnAppOfTheList() {
        hold(listApp())
        val pin = checkNotNull(menuRow(R.string.top_row_pin)) { "no Pin in the menu" }
        val edit = checkNotNull(menuRow(R.string.edit)) { "no Edit in the menu" }
        assertTrue("Pin isn't over the app's own rows", pin.visibleBounds.bottom < edit.visibleBounds.top)
        pin.click()
        assertEquals(1, stored { it.topRow.pins.isNotEmpty() }.topRow.pins.size)
    }

    @Test
    fun pinTurnedOffStaysInTheRowAlone() {
        val rows = PopupRows.drawerDefaults - PopupExtraRow.FAVORITES_ROW
        runBlocking { preferences.set(Pref.popupItemsDrawer, PopupRows.encode(rows)) }
        hold(listApp())
        assertNotNull("no menu", menuRow(R.string.app_info))
        assertNull("Pin on an app of the list", device.findObject(By.text(context.getString(R.string.top_row_pin))))
        device.pressBack()
        hold(rowApp())
        assertNotNull("no Pin on an app of the row", menuRow(R.string.top_row_pin))
    }

    // Show on, under Favorites row: All apps leaves a tab without the row, and
    // its apps without Pin; Every tab gives it both.
    @Test
    fun aTabWithoutTheRowHasNoPin() {
        openTheTab(rowOnEveryTab = false)
        hold(listApp())
        assertNotNull("no menu", menuRow(R.string.app_info))
        assertNull("Pin in a tab without the row", device.findObject(By.text(context.getString(R.string.top_row_pin))))
    }

    @Test
    fun aTabWithARowOfItsOwnHasPin() {
        openTheTab(rowOnEveryTab = true)
        hold(listApp())
        checkNotNull(menuRow(R.string.top_row_pin)) { "no Pin in a tab with the row" }.click()
        val topRow = stored { it.topRow.tabs.isNotEmpty() }.topRow
        assertEquals("pinned to another tab's row", setOf(TAB), topRow.tabs.keys)
        assertEquals(emptyList<String>(), topRow.pins)
    }

    // A tab with every app in it, which the drawer opens on.
    private fun openTheTab(rowOnEveryTab: Boolean) {
        device.pressHome()
        assertTrue("the drawer stayed open", device.wait(Until.gone(By.res(context.packageName, "drawerSheet")), WAIT_MS))
        runBlocking {
            val apps = context.getSystemService(LauncherApps::class.java)
                .getActivityList(null, Process.myUserHandle())
                .map { "0/${it.componentName.packageName}/${it.componentName.className}" }
            preferences.saveDrawerGroup(DrawerGroup(TAB, apps.toSet(), id = TAB))
            preferences.set(Pref.drawerDefaultTab, TAB)
            preferences.set(Pref.drawerExtras, DrawerExtras(topRow = TopRowPins(perTab = rowOnEveryTab)).encode())
        }
        openDrawer()
    }

    private fun openDrawer() {
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        find("drawerSheet")
        device.waitForIdle()
    }

    @Test
    fun aDragOntoTheRowPinsNothing() {
        val from = listApp().visibleCenter
        val to = rowApp().visibleCenter
        device.swipe(arrayOf(from, from, from, Point(from.x, (from.y + to.y) / 2), to, to), HOLD_STEPS)
        // Let go over the row, the app is moved in the list, as anywhere on it.
        val extras = stored { it.orders.isNotEmpty() }
        assertTrue("the app wasn't dragged", extras.orders.isNotEmpty())
        assertEquals(emptyList<String>(), extras.topRow.pins)
    }

    // The drawer's settings once they hold what is waited for, or as they are
    // when that never comes: they are saved off the main thread.
    private fun stored(holds: (DrawerExtras) -> Boolean): DrawerExtras {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        while (true) {
            val extras = DrawerExtras.of(runBlocking { preferences.snapshot() })
            if (holds(extras) || SystemClock.uptimeMillis() > deadline) return extras
            SystemClock.sleep(POLL_MS)
        }
    }

    // The last app in view, clear of the row at the top.
    private fun listApp(): UiObject2 = apps("drawerRecycler").last { it.visibleBounds.bottom < device.displayHeight * LOW }

    private fun rowApp(): UiObject2 = apps("drawerFrequentRow").first()

    private fun apps(parent: String): List<UiObject2> =
        find(parent).findObjects(By.longClickable(true)).also { check(it.isNotEmpty()) { "no apps in $parent" } }

    private fun hold(app: UiObject2) {
        val at = app.visibleCenter
        device.swipe(at.x, at.y, at.x, at.y, HOLD_ALONE_STEPS)
    }

    private fun menuRow(text: Int): UiObject2? = device.wait(Until.findObject(By.text(context.getString(text))), WAIT_MS)

    private fun find(viewId: String): UiObject2 =
        checkNotNull(device.wait(Until.findObject(By.res(context.packageName, viewId)), START_MS)) { "no $viewId" }

    private companion object {
        const val WAIT_MS = 5_000L
        const val POLL_MS = 50L
        const val START_MS = 20_000L

        // Steps of about 5 ms: past the long press, for each stretch of the
        // drag and for a hold alone.
        const val HOLD_STEPS = 120
        const val HOLD_ALONE_STEPS = 200
        const val LOW = 0.8f
        const val OPENED = 5
        const val TAB = "Test tab"
    }
}
