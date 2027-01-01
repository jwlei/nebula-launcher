package com.jwlei.nebula

import android.content.Intent
import android.provider.Settings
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
import com.jwlei.nebula.ui.ShortcutTarget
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
// would change it says that the home screen is locked and does nothing, and
// Unlock beside that lets it work. Changes the layout and puts it back, as LayoutEditTest does; run it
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
            device.wait(Until.gone(By.text(context.getString(R.string.desktop_locked_toast))), WAIT_MS)
        }
    }

    // Show locked actions off: they are left out, and what isn't locked stays.
    @Test
    fun theyAreLeftOutWithTheSettingOff() {
        runBlocking { graph.preferences.set(Pref.popupLockedRows, false) }
        waitFor { !runBlocking { graph.preferences.snapshot() }.menu.popupLockedRows }
        hold(find(By.descContains("Locked folder")))
        find(By.text(context.getString(R.string.edit)))
        listOf(R.string.remove, R.string.select_apps, R.string.sort, R.string.widget_resize).forEach { row ->
            assertFalse(device.hasObject(By.text(context.getString(row))))
        }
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

        find(By.text(context.getString(R.string.desktop_unlock))).click()
        waitFor { !runBlocking { graph.preferences.snapshot() }.home.desktopLocked }
        remove(icon())
        waitFor { !isThere(id) }
    }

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
    }
}
