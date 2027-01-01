package com.jwlei.nebula

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.SystemClock
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerShortcuts
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.nebulaStore
import com.jwlei.nebula.fixture.HomeApp
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.ExternalActions
import com.jwlei.nebula.ui.dropPendingRelocks
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a shortcut an app asks to add, as a browser does for a website, goes
// in the drawer's list, opens from it, and leaves it for the home screen's or
// for good (#34). The app here is Nebula itself. Changes the settings and puts
// them back, as PageSwipeTest does; run it the way SmokeTest's header says.
@RunWith(AndroidJUnit4::class)
class DrawerShortcutTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val preferences = context.appGraph.preferences
    private lateinit var storeBefore: Preferences

    @get:Rule
    val homeApp = HomeApp()

    @Before
    fun askToAddOne() {
        runBlocking {
            storeBefore = context.nebulaStore.data.first()
            preferences.set(Pref.drawerStyle, DrawerStyle.entries.first { it != DrawerStyle.PAGED_GRID })
            preferences.set(Pref.drawerSort, DrawerSort.ALPHA)
            preferences.set(Pref.drawerFrequentRow, false)
            preferences.set(Pref.drawerAutoKeyboard, false)
            preferences.set(Pref.drawerGroups, emptySet())
            preferences.set(Pref.smartFolders, false)
            preferences.set(Pref.drawerExtras, DrawerExtras().encode())
            // The dot of a new one is there without them (#57).
            preferences.set(Pref.badges, false)
            preferences.set(Pref.desktopLocked, false)
        }
        home()
        addToDrawer(ID, NAME)
        waitFor { shortcuts().size == 1 }
        openDrawer()
    }

    private fun addToDrawer(id: String, name: String) {
        val shortcut = ShortcutInfo.Builder(context, id)
            .setShortLabel(name)
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(Intent(context, SettingsActivity::class.java).setAction(Intent.ACTION_VIEW))
            .build()
        instrumentation.runOnMainSync {
            context.getSystemService(ShortcutManager::class.java).requestPinShortcut(shortcut, null)
        }
        click(By.text(context.getString(R.string.settings_section_drawer)))
    }

    @After
    fun putTheSettingsBack() {
        context.getSystemService(ShortcutManager::class.java).removeDynamicShortcuts(listOf("found"))
        device.pressHome()
        dropPendingRelocks()
        runBlocking {
            context.nebulaStore.edit { store ->
                store.clear()
                store += storeBefore
            }
        }
    }

    @Test
    fun itIsListedAndOpens() {
        find(By.text(NAME)).click()
        assertNotNull(
            "didn't open", device.wait(Until.findObject(By.res(context.packageName, "settingsRecycler")), START_MS)
        )
    }

    @Test
    fun itHasTheDotOfANewAppUntilItIsOpened() {
        find(By.desc(context.getString(R.string.a11y_new_app, NAME))).click()
        find(By.res(context.packageName, "settingsRecycler"))
        openDrawer()
        find(By.desc(NAME))
    }

    @Test
    fun withBothLocksOnItIsStillOfferedAndGoesWhereNewAppsGo() {
        val tab = DrawerGroup("Sites", emptySet(), id = "sites")
        runBlocking {
            preferences.set(Pref.desktopLocked, true)
            preferences.set(Pref.drawerTabBar, DrawerTabBar.TOP)
            preferences.set(Pref.drawerGroups, setOf(tab.encode()))
            preferences.updateDrawerExtras { it.copy(locked = true, newAppsTo = tab.id) }
        }
        home()
        addToDrawer("$ID&second", "Aab site")
        waitFor { shortcuts().size == 2 }
        waitFor { members().singleOrNull()?.let(DrawerShortcuts::isKey) == true }
        openDrawer()
        find(By.desc(context.getString(R.string.a11y_new_app, "Sites"))).click()
        find(By.text("Aab site")).click()
        find(By.res(context.packageName, "settingsRecycler"))
        openDrawer()
        find(By.desc("Sites"))
    }

    private fun members() = groups().single().members

    private fun groups() =
        runBlocking { preferences.snapshot() }.drawer.drawerGroups.mapNotNull(DrawerGroup::decode)

    @Test
    fun itsMenuTakesItOutAgain() {
        hold(find(By.text(NAME)))
        find(By.text(context.getString(R.string.edit)))
        assertNull("Uninstall on a shortcut", device.findObject(By.text(context.getString(R.string.uninstall))))
        click(By.text(context.getString(R.string.remove)))
        waitFor { shortcuts().isEmpty() }
        device.wait(Until.gone(By.text(NAME)), WAIT_MS)
        assertNull("still listed", device.findObject(By.text(NAME)))
    }

    // Left out of a locked drawer's menu, they looked as if a shortcut could
    // go in no folder (#55).
    @Test
    fun aLockedDrawerStillListsTheFoldersAndTabsItCanGoTo() {
        runBlocking { preferences.updateDrawerExtras { it.copy(locked = true) } }
        hold(find(By.text(NAME)))
        click(By.text(context.getString(R.string.add_to)))
        click(By.text(context.getString(R.string.new_folder_group)))
        find(By.text(context.getString(R.string.drawer_locked_toast)))
        click(By.text(context.getString(R.string.desktop_unlock)))

        hold(find(By.text(NAME)))
        click(By.text(context.getString(R.string.add_to)))
        click(By.text(context.getString(R.string.new_folder_group)))
        // Its checklist, with the shortcut ticked already.
        click(By.res(context.packageName, "appTraySave"))
        waitFor { groups().any { group -> group.members.any(DrawerShortcuts::isKey) } }
    }

    @Test
    fun oneFoundInSearchGoesStraightToTheDrawerUnlessItIsLocked() {
        val own = ShortcutInfo.Builder(context, "found").setShortLabel(FOUND)
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(Intent(context, SettingsActivity::class.java).setAction(Intent.ACTION_VIEW)).build()
        context.getSystemService(ShortcutManager::class.java).addDynamicShortcuts(listOf(own))
        runBlocking {
            preferences.set(Pref.searchShortcuts, true)
            preferences.updateDrawerExtras { it.copy(locked = true) }
        }
        home()
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_SEARCH)))
        find(By.clazz("android.widget.EditText")).text = FOUND
        val found = By.text(FOUND).clazz("android.widget.TextView")

        hold(find(found))
        click(By.text(context.getString(R.string.add_to_drawer)))
        find(By.text(context.getString(R.string.drawer_locked_toast)))
        assertEquals("added to a locked drawer", 1, shortcuts().size)

        click(By.text(context.getString(R.string.desktop_unlock)))
        hold(find(found))
        click(By.text(context.getString(R.string.add_to_drawer)))
        waitFor { shortcuts().any { it.id == "found" } }
    }

    // Held in its app's menu it has one of its own over it (#57).
    @Test
    fun oneHeldInItsAppsMenuGoesToTheDrawer() {
        val own = By.text(context.getString(R.string.action_open_search))
        val add = By.text(context.getString(R.string.add_to_drawer))
        openAppMenu()
        hold(find(own))
        find(add)
        // A press on the app's menu closes the shortcut's alone.
        click(By.text(context.getString(R.string.edit)))
        assertTrue("still open", device.wait(Until.gone(add), WAIT_MS))
        hold(find(own))
        click(add)
        waitFor { shortcuts().size == 2 }
        // By a row of its own: the shortcut's name is in the drawer's list by now.
        val edit = By.text(context.getString(R.string.edit))
        assertTrue("the app's menu stayed", device.wait(Until.gone(edit), WAIT_MS))
    }

    @Test
    fun aLockedHomeScreenOffersBothAndCanBeUnlockedThere() {
        runBlocking { preferences.set(Pref.desktopLocked, true) }
        val before = homeItems()
        openAppMenu()
        hold(find(By.text(context.getString(R.string.action_open_search))))
        find(By.text(context.getString(R.string.add_to_drawer)))
        click(By.text(context.getString(R.string.add_to_home)))
        find(By.text(context.getString(R.string.desktop_locked_toast)))
        assertEquals("added to a locked home screen", before, homeItems())

        click(By.text(context.getString(R.string.desktop_unlock)))
        openAppMenu()
        hold(find(By.text(context.getString(R.string.action_open_search))))
        click(By.text(context.getString(R.string.add_to_home)))
        waitFor { homeItems() > before }
    }

    private fun homeItems() = runBlocking { context.appGraph.repository.modelFlow.first() }.items.size

    // The menu it now has must not keep it from being dragged out.
    @Test
    fun oneDraggedOutOfItsAppsMenuLandsOnTheHomeScreen() {
        openAppMenu()
        val from = find(By.text(context.getString(R.string.action_open_search))).visibleCenter
        val before = homeItems()
        val middle = android.graphics.Point(device.displayWidth / 2, device.displayHeight / 2)
        // Held in place, then moved.
        device.swipe(Array(HOLD_STEPS) { from } + middle, DRAG_STEPS)
        waitFor { homeItems() > before }
        assertNull("the menu stayed", device.findObject(By.text(context.getString(R.string.add_to_drawer))))
    }

    // Just installed, so it is in view under this order.
    private fun openAppMenu() {
        runBlocking { preferences.set(Pref.drawerSort, DrawerSort.LAST_UPDATED) }
        home()
        openDrawer()
        hold(find(By.text(context.getString(R.string.settings_launcher_label))))
    }

    // Left out of the menu, it looked as if the shortcut could never go (#54).
    @Test
    fun aLockedDrawerSaysWhyItStaysAndCanBeUnlockedThere() {
        runBlocking { preferences.updateDrawerExtras { it.copy(locked = true) } }
        hold(find(By.text(NAME)))
        click(By.text(context.getString(R.string.remove)))
        find(By.text(context.getString(R.string.drawer_locked_toast)))
        assertEquals("removed from a locked drawer", 1, shortcuts().size)

        click(By.text(context.getString(R.string.desktop_unlock)))
        hold(find(By.text(NAME)))
        click(By.text(context.getString(R.string.remove)))
        waitFor { shortcuts().isEmpty() }
    }

    // With nothing left in its menu the lock says so instead: the drawer's,
    // whatever the home screen's is, and the next tap is its button's.
    @Test
    fun oneInALockedDrawersDockUnlocksTheDrawerWithOneTap() {
        val key = DrawerDock.shortcutKey(0L, context.packageName, ID)
        runBlocking {
            preferences.set(Pref.popupLockedRows, false)
            preferences.set(Pref.desktopLocked, true)
            preferences.updateDrawerExtras {
                it.copy(locked = true, dock = DrawerDock(enabled = true, names = mapOf(key to DOCKED)).withAdded(null, key))
            }
        }
        // Shorter than hold: the message is gone again by the end of that.
        find(By.text(DOCKED)).click(SHORT_HOLD_MS)
        find(By.text(context.getString(R.string.drawer_locked_toast)))
        click(By.text(context.getString(R.string.desktop_unlock)))
        waitFor { !DrawerExtras.of(runBlocking { preferences.snapshot() }).locked }
        assertTrue("the home screen was unlocked", runBlocking { preferences.snapshot() }.home.desktopLocked)
    }

    @Test
    fun onTheHomeScreenItIsAShortcutAndMovesBack() {
        hold(find(By.text(NAME)))
        click(By.text(context.getString(R.string.add_to)))
        click(By.text(context.getString(R.string.add_to_home_short)))
        waitFor { placed().size == 1 }
        val item = placed().single()
        assertEquals(ItemType.SHORTCUT, item.itemType)
        assertNotNull("no picture", item.iconBase64)

        runBlocking { preferences.set(Pref.drawerExtras, DrawerExtras().encode()) }
        hold(find(By.text(NAME)))
        click(By.text(context.getString(R.string.move_to_drawer)))
        waitFor { placed().isEmpty() && shortcuts().size == 1 }
    }

    private fun shortcuts() = DrawerExtras.of(runBlocking { preferences.snapshot() }).shortcuts

    private fun placed() =
        runBlocking { context.appGraph.repository.modelFlow.first() }.items.filter { it.shortcutId == ID }

    private fun home() {
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        find(By.res(context.packageName, "workspacePager"))
    }

    private fun openDrawer() {
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        find(By.res(context.packageName, "drawerSheet"))
        device.waitForIdle()
    }

    private fun hold(what: UiObject2) {
        val at = what.visibleCenter
        device.swipe(at.x, at.y, at.x, at.y, HOLD_STEPS)
    }

    private fun click(what: androidx.test.uiautomator.BySelector) = find(what).click()

    private fun find(what: androidx.test.uiautomator.BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(what), START_MS)) { "no $what" }

    private fun waitFor(holds: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        while (!holds()) {
            check(SystemClock.uptimeMillis() < deadline) { "it never came" }
            SystemClock.sleep(POLL_MS)
        }
    }

    private companion object {
        // First in the list, so it is in view.
        const val NAME = "Aaa site"
        const val DOCKED = "Docked site"
        const val FOUND = "Zqxw chat"
        const val ID = "https://example.org/a b?x=1,2"
        const val WAIT_MS = 5_000L
        const val START_MS = 15_000L
        const val POLL_MS = 50L
        const val HOLD_STEPS = 200
        const val SHORT_HOLD_MS = 1_000L
        const val DRAG_STEPS = 5
    }
}
