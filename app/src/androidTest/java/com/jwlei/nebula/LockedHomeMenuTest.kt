package com.jwlei.nebula

import android.content.Intent
import android.graphics.Point
import android.provider.Settings
import android.view.ViewGroup
import androidx.core.view.descendants
import android.os.SystemClock
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.jwlei.nebula.data.BackupPayload
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.nebulaStore
import com.jwlei.nebula.fixture.HomeApp
import com.jwlei.nebula.fixture.MakeShortcutActivity
import com.jwlei.nebula.ui.DesktopLock
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.LockedLook
import com.jwlei.nebula.ui.ShortcutTarget
import com.jwlei.nebula.widget.WidgetResizeFrame
import com.jwlei.nebula.ui.dropPendingRelocks
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a locked home screen takes no row out of a menu (#54): one that
// would change it brings up a padlock and does nothing, and holding that lets
// it work. Changes the layout and puts it back, as LayoutEditTest does; run it
// the way SmokeTest's header says.
@RunWith(AndroidJUnit4::class)
class LockedHomeMenuTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val graph = context.appGraph
    private var storeBefore: Preferences? = null

    @get:Rule
    val homeApp = HomeApp()

    @Before
    fun aFolderOnALockedHomeScreen() {
        runBlocking {
            storeBefore = context.nebulaStore.data.first()
            val prefs = graph.preferences.snapshot()
            val model = graph.repository.modelFlow.first()
            val free = WorkspaceGeometry.findFreeCell(
                model, model.defaultPage, 1, 1, prefs.home.gridCols, prefs.home.gridRows
            )
            assumeNotNull("no free cell on the main page", free)
            val folder = LauncherItem(
                id = FOLDER, itemType = ItemType.FOLDER, label = "Locked folder",
                page = model.defaultPage, cellX = free!!.first, cellY = free.second
            )
            // Three, so that the folder stays open when one goes.
            val members = MEMBERS.mapIndexed { rank, name ->
                LauncherItem(
                    id = name, itemType = ItemType.SHORTCUT, label = name, intentUri = "https://example.com/$rank",
                    container = ContainerType.FOLDER, folderId = FOLDER, rank = rank
                )
            }
            val raw = Json.encodeToString(BackupPayload(1, 0L, model.copy(items = model.items + folder + members), prefs))
            graph.repository.importBackup(raw, { _, _ -> true }, { _, _ -> true })
            graph.preferences.set(Pref.folderLabels, true)
            graph.preferences.set(Pref.popupActionIcons, false)
            graph.preferences.set(Pref.desktopLocked, true)
        }
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    @After
    fun putTheLayoutBack() {
        device.pressHome()
        dropPendingRelocks()
        val before = storeBefore ?: return
        runBlocking {
            context.nebulaStore.edit { store ->
                store.clear()
                store += before
            }
        }
    }

    @Test
    fun anItemOnThePage() = staysUntilUnlocked(FOLDER) { find(By.descContains("Locked folder")) }

    @Test
    fun anAppInAnOpenFolder() {
        find(By.descContains("Locked folder")).click()
        staysUntilUnlocked(MEMBERS.first()) {
            find(By.res(context.packageName, "folderGrid")).let { find(By.text(MEMBERS.first())) }
        }
    }

    // One hold per row: a tapped row closes its menu.
    @Test
    fun everyRowOfAFolderSaysSo() {
        listOf(R.string.select_apps, R.string.sort, R.string.widget_resize).forEach { row ->
            pick(row, find(By.descContains("Locked folder")))
            find(By.text(context.getString(R.string.desktop_locked_toast)))
            // What it will go on to.
            find(By.text(context.getString(row)))
            device.pressBack()
            assertTrue("Back left it up", device.wait(Until.gone(padlock()), WAIT_MS))
            assertTrue("Back unlocked", desktopLocked())
        }
    }

    // Its frame goes round the icon, which the unlock must not have replaced.
    @Test
    fun unlockGoesOnToResize() {
        pick(R.string.widget_resize, find(By.descContains("Locked folder")))
        openPadlock()
        waitFor { !desktopLocked() }
        device.waitForIdle()
        waitFor { framesUp() == 1 }
    }

    private fun framesUp(): Int {
        var up = 0
        onLauncher { launcher ->
            val root = launcher.window.decorView as ViewGroup
            up = root.descendants.count { it is WidgetResizeFrame && it.isShown }
        }
        return up
    }

    // Let go too soon, it stays locked.
    @Test
    fun aTapOnThePadlockDoesNotOpenIt() {
        pick(R.string.remove, find(By.descContains("Locked folder")))
        find(padlock()).click()
        SystemClock.sleep(HELD_MS)
        assertTrue("a tap opened it", desktopLocked())
        assertTrue("it closed", device.hasObject(padlock()))
    }

    // A finger that shifts while the menu is read leaves it open.
    @Test
    fun aSmallMoveKeepsTheMenu() {
        device.waitForIdle()
        val from = find(By.descContains("Locked folder")).visibleCenter
        val near = Point(from.x + (SMALL_MOVE_DP * context.resources.displayMetrics.density).toInt(), from.y)
        device.swipe(Array(HOLD_STEPS / 4) { from } + near, DRAG_STEPS)
        find(By.text(context.getString(R.string.select_apps)))
        assertFalse("the padlock came up", device.hasObject(padlock()))
    }

    // The tick, taken off, keeps it unlocked once Nebula is left.
    @Test
    fun theTickDecidesWhetherItLocksAgain() {
        runBlocking { graph.preferences.set(Pref.desktopAutoRelock, true) }
        pick(R.string.sort, find(By.descContains("Locked folder")))
        val tick = find(By.text(context.getString(R.string.lock_pad_relock)))
        assertTrue("it starts as Relock automatically", tick.isChecked)
        tick.click()
        openPadlock()
        waitFor { !desktopLocked() }
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        device.wait(Until.gone(By.pkg(context.packageName)), WAIT_MS)
        SystemClock.sleep(HELD_MS)
        assertFalse("it locked again", desktopLocked())
    }

    @Test
    fun aPullBringsUpThePadlockWithNoMenuOverIt() {
        device.waitForIdle()
        val from = find(By.descContains("Locked folder")).visibleCenter
        val to = Point(device.displayWidth / 2, device.displayHeight / 2)
        device.swipe(Array(HOLD_STEPS / 4) { from } + to, DRAG_STEPS)
        find(padlock())
        find(By.text(context.getString(R.string.edit_order_drag, "Locked folder")))
        assertFalse("the menu stayed", device.hasObject(By.text(context.getString(R.string.select_apps))))
        openPadlock()
        waitFor { !desktopLocked() }
    }

    // Backed out of, what was asked for first is forgotten.
    @Test
    fun unlockDoesWhatWasAskedForLast() {
        pick(R.string.remove, find(By.descContains("Locked folder")))
        find(padlock())
        device.pressBack()
        assertTrue(device.wait(Until.gone(padlock()), WAIT_MS))
        hold(find(By.descContains("Locked folder")))
        find(By.text(context.getString(R.string.select_apps))).click()
        openPadlock()
        find(By.res(context.packageName, "appTraySave"))
        assertTrue("removed as well", isThere(FOLDER))
    }

    // Show locked actions on Hidden: they are left out, and what isn't locked stays.
    @Test
    fun theyAreLeftOutWithTheSettingOff() {
        runBlocking { graph.preferences.set(Pref.lockedLook, LockedLook.HIDDEN) }
        waitFor { runBlocking { graph.preferences.snapshot() }.menu.lockedLook == LockedLook.HIDDEN }
        hold(find(By.descContains("Locked folder")))
        find(By.text(context.getString(R.string.edit)))
        listOf(R.string.remove, R.string.select_apps, R.string.sort, R.string.widget_resize).forEach { row ->
            assertFalse(device.hasObject(By.text(context.getString(row))))
        }
    }

    // Hidden is about the menus: an Edit sheet keeps its gestures, and the
    // padlock shows over the sheet (#66).
    @Test
    fun editKeepsTheGesturesAndUnlocksOnTheWayToOne() {
        runBlocking { graph.preferences.set(Pref.lockedLook, LockedLook.HIDDEN) }
        waitFor { runBlocking { graph.preferences.snapshot() }.menu.lockedLook == LockedLook.HIDDEN }
        pick(R.string.edit, find(By.descContains("Locked folder")))
        find(By.text(context.getString(R.string.swipe_down_title))).click()
        openPadlock()
        waitFor { !desktopLocked() }
        find(By.text(context.getString(R.string.set_swipe_down_action)))
    }

    // Its app's own screen covers Nebula, which is then left: the lock waits
    // for the icon, and goes on again the next time.
    @Test
    fun aShortcutMadeOnItsAppsScreenIsPlacedOnceUnlocked() {
        runBlocking { graph.preferences.set(Pref.desktopAutoRelock, true) }
        find(By.descContains("Locked folder"))
        onLauncher { DesktopLock.unlock(it.model()) }
        waitFor { !desktopLocked() }
        device.waitForIdle()
        onLauncher {
            val screen = MakeShortcutActivity::class.java.name
            it.shortcutPlacer.pick(ShortcutTarget.Create(instrumentation.context.packageName, screen))
        }
        find(By.text(MakeShortcutActivity.FINISH)).click()
        waitFor { runBlocking { graph.repository.modelFlow.first() }.items.any { it.label == MakeShortcutActivity.NAME } }

        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        waitFor { desktopLocked() }
    }

    private fun desktopLocked() = runBlocking { graph.preferences.snapshot() }.home.desktopLocked

    private fun LauncherActivity.model() = ViewModelProvider(this)[LauncherViewModel::class.java]

    private fun onLauncher(act: (LauncherActivity) -> Unit) = instrumentation.runOnMainSync {
        act(
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().single()
        )
    }

    private fun staysUntilUnlocked(id: String, icon: () -> UiObject2) {
        remove(icon())
        find(By.text(context.getString(R.string.desktop_locked_toast)))
        assertTrue("removed from a locked home screen", isThere(id))

        openPadlock()
        // And it goes on with what was asked for (#64).
        waitFor { !isThere(id) }
        assertFalse("still locked", desktopLocked())
    }

    private fun padlock() = By.desc(context.getString(R.string.desktop_unlock))

    private fun openPadlock() = find(padlock()).click(HELD_MS)

    private fun remove(icon: UiObject2) = pick(R.string.remove, icon)

    private fun pick(row: Int, icon: UiObject2) {
        hold(icon)
        find(By.text(context.getString(row))).click()
    }

    private fun hold(icon: UiObject2) {
        device.waitForIdle()
        val at = icon.visibleCenter
        device.swipe(at.x, at.y, at.x, at.y, HOLD_STEPS)
    }

    private fun isThere(id: String) = runBlocking { graph.repository.modelFlow.first() }.items.any { it.id == id }

    private fun find(what: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(what), WAIT_MS)) { "no $what" }

    private fun waitFor(holds: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        while (!holds()) {
            check(SystemClock.uptimeMillis() < deadline) { "it never came" }
            SystemClock.sleep(POLL_MS)
        }
    }

    private companion object {
        const val FOLDER = "locked-home-folder"
        val MEMBERS = listOf("Alpha fixture", "Beta fixture", "Gamma fixture")
        const val WAIT_MS = 10_000L
        const val POLL_MS = 50L
        const val HOLD_STEPS = 200
        const val DRAG_STEPS = 5

        // Longer than the padlock takes to open.
        const val HELD_MS = 1_500L
        const val SMALL_MOVE_DP = 30
    }
}
