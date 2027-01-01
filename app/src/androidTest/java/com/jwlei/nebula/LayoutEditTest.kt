package com.jwlei.nebula

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Point
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.jwlei.nebula.data.PlacementSpots
import com.jwlei.nebula.data.BackupPayload
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.FolderCopy
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.ExternalActions
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.viewpager2.widget.ViewPager2
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.ui.BehindLaunch
import com.jwlei.nebula.ui.FolderCardFollow
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.HomeDropMark
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.imports.ForeignGrid
import com.jwlei.nebula.data.imports.ForeignItem
import com.jwlei.nebula.data.imports.ForeignKind
import com.jwlei.nebula.data.imports.ForeignLayout
import com.jwlei.nebula.data.imports.ForeignPlace
import com.jwlei.nebula.data.imports.ImportPick
import com.jwlei.nebula.data.imports.IntentText
import com.jwlei.nebula.data.imports.LayoutConverter
import com.jwlei.nebula.data.imports.PickedLayout
import com.jwlei.nebula.data.nebulaStore
import com.jwlei.nebula.data.withPrivacy
import com.jwlei.nebula.widget.NebulaWidgetHost
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeNotNull
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// The edits a user makes to the home screen, made for real on a device: an
// icon dragged to a free cell, an icon moved by its screen reader action,
// and a backup restored over a changed layout.
//
// Unlike SmokeTest these change the layout and the settings. Each test
// starts by remembering the store that holds both, key for key, and ends by
// putting exactly that back, along with the automatic backups folder,
// whether it passed or not: the phone is left as it was found. Run them the
// way SmokeTest's header says, never with connectedDebugAndroidTest.
@RunWith(AndroidJUnit4::class)
class LayoutEditTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph

    private lateinit var backup: String
    private lateinit var storeBefore: Preferences
    private lateinit var modelBefore: LauncherModel
    private lateinit var prefsBefore: LauncherPrefs
    private val autoBackups = File(context.filesDir, "auto_backups")
    private val autoBackupsKept = File(context.cacheDir, "layout-edit-test-auto-backups")

    @Before
    fun rememberTheLayout() {
        runBlocking {
            storeBefore = context.nebulaStore.data.first()
            prefsBefore = graph.preferences.snapshot()
            modelBefore = graph.repository.modelFlow.first()
            backup = graph.repository.exportBackup()
        }
        autoBackupsKept.deleteRecursively()
        if (autoBackups.exists()) autoBackups.copyRecursively(autoBackupsKept, overwrite = true)

        // By class: this build needn't be the default home app.
        context.startActivity(
            Intent(context, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue("the home screen didn't draw", shows("workspacePager"))
        // The page is there before its icons are: a fresh process binds
        // them once they have been rendered.
        modelBefore.items.firstOrNull { it.container == ContainerType.WORKSPACE && it.label.isNotBlank() }
            ?.let { device.wait(Until.hasObject(By.desc(it.label)), WAIT_MS) }
        device.waitForIdle()
        // Started while already in front, the launcher takes this as the
        // home button pressed again, which may be set to open the drawer.
        if (device.hasObject(By.res(appId, "drawerSheet"))) {
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS)
        }
    }

    // The store as it was, key for key: not a backup import, which would
    // leave every setting stored where before only the changed ones were.
    @After
    fun putTheLayoutBack() {
        runBlocking {
            context.nebulaStore.edit { store ->
                store.clear()
                store += storeBefore
            }
            assertEquals("the layout wasn't restored", modelBefore, graph.repository.modelFlow.first())
            assertEquals("the settings weren't restored", prefsBefore, graph.preferences.snapshot())
        }
        autoBackups.deleteRecursively()
        if (autoBackupsKept.exists()) autoBackupsKept.copyRecursively(autoBackups, overwrite = true)
        autoBackupsKept.deleteRecursively()
    }

    @Test
    fun anIconDragsToAFreeCell() {
        assumeFalse("the desktop is locked", prefsBefore.home.desktopLocked)
        val cols = prefsBefore.home.gridCols
        val rows = prefsBefore.home.gridRows
        val page = modelBefore.defaultPage
        val icon = iconsOnPage(page).firstOrNull()
        val free = WorkspaceGeometry.findFreeCell(modelBefore, page, 1, 1, cols, rows)
        assumeNotNull("no icon to drag on the main page", icon)
        assumeNotNull("no free cell on the main page", free)
        val view = device.findObject(By.desc(icon!!.label))

        // The grid as the page lays it out, checked against where the icon
        // itself sits before anything is dragged by it.
        val pager = device.findObject(By.res(appId, "workspacePager")).visibleBounds
        val density = context.resources.displayMetrics.density
        val padH = (prefsBefore.home.desktopPaddingH * density).toInt()
        val padV = (prefsBefore.home.desktopPaddingV * density).toInt()
        val cellW = (pager.width() - padH * 2) / cols.toFloat()
        val cellH = (pager.height() - padV * 2) / rows.toFloat()
        fun onScreen(cellX: Float, cellY: Float) =
            Point((pager.left + padH + cellX * cellW).toInt(), (pager.top + padV + cellY * cellH).toInt())
        val expected = cellOf(icon).let { (cellX, cellY) -> onScreen(cellX + HALF, cellY + HALF) }
        val actual = view.visibleCenter
        assumeTrue(
            "the page's cells aren't where this test works them out to be",
            abs(actual.x - expected.x) < cellW / 2 && abs(actual.y - expected.y) < cellH / 2
        )

        view.drag(onScreen(free!!.first + HALF, free.second + HALF), DRAG_SPEED)

        val moved = awaitItem(icon.id) { it.page == page && sitsOn(it, free.first, free.second) }
        assertNotNull("the icon didn't land on the free cell ${free.first},${free.second}", moved)
        assertEquals(ContainerType.WORKSPACE, moved!!.container)
    }

    @Test
    fun savingMembersReturnsToTheUpdatedFolder() {
        assumeFalse(prefsBefore.home.desktopLocked)
        val cols = prefsBefore.home.gridCols
        val rows = prefsBefore.home.gridRows
        val page = modelBefore.defaultPage
        val free = WorkspaceGeometry.findFreeCell(modelBefore, page, 1, 1, cols, rows)
        assumeNotNull("no free cell for the folder", free)
        // From the catalog: a new emulator's home screen has too few icons.
        val apps = graph.catalog.listLaunchableApps()
        assertTrue("need two folder members and a third app to select", apps.size >= 3)
        val name = "Test checklist"
        runBlocking {
            graph.preferences.set(Pref.folderShowName, true)
            graph.repository.addFolderToWorkspace(
                DrawerGroup(name, emptySet()), apps.take(2).map { FolderCopy.App(it) },
                page, free!!.first, free.second, cols, rows
            )
        }
        val folder = runBlocking { graph.repository.modelFlow.first() }.items.single { it.label == name }
        // Rendering the member icons can replace the first folder view.
        val folderIcon = By.descContains(name)
        assertTrue("the folder didn't appear", device.wait(Until.hasObject(folderIcon), WAIT_MS))
        device.waitForIdle()
        device.findObject(folderIcon).click()
        device.wait(Until.findObject(By.res(appId, "folderEditButton")), WAIT_MS).click()
        device.wait(Until.findObject(By.text(context.getString(R.string.select_apps))), WAIT_MS).click()
        device.wait(Until.findObject(By.clazz(android.widget.CheckedTextView::class.java).checked(false)), WAIT_MS)
            .click()
        // By id: its text counts the picks too (tray_save).
        device.findObject(By.res(appId, "appTraySave")).click()
        assertTrue("the card did not reopen", shows("folderGrid"))
        val after = runBlocking { graph.repository.modelFlow.first() }
        assertEquals(3, after.items.count { it.folderId == folder.id })
        device.pressBack()
    }

    @Test
    fun movingAWidgetKeepsResizeActionsAndItsSize() {
        assumeFalse(prefsBefore.home.desktopLocked)
        val cols = prefsBefore.home.gridCols
        val rows = prefsBefore.home.gridRows
        val page = modelBefore.defaultPage
        val free = WorkspaceGeometry.findFreeCell(modelBefore, page, 2, 2, cols, rows)
        assumeNotNull(free)
        val label = "Test widget"
        // An unbound widget uses the launcher's placeholder. No host id is allocated.
        val model = runBlocking {
            graph.repository.addWidget(
                page, free!!.first, free.second, cols, rows, AppWidgetManager.INVALID_APPWIDGET_ID,
                "test.invalid/.Widget", label, 2, 2
            )
            graph.repository.modelFlow.first()
        }
        val widget = model.items.single { it.label == label }
        val spot = PlacementSpots.page(model, widget, page, cols, rows)
            .filterIsInstance<PlacementSpots.Cell>().firstOrNull { !PlacementSpots.isWhere(it, widget) }
        assumeNotNull(spot)
        assertTrue(device.wait(Until.hasObject(By.text(label)), WAIT_MS))
        val node = checkNotNull(findNode(instrumentation.uiAutomation.rootInActiveWindow) { it.text == label })
        val actions = node.actionList.map { it.id }
        assertTrue(R.id.a11y_narrower in actions && R.id.a11y_shorter in actions && R.id.a11y_remove in actions)
        assertFalse(R.id.a11y_move_right in actions)
        assertTrue(node.performAction(R.id.a11y_move_item))
        val said = context.getString(R.string.a11y_spot_cell, spot!!.row, spot.column)
        device.wait(Until.findObject(By.desc(said)), WAIT_MS)
        val target = checkNotNull(findNode(instrumentation.uiAutomation.rootInActiveWindow) {
            it.contentDescription == said
        })
        assertTrue(target.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        val moved = checkNotNull(awaitItem(widget.id) { sitsOn(it, spot.cellX, spot.cellY) })
        assertEquals(2 to 2, WorkspaceGeometry.wholeSpans(WorkspaceGeometry.itemRect(moved, cols, rows)))
    }

    private fun onLauncher(block: (LauncherActivity) -> Unit) {
        instrumentation.runOnMainSync {
            block(ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().single())
        }
    }

    @Test
    fun zoomReturnsToAVisibleDefaultPage() {
        runBlocking {
            graph.preferences.set(Pref.removeEmptyPages, false)
            graph.preferences.set(Pref.infiniteScroll, false)
            graph.preferences.set(Pref.homeReturnToDefaultPage, true)
            graph.preferences.set(Pref.disableAnimations, false)
            graph.preferences.set(Pref.scrollEffect, com.jwlei.nebula.ui.ScrollEffect.ZOOM)
            if (modelBefore.pageCount == 1) graph.repository.addPage()
        }
        device.waitForIdle()
        onLauncher { activity ->
            val pager = activity.findViewById<ViewPager2>(R.id.workspacePager)
            pager.setCurrentItem(if (modelBefore.defaultPage == 0) 1 else 0, false)
        }
        device.waitForIdle()
        context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertTrue(device.wait(Until.hasObject(By.pkg("com.android.settings")), WAIT_MS))
        device.waitForIdle()
        context.startActivity(Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertTrue(shows("workspacePager"))
        device.waitForIdle()
        onLauncher { activity ->
            val pager = activity.findViewById<ViewPager2>(R.id.workspacePager)
            assertEquals(modelBefore.defaultPage, pager.currentItem)
            val list = pager.getChildAt(0) as androidx.recyclerview.widget.RecyclerView
            val page = checkNotNull(list.layoutManager?.findViewByPosition(pager.currentItem))
            assertEquals(1f, page.alpha, 0.01f)
            assertEquals(1f, page.scaleX, 0.01f)
        }
    }

    // Nebula: with Close after launching off a drawer stays open behind an app
    // for Back, but Home closes it, whatever Remember position says (#673).
    @Test
    fun homeFromAnAppClosesTheDrawerThatBackComesBackTo() {
        for (remember in listOf(true, false)) {
            runBlocking {
                graph.preferences.set(Pref.drawerAutoClose, false)
                graph.preferences.set(Pref.drawerRememberPosition, remember)
                graph.preferences.set(Pref.drawerAutoKeyboard, false)
            }
            device.waitForIdle()
            context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
            assertTrue(shows("drawerSheet"))
            openAnotherApp()
            device.pressBack()
            assertTrue("Back lost the drawer, remember $remember", shows("drawerSheet"))
            openAnotherApp()
            goHome()
            assertTrue(shows("workspacePager"))
            device.waitForIdle()
            assertFalse("Home kept the drawer, remember $remember", device.hasObject(By.res(appId, "drawerSheet")))
        }
    }

    // Nebula: with a folder's Close after launching off, Home from the app
    // opened in it comes back to the open folder; the next Home closes it.
    @Test
    fun homeFromAnAppComesBackToTheFolderItWasOpenedFrom() {
        assumeFalse(prefsBefore.home.desktopLocked)
        val cols = prefsBefore.home.gridCols
        val rows = prefsBefore.home.gridRows
        val page = modelBefore.defaultPage
        val free = WorkspaceGeometry.findFreeCell(modelBefore, page, 1, 1, cols, rows)
        assumeNotNull("no free cell for the folder", free)
        val apps = graph.catalog.listLaunchableApps()
        val settings = apps.first { it.packageName == "com.android.settings" }
        val name = "Test stays open"
        runBlocking {
            graph.preferences.set(Pref.folderCloseOnLaunch, false)
            graph.preferences.set(Pref.folderLabels, true)
            graph.repository.addFolderToWorkspace(
                DrawerGroup(name, emptySet()),
                listOf(settings, apps.first { it != settings }).map { FolderCopy.App(it) },
                page, free!!.first, free.second, cols, rows
            )
        }
        assertTrue("the folder didn't appear", device.wait(Until.hasObject(By.descContains(name)), WAIT_MS))
        device.waitForIdle()
        device.findObject(By.descContains(name)).click()
        assertTrue("the folder didn't open", shows("folderGrid"))
        device.findObject(By.res(appId, "folderGrid")).findObject(By.text(settings.label)).click()
        assertTrue(device.wait(Until.hasObject(By.pkg("com.android.settings")), WAIT_MS))
        device.waitForIdle()
        goHome()
        assertTrue("Home closed the folder", shows("folderGrid"))
        device.waitForIdle()
        // Past the moment in which a home intent still counts for the return.
        Thread.sleep(BehindLaunch.SETTLE_MS * 2)
        goHome()
        assertTrue(
            "Home on the launcher kept the folder",
            device.wait(Until.gone(By.res(appId, "folderGrid")), WAIT_MS)
        )
    }

    private fun goHome() = context.startActivity(
        Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    private fun openAnotherApp() {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        assertTrue(device.wait(Until.hasObject(By.pkg("com.android.settings")), WAIT_MS))
        device.waitForIdle()
    }

    @Test
    fun rememberingDrawerPositionRestoresTheRowAfterATabSwitch() {
        runBlocking {
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.VERTICAL_GRID)
            graph.preferences.set(Pref.drawerColumns, 2)
            graph.preferences.set(Pref.drawerRows, 3)
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            graph.preferences.set(Pref.drawerRememberPosition, true)
            graph.preferences.updateDrawerExtras {
                it.copy(drawerRememberScroll = true, drawerRememberEveryTab = true)
            }
            graph.preferences.set(Pref.drawerTabBar, com.jwlei.nebula.ui.DrawerTabBar.TOP)
            graph.preferences.set(Pref.drawerHideAllTab, false)
            graph.preferences.set(Pref.drawerDefaultTab, "")
            graph.preferences.set(Pref.drawerGroups, setOf(DrawerGroup("Other", emptySet()).encode()))
        }
        device.waitForIdle()
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        assertTrue(shows("drawerRecycler"))
        device.waitForIdle()
        lateinit var list: androidx.recyclerview.widget.RecyclerView
        lateinit var tabs: com.google.android.material.tabs.TabLayout
        onLauncher {
            list = it.findViewById(R.id.drawerRecycler)
            tabs = it.findViewById(R.id.drawerTabs)
            assertEquals(2, (list.layoutManager as androidx.recyclerview.widget.GridLayoutManager).spanCount)
            list.scrollBy(0, list.height)
        }
        device.waitForIdle()
        // The scrollbar estimates unmeasured rows (including the header).
        // Compare the actual first visible tile and its position on screen.
        fun anchor(): Pair<Int, Int> {
            val layout = list.layoutManager as androidx.recyclerview.widget.GridLayoutManager
            val position = layout.findFirstVisibleItemPosition()
            return position to checkNotNull(layout.findViewByPosition(position)).top
        }
        lateinit var before: Pair<Int, Int>
        onLauncher {
            before = anchor()
            assertTrue(before.first > 0)
            checkNotNull(tabs.getTabAt(1)).select()
        }
        device.waitForIdle()
        onLauncher { checkNotNull(tabs.getTabAt(0)).select() }
        device.waitForIdle()
        onLauncher { assertEquals(before, anchor()) }
        device.pressBack()
    }

    @Test
    fun pagedDrawerCrossesTabsAtPageBoundaries() {
        val members = graph.catalog.listLaunchableApps().filterNot { it.work || it.privateSpace }
            .take(8).map { "${it.userSerial}/${it.packageName}/${it.className}" }.toSet()
        runBlocking {
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.PAGED_GRID)
            graph.preferences.set(Pref.drawerColumns, 2)
            graph.preferences.set(Pref.drawerRows, 2)
            graph.preferences.set(Pref.drawerInfiniteScroll, false)
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            graph.preferences.set(Pref.drawerRememberPosition, false)
            graph.preferences.set(Pref.drawerTabBar, com.jwlei.nebula.ui.DrawerTabBar.TOP)
            graph.preferences.set(Pref.drawerHideAllTab, false)
            graph.preferences.set(Pref.drawerDefaultTab, "")
            graph.preferences.updateDrawerExtras { it.copy(drawerPagesSwipeTabs = true) }
            graph.preferences.set(Pref.drawerTabsLoop, false)
            graph.preferences.set(Pref.drawerGroups, setOf(DrawerGroup("Other", members, keepInMain = true).encode()))
        }
        device.waitForIdle()
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        assertTrue(shows("drawerPager"))
        device.waitForIdle()
        lateinit var pager: ViewPager2
        lateinit var tabs: com.google.android.material.tabs.TabLayout
        var last = 0
        onLauncher {
            pager = it.findViewById(R.id.drawerPager)
            tabs = it.findViewById(R.id.drawerTabs)
            last = checkNotNull(pager.adapter).itemCount - 1
            assertTrue(last > 0)
            pager.setCurrentItem(last, false)
        }
        device.waitForIdle()
        val area = checkNotNull(device.findObject(By.res(appId, "drawerPager"))).visibleBounds
        val quarter = area.width() / 4
        val dx = if (pager.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL) -quarter else quarter
        fun swipe(distance: Int) {
            device.swipe(area.centerX() + distance, area.centerY(), area.centerX() - distance, area.centerY(), 22)
            // The next tab's page slides the rest of the way in first.
            Thread.sleep(3 * SETTLE_MS)
            device.waitForIdle()
        }
        swipe(dx)
        onLauncher {
            assertEquals(1, tabs.selectedTabPosition)
            assertEquals(0, pager.currentItem)
        }
        swipe(-dx)
        onLauncher {
            assertEquals(0, tabs.selectedTabPosition)
            assertEquals(last, pager.currentItem)
        }
        device.pressBack()
    }

    @Test
    fun pageTurnsUseShortPaneTitlesAndLeaveTheWindowTitleAlone() {
        runBlocking {
            graph.preferences.set(Pref.removeEmptyPages, false)
            graph.preferences.set(Pref.infiniteScroll, false)
            graph.preferences.set(Pref.drawerStyle, DrawerStyle.PAGED_GRID)
            graph.preferences.set(Pref.drawerInfiniteScroll, false)
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            // A new emulator's few apps fit on one page of the usual grid.
            graph.preferences.set(Pref.drawerColumns, 4)
            graph.preferences.set(Pref.drawerRows, 3)
            if (modelBefore.pageCount == 1) graph.repository.addPage()
        }
        device.waitForIdle()
        fun turn(pagerId: Int, paneId: Int) {
            instrumentation.runOnMainSync {
                val activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<LauncherActivity>().single()
                val pager = activity.findViewById<ViewPager2>(pagerId)
                val count = checkNotNull(pager.adapter).itemCount
                assertTrue("${context.resources.getResourceEntryName(pagerId)} needs two pages, got $count", count > 1)
                val title = activity.title
                val target = if (pager.currentItem == 0) 1 else 0
                pager.setCurrentItem(target, false)
                val pane = activity.findViewById<android.view.View>(paneId)
                assertEquals(activity.getString(R.string.page_desc, target + 1, count), pane.accessibilityPaneTitle)
                assertEquals(title, activity.title)
            }
        }
        turn(R.id.workspacePager, R.id.workspacePager)
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_DRAWER)))
        assertTrue(shows("drawerPager"))
        device.waitForIdle()
        turn(R.id.drawerPager, R.id.drawerSheet)
        device.pressBack()
    }

    @Test
    fun feedAndHomeReturnNameTheirPanes() {
        runBlocking { graph.preferences.set(Pref.feedEnabled, true) }
        device.waitForIdle()
        context.startActivity(ExternalActions.intentFor(context, GestureBinding(GestureAction.OPEN_FEED)))
        assertTrue(shows("feedPane"))
        device.waitForIdle()
        val feed = findNode(instrumentation.uiAutomation.rootInActiveWindow) {
            it.paneTitle == context.getString(R.string.settings_section_feed)
        }
        assertNotNull(feed)
        device.pressBack()
        device.waitForIdle()
        val home = findNode(instrumentation.uiAutomation.rootInActiveWindow) {
            it.paneTitle == context.getString(
                R.string.home_page_pane_title, modelBefore.defaultPage + 1, modelBefore.pageCount
            )
        }
        assertNotNull(home)
    }

    @Test
    fun aScreenReaderMovesAnIconWithMoveItem() {
        assumeFalse("the desktop is locked", prefsBefore.home.desktopLocked)
        val page = modelBefore.defaultPage
        // An icon, and a free cell on its page other than its own.
        val choice = iconsOnPage(page).firstNotNullOfOrNull { icon ->
            PlacementSpots.page(modelBefore, icon, page, prefsBefore.home.gridCols, prefsBefore.home.gridRows)
                .filterIsInstance<PlacementSpots.Cell>()
                .firstOrNull { it.cellX != icon.cellX || it.cellY != icon.cellY }
                ?.let { icon to it }
        }
        assumeNotNull("no icon on the main page has a free cell to go to", choice)
        val (icon, spot) = choice!!

        // The way a screen reader reaches it: the icon's Move item, then the
        // spot that says the cell, double tapped.
        val node = findNode(instrumentation.uiAutomation.rootInActiveWindow) { it.contentDescription == icon.label }
        assertNotNull("the icon has no accessibility node", node)
        val moveItem = context.getString(R.string.a11y_move_item)
        val action = node!!.actionList.firstOrNull { it.label == moveItem }
        assertNotNull("the icon doesn't offer \"$moveItem\"", action)
        assertTrue("Move item wasn't taken", node.performAction(action!!.id))

        val said = context.getString(R.string.a11y_spot_cell, spot.row, spot.column)
        var target: android.view.accessibility.AccessibilityNodeInfo? = null
        val deadline = android.os.SystemClock.uptimeMillis() + WAIT_MS
        while (target == null && android.os.SystemClock.uptimeMillis() < deadline) {
            target = findNode(instrumentation.uiAutomation.rootInActiveWindow) { it.contentDescription == said }
            if (target == null) Thread.sleep(POLL_MS)
        }
        assertNotNull("no spot says \"$said\"", target)
        val click = android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK
        assertTrue("the spot wasn't taken", target!!.performAction(click))

        val moved = awaitItem(icon.id) { sitsOn(it, spot.cellX, spot.cellY) }
        assertNotNull("the icon didn't move to ${spot.cellX},${spot.cellY}", moved)
    }

    // A home gesture as settings has it is an action on the page, named for
    // the gesture and what it runs: TalkBack keeps the swipe for itself.
    @Test
    fun aHomeGestureIsAnActionOnThePage() {
        runBlocking { graph.preferences.set(Pref.gestureBindings, setOf("SWIPE_DOWN:EXPAND_NOTIFICATIONS")) }
        val spoken = context.getString(
            R.string.a11y_named,
            context.getString(R.string.gesture_swipe_down),
            context.getString(R.string.action_open_notifications)
        )
        val page = awaitNode { node -> node.actionList.any { it.label == spoken } }
        assertNotNull("no page offers \"$spoken\"", page)
    }

    // The long-press menu is a pane of its own, named after its icon ("Chrome
    // options"), so a screen reader says it opened.
    @Test
    fun theLongPressMenuIsNamed() {
        assumeFalse("the desktop is locked", prefsBefore.home.desktopLocked)
        val icon = iconsOnPage(modelBefore.defaultPage).firstOrNull()
        assumeNotNull("no icon on the main page", icon)
        val node = findNode(instrumentation.uiAutomation.rootInActiveWindow) { it.contentDescription == icon?.label }
        assertNotNull("the icon has no accessibility node", node)
        assertTrue("no long press", node!!.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK))
        val title = context.getString(R.string.popup_menu_title, icon!!.label)
        val menu = awaitNode { it.paneTitle?.toString() == title }
        device.pressBack()
        assertNotNull("no pane called \"$title\"", menu)
    }

    // An app in an open folder moves a place on by its action, as a drag in
    // the card would move it.
    @Test
    fun aFolderAppMovesByItsScreenReaderAction() {
        assumeFalse("the desktop is locked", prefsBefore.home.desktopLocked)
        // A folder of two of its own in a free cell of the main page; the
        // layout goes back as it was after (putTheLayoutBack).
        val page = modelBefore.defaultPage
        val free = WorkspaceGeometry.findFreeCell(
            modelBefore, page, 1, 1, prefsBefore.home.gridCols, prefsBefore.home.gridRows
        )
        assumeNotNull("no free cell on the main page", free)
        val folder = LauncherItem(
            id = "a11y-folder-fixture", itemType = ItemType.FOLDER, label = "Reader folder",
            page = page, cellX = free!!.first, cellY = free.second
        )
        val members = listOf("Alpha", "Beta").mapIndexed { rank, name ->
            LauncherItem(
                id = "a11y-member-$rank", itemType = ItemType.SHORTCUT, label = "$name fixture",
                intentUri = "https://example.com/$rank", container = ContainerType.FOLDER,
                folderId = folder.id, rank = rank
            )
        }
        runBlocking {
            val raw = Json.encodeToString(
                BackupPayload(1, 0L, modelBefore.copy(items = modelBefore.items + folder + members), prefsBefore)
            )
            graph.repository.importBackup(raw, { _, _ -> true }, { _, _ -> true })
        }
        assertTrue("the folder didn't show", device.wait(Until.hasObject(By.descContains(folder.label)), WAIT_MS))
        device.waitForIdle()
        val first = members.first()
        val icon = findNode(instrumentation.uiAutomation.rootInActiveWindow) {
            it.contentDescription?.contains(folder.label) == true && it.isClickable
        }
        assertNotNull("the folder has no accessibility node", icon)
        assertTrue("the folder didn't open", icon!!.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        val later = context.getString(R.string.a11y_move_later)
        val member = awaitNode { node ->
            node.contentDescription?.startsWith(first.label) == true && node.actionList.any { it.label == later }
        }
        assertNotNull("${first.label} doesn't offer \"$later\"", member)
        assertTrue("the action wasn't taken", member!!.performAction(member.actionList.first { it.label == later }.id))
        val moved = runBlocking {
            repeat(POLLS) {
                val order = FolderCardFollow.homeMembers(graph.repository.modelFlow.first().items, folder.id)
                if (order?.getOrNull(1)?.id == first.id) return@runBlocking order
                delay(POLL_MS)
            }
            null
        }
        device.pressBack()
        assertNotNull("${first.label} isn't second in the folder", moved)
    }

    // An app in the drawer moves a place on by its action: the drawer's own
    // order then holds, as after a drag.
    // Dark mode, a text size or a language change builds the home screen anew,
    // with whatever is open on it: a name just typed was gone with the card.
    @Test
    fun aFolderNameBeingTypedOutlivesARebuiltHomeScreen() {
        assumeFalse("the desktop is locked", prefsBefore.home.desktopLocked)
        assumeTrue("folders show no name", prefsBefore.folders.folderShowName)
        val page = modelBefore.defaultPage
        val free = WorkspaceGeometry.findFreeCell(
            modelBefore, page, 1, 1, prefsBefore.home.gridCols, prefsBefore.home.gridRows
        )
        assumeNotNull("no free cell on the main page", free)
        val folder = LauncherItem(
            id = "rename-folder-fixture", itemType = ItemType.FOLDER, label = "Fixture before",
            page = page, cellX = free!!.first, cellY = free.second
        )
        val member = LauncherItem(
            id = "rename-folder-member", itemType = ItemType.SHORTCUT, label = "Member",
            intentUri = "https://example.com", container = ContainerType.FOLDER, folderId = folder.id
        )
        runBlocking {
            val raw = Json.encodeToString(
                BackupPayload(1, 0L, modelBefore.copy(items = modelBefore.items + folder + member), prefsBefore)
            )
            graph.repository.importBackup(raw, { _, _ -> true }, { _, _ -> true })
        }
        val icon = device.wait(Until.findObject(By.descContains(folder.label)), WAIT_MS)
        assertNotNull("the folder isn't on the page", icon)
        icon.click()
        val title = device.wait(Until.findObject(By.res(appId, "folderTitle")), WAIT_MS)
        assertNotNull("the folder didn't open", title)
        title.text = "After"

        onLauncher { it.recreate() }

        assertNotNull("the typed name was lost", awaitItem(folder.id) { it.label == "After" })
    }

    @Test
    fun aDrawerAppMovesByItsScreenReaderAction() = movesByItsAction(DrawerStyle.VERTICAL_GRID)

    @Test
    fun anAppOnADrawerPageMovesByItsScreenReaderAction() = movesByItsAction(DrawerStyle.PAGED_GRID)

    // Set rather than asked for: skipped for a lock another test left on, these
    // once went unrun on every CI run.
    private fun unlockDrawer() = runBlocking {
        graph.preferences.updateDrawerExtras { it.copy(locked = false, dragOrder = true) }
    }

    private fun movesByItsAction(style: DrawerStyle) {
        unlockDrawer()
        runBlocking { graph.preferences.set(Pref.drawerStyle, style) }
        openDrawer()
        val later = context.getString(R.string.a11y_move_later)
        val app = awaitNode { node -> node.actionList.any { it.label == later } }
        assertNotNull("no app in the drawer offers \"$later\"", app)
        assertTrue("the action wasn't taken", app!!.performAction(app.actionList.first { it.label == later }.id))
        val custom = awaitOwnOrder()
        device.pressBack()
        assertNotNull("the drawer's own order wasn't stored", custom)
    }

    private fun awaitOwnOrder(): LauncherPrefs? = runBlocking {
        var prefs = graph.preferences.snapshot()
        repeat(POLLS) {
            if (
                prefs.drawer.drawerSort == DrawerSort.CUSTOM &&
                prefs.drawer.drawerExtras != prefsBefore.drawer.drawerExtras
            ) return@runBlocking prefs
            delay(POLL_MS)
            prefs = graph.preferences.snapshot()
        }
        null
    }

    private fun openDrawer() {
        val open = context.getString(R.string.action_open_drawer)
        val page = awaitNode { node -> node.actionList.any { it.label == open } }
        assertNotNull("no page offers \"$open\"", page)
        assertTrue("the drawer didn't open", page!!.performAction(page.actionList.first { it.label == open }.id))
        assertTrue("the drawer didn't show", shows("drawerSheet"))
        device.waitForIdle()
        Thread.sleep(SETTLE_MS)
    }

    // What holds the apps on screen: the drawer's list, or the page in view.
    private fun drawerRows(style: DrawerStyle): UiObject2 {
        if (style != DrawerStyle.PAGED_GRID) return device.findObject(By.res(appId, "drawerRecycler"))
        val pager = device.findObject(By.res(appId, "drawerPager"))
        return pager.children.first().children.maxBy { it.visibleBounds.width() }
    }

    // Apps, not drawer folders: only an app goes to a tab (the checks'
    // emulator lists a folder first, and a folder held there went home).
    // Nor the line under the recent apps, which has no name to read out.
    private fun appsIn(rows: UiObject2): List<UiObject2> {
        val folder = context.getString(R.string.folder_named_desc, "")
        return rows.children.filter { row ->
            row.visibleBounds.height() > 0 && row.childCount > 0 && row.contentDescription?.contains(folder) == false
        }
    }

    // An app dragged past another in the drawer takes its place there, in the
    // list and on a page alike (#33: from a page, any drag went home).
    @Test
    fun aDrawerAppDragsToAnotherPlace() = dragsToAnotherPlace(DrawerStyle.VERTICAL_GRID)

    @Test
    fun anAppOnADrawerPageDragsToAnotherPlace() = dragsToAnotherPlace(DrawerStyle.PAGED_GRID)

    private fun dragsToAnotherPlace(style: DrawerStyle) {
        unlockDrawer()
        runBlocking {
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            graph.preferences.set(Pref.drawerRows, 0)
            graph.preferences.set(Pref.drawerStyle, style)
        }
        openDrawer()
        val apps = appsIn(drawerRows(style))
        assumeTrue("too few apps in the drawer to move one", apps.size > 2)
        val from = apps[0].visibleCenter
        // Off its middle, where a hold makes a folder.
        val to = apps[2].visibleBounds.let { Point(it.centerX() + it.width() / 3, it.centerY()) }
        val down = SystemClock.uptimeMillis()
        touch(MotionEvent.ACTION_DOWN, from, down)
        Thread.sleep(ViewConfiguration.getLongPressTimeout() + SETTLE_MS)
        glide(from, to, down)
        Thread.sleep(SETTLE_MS)
        val drawer = device.hasObject(By.res(appId, "drawerSheet"))
        touch(MotionEvent.ACTION_UP, to, down)
        val custom = awaitOwnOrder()
        device.pressBack()
        assertTrue("the drag left the drawer", drawer)
        assertNotNull("the order the drag made wasn't stored", custom)
    }

    // Locked, nothing moves in the drawer, and the way home is the same hold at
    // its top: a move alone took the app out.
    @Test
    fun anAppInALockedDrawerGoesHomeOnlyFromTheTop() = lockedDragsHome(DrawerStyle.VERTICAL_GRID)

    @Test
    fun anAppOnALockedDrawersPageGoesHomeOnlyFromTheTop() = lockedDragsHome(DrawerStyle.PAGED_GRID)

    private fun lockedDragsHome(style: DrawerStyle) {
        runBlocking {
            graph.preferences.updateDrawerExtras { it.copy(locked = true) }
            graph.preferences.set(Pref.desktopLocked, false)
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            graph.preferences.set(Pref.drawerStyle, style)
        }
        val stored = runBlocking { graph.preferences.snapshot() }.drawer
        openDrawer()
        val rows = drawerRows(style)
        val app = appsIn(rows).firstOrNull()
        assumeNotNull("no app in the drawer to hold", app)
        val from = app!!.visibleCenter
        val middle = rows.visibleCenter
        val top = Point(middle.x, 1)
        val drawer = By.res(appId, "drawerSheet")
        val down = SystemClock.uptimeMillis()
        touch(MotionEvent.ACTION_DOWN, from, down)
        Thread.sleep(ViewConfiguration.getLongPressTimeout() + SETTLE_MS)
        glide(from, middle, down)
        Thread.sleep(HomeDropMark.HOLD_MS * 2)
        val stayed = device.hasObject(drawer)
        glide(middle, top, down)
        var left = false
        var step = 0
        val until = SystemClock.uptimeMillis() + WAIT_MS
        while (!left && SystemClock.uptimeMillis() < until) {
            touch(MotionEvent.ACTION_MOVE, Point(top.x + step++ % 2, top.y), down)
            Thread.sleep(STEP_MS)
            left = !device.hasObject(drawer)
        }
        // Called off: where it would land is the home screen's own test.
        touch(MotionEvent.ACTION_CANCEL, top, down)
        assertTrue("a move alone left the drawer", stayed)
        assertTrue("held at the top, it didn't leave", left)
        assertEquals("the drawer changed", stored, runBlocking { graph.preferences.snapshot() }.drawer)
    }

    // An app held in the drawer over another tab, as long as it is held
    // over the home plate, goes to that tab; let go there, it is in it.
    @Test
    fun aDrawerAppHeldOverATabMovesThere() = movesToATab(DrawerStyle.VERTICAL_GRID)

    @Test
    fun anAppOnADrawerPageHeldOverATabMovesThere() = movesToATab(DrawerStyle.PAGED_GRID)

    private fun movesToATab(style: DrawerStyle) {
        unlockDrawer()
        val tab = DrawerGroup("Tab fixture", emptySet(), type = DrawerGroupType.TAB, keepInMain = true, id = "tab-fixture")
        runBlocking {
            // No keyboard coming up with the drawer in the middle of the drag.
            graph.preferences.set(Pref.drawerAutoKeyboard, false)
            graph.preferences.set(Pref.drawerTabBar, DrawerTabBar.TOP)
            graph.preferences.set(Pref.drawerStyle, style)
            // The tab last: once it shows, the drawer has taken in all
            // four, and builds its tabs no more under the finger.
            graph.preferences.set(Pref.drawerGroups, prefsBefore.drawer.drawerGroups + tab.encode())
        }
        openDrawer()
        assertTrue("the fixture's tab didn't show", device.wait(Until.hasObject(By.text(tab.name)), WAIT_MS))
        device.waitForIdle()
        Thread.sleep(SETTLE_MS)
        val list = drawerRows(style)
        val app = appsIn(list).firstOrNull()
        assumeNotNull("no app in the drawer to hold", app)
        val held = "${app!!.contentDescription ?: app.text} (${app.className}) of ${list.childCount}"
        val from = app.visibleCenter
        val to = device.findObject(By.text(tab.name)).visibleCenter
        // The list's middle, read now: the tab it shows changes under the drag.
        val middle = list.visibleCenter
        val down = SystemClock.uptimeMillis()
        touch(MotionEvent.ACTION_DOWN, from, down)
        Thread.sleep(ViewConfiguration.getLongPressTimeout() + SETTLE_MS)
        glide(from, to, down)
        // Held over the tab, moved a little as a finger is, until the tab
        // shows: past the hold on a quick device, longer on a slow one.
        var shown = false
        var step = 0
        val until = SystemClock.uptimeMillis() + WAIT_MS
        while (!shown && SystemClock.uptimeMillis() < until) {
            touch(MotionEvent.ACTION_MOVE, Point(to.x + step++ % 2, to.y), down)
            Thread.sleep(STEP_MS)
            shown = step * STEP_MS > HomeDropMark.HOLD_MS && device.findObject(By.text(tab.name))?.isSelected == true
        }
        val drawer = device.hasObject(By.res(appId, "drawerSheet"))
        if (!shown) touch(MotionEvent.ACTION_UP, to, down)
        assertTrue("the tab held over didn't show (held: $held from $from to $to; the drawer still open: $drawer)", shown)
        glide(to, middle, down)
        Thread.sleep(SETTLE_MS)
        touch(MotionEvent.ACTION_UP, middle, down)
        val joined = runBlocking {
            repeat(POLLS) {
                val stored = graph.preferences.snapshot().drawer.drawerGroups.mapNotNull(DrawerGroup::decode)
                    .firstOrNull { it.id == tab.id }
                if (stored?.members?.isNotEmpty() == true) return@runBlocking stored
                delay(POLL_MS)
            }
            null
        }
        device.pressBack()
        assertNotNull("the app didn't go into the tab it was held over", joined)
    }

    private fun touch(action: Int, at: Point, downTime: Long) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, at.x.toFloat(), at.y.toFloat(), 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        instrumentation.uiAutomation.injectInputEvent(event, true)
        event.recycle()
    }

    // By the clock, not by a count of steps: a slow emulator takes a
    // fifth of a second over each event, and a glide of twenty of them
    // dwelt on the home plate on its way past, which took the app home.
    private fun glide(from: Point, to: Point, downTime: Long) {
        val began = SystemClock.uptimeMillis()
        do {
            val done = ((SystemClock.uptimeMillis() - began).toFloat() / GLIDE_MS).coerceAtMost(1f)
            val x = from.x + ((to.x - from.x) * done).toInt()
            val y = from.y + ((to.y - from.y) * done).toInt()
            touch(MotionEvent.ACTION_MOVE, Point(x, y), downTime)
            Thread.sleep(STEP_MS / 4)
        } while (done < 1f)
    }

    @Test
    fun importPreviewWritesNothingAndDropsMissingAppsAndEmptyFolders() = runBlocking {
        // No package, so nothing to find missing: it stays.
        val kept = LauncherItem(
            id = "kept-fixture", itemType = ItemType.SHORTCUT, label = "Kept", intentUri = "https://example.com"
        )
        // A folder whose only app is gone goes with it.
        val folder = LauncherItem(id = "folder-fixture", itemType = ItemType.FOLDER, label = "Folder", cellX = 1)
        val missing = LauncherItem(
            id = "missing-fixture", itemType = ItemType.APP, packageName = "fixture.missing.app",
            className = "fixture.missing.app.Main", label = "Missing app",
            container = ContainerType.FOLDER, folderId = folder.id
        )
        // As another launcher's folder of only folders arrives.
        val emptyFolder = LauncherItem(
            id = "empty-folder-fixture", itemType = ItemType.FOLDER, label = "Empty", cellX = 2
        )
        val raw = Json.encodeToString(
            BackupPayload(1, 0L, LauncherModel(items = listOf(kept, folder, missing, emptyFolder)), prefsBefore)
        )
        val installed = { pkg: String, _: Long -> pkg != missing.packageName }
        val files = graph.repository.autoBackups()
        val preview = graph.repository.importBackup(raw, installed, { _, _ -> false }, preview = true)
        assertEquals(1, preview.restored)
        assertEquals(1, preview.droppedMissingApps)
        assertEquals(listOf(missing.packageName), preview.droppedApps.map { it.packageName })
        assertEquals(modelBefore, graph.repository.modelFlow.first())
        assertEquals(files, graph.repository.autoBackups())

        val applied = graph.repository.importBackup(raw, installed, { _, _ -> false })
        assertEquals(preview, applied)
        assertEquals(listOf(kept.id), graph.repository.modelFlow.first().items.map { it.id })
    }

    // Nebula: the preview is shown before the lock is asked for. One private
    // in the backup, and one private only on this phone, since the backup.
    @Test
    fun aMissingPrivateAppIsCountedAndNotNamed() = runBlocking {
        val key = "0/fixture.missing.app/fixture.missing.app.Main"
        val open = prefsBefore.withPrivacy { copy(lockedApps = emptySet(), hiddenApps = emptySet()) }
        val missing = LauncherItem(
            id = "missing-fixture", itemType = ItemType.APP, packageName = "fixture.missing.app",
            className = "fixture.missing.app.Main", label = "Fixture bank"
        )
        suspend fun preview(prefs: LauncherPrefs) = graph.repository.importBackup(
            Json.encodeToString(BackupPayload(1, 0L, LauncherModel(items = listOf(missing)), prefs)),
            { pkg, _ -> pkg != missing.packageName }, { _, _ -> false }, preview = true
        )
        fun told(result: LauncherRepository.ImportResult) = result.summary(context.resources, preview = true)

        val named = preview(open)
        assertEquals(missing.label, named.droppedApps.single().name)
        assertTrue(told(named), missing.label in told(named))

        val inBackup = preview(open.withPrivacy { copy(lockedApps = setOf(key)) })
        assertEquals(null, inBackup.droppedApps.single().name)
        assertFalse(told(inBackup), missing.label in told(inBackup))

        graph.preferences.set(Pref.lockedApps, setOf(key))
        val onPhone = preview(open)
        assertEquals(null, onPhone.droppedApps.single().name)
        assertFalse(told(onPhone), missing.label in told(onPhone))
    }

    // Nebula: another launcher's layout, whose widgets are found missing on
    // their own (LayoutConverter): still one app, and as private.
    @Test
    fun anImportsMissingPrivateAppIsCountedOnceAndNotNamed() = runBlocking {
        val icon = ForeignItem(
            1, ForeignKind.APP, ForeignPlace.DESKTOP, title = "Fixture bank",
            intent = IntentText.parse("#Intent;component=fixture.missing.app/.Main;end")
        )
        val widget = ForeignItem(
            2, ForeignKind.WIDGET, ForeignPlace.DESKTOP, y = 1f, title = "Fixture balance",
            widgetProvider = "fixture.missing.app/fixture.missing.app.Widget"
        )
        val result = graph.repository.importLayout(
            PickedLayout(
                ForeignLayout(listOf(icon, widget), ForeignGrid()),
                ImportPick(home = true, tabs = false, names = false, folders = emptySet())
            ),
            prefsBefore.withPrivacy { copy(lockedApps = setOf("0/fixture.missing.app/fixture.missing.app.Main")) },
            LayoutConverter.Phone(
                widgetName = { _, _ -> null }, installed = { pkg, _ -> pkg != "fixture.missing.app" }
            ),
            { _, _ -> false },
            preview = true
        )
        assertEquals(null, result.droppedApps.single().name)
        assertFalse("Fixture" in result.summary(context.resources, preview = true))
    }

    @Test
    fun aBackupRestoresTheLayoutAndSettingsItWasTakenFrom() = runBlocking {
        // A change to each half of what a backup holds.
        graph.repository.setAppOverride(PROBE_APP) { it.copy(customLabel = "layout edit test") }
        graph.preferences.set(Pref.dockLabels, !prefsBefore.dock.dockLabels)
        assertNotEquals(modelBefore, graph.repository.modelFlow.first())
        assertNotEquals(prefsBefore, graph.preferences.snapshot())

        // Restored the way Settings restores one: apps that are gone and
        // widgets no longer bound are judged for real.
        val manager = AppWidgetManager.getInstance(context)
        val hostIds = NebulaWidgetHost(context.applicationContext, NebulaWidgetHost.HOST_ID).appWidgetIds.toSet()
        val result = graph.repository.importBackup(
            backup,
            isInstalled = { pkg, serial -> graph.catalog.keepsPlace(pkg, serial) },
            widgetBound = { id, provider ->
                id in hostIds && provider != null &&
                    manager.getAppWidgetInfo(id)?.provider?.flattenToString() == provider
            }
        )

        val restored = graph.repository.modelFlow.first()
        assertEquals(prefsBefore, graph.preferences.snapshot())
        assertEquals(null, restored.appOverrides[PROBE_APP])
        assertEquals(restored.items.size, result.restored)
        // With no app gone and no widget unbound since, which is the usual
        // case for a phone's own layout, it comes back whole.
        if (result.droppedMissingApps == 0 && result.widgetsNeedingRebind == 0) assertEquals(modelBefore, restored)
    }

    // The icons on the page that only one view on screen is called by.
    private fun iconsOnPage(page: Int): List<LauncherItem> = modelBefore.items.filter { item ->
        item.container == ContainerType.WORKSPACE && item.page == page &&
            (item.itemType == ItemType.APP || item.itemType == ItemType.SHORTCUT) &&
            item.label.isNotBlank() && device.findObjects(By.desc(item.label)).size == 1
    }

    // The cell an icon is shown in, by its top-left corner; whole numbers
    // for one sitting on the grid.
    private fun cellOf(item: LauncherItem): Pair<Float, Float> =
        WorkspaceGeometry.itemRect(item, prefsBefore.home.gridCols, prefsBefore.home.gridRows).let { it.left to it.top }

    private fun sitsOn(item: LauncherItem, cellX: Int, cellY: Int): Boolean =
        cellOf(item).let { (x, y) -> abs(x - cellX) < NEAR && abs(y - cellY) < NEAR }

    private fun awaitItem(id: String, landed: (LauncherItem) -> Boolean): LauncherItem? = runBlocking {
        repeat(POLLS) {
            val item = graph.repository.modelFlow.first().items.firstOrNull { it.id == id }
            if (item != null && landed(item)) return@runBlocking item
            delay(POLL_MS)
        }
        null
    }

    // A node in any window on screen, the menus' and the folder's included,
    // waited for as they open.
    private fun awaitNode(matches: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        val automation = instrumentation.uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply {
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }
        repeat(POLLS) {
            instrumentation.uiAutomation.windows.forEach { window ->
                findNode(window.root, matches)?.let { return it }
            }
            Thread.sleep(POLL_MS)
        }
        return null
    }

    private fun findNode(
        root: AccessibilityNodeInfo?,
        matches: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        root ?: return null
        if (matches(root)) return root
        for (i in 0 until root.childCount) {
            findNode(root.getChild(i), matches)?.let { return it }
        }
        return null
    }

    private fun shows(viewId: String): Boolean =
        device.wait(Until.hasObject(By.res(appId, viewId)), WAIT_MS)

    private companion object {
        const val WAIT_MS = 5_000L
        const val POLL_MS = 100L
        const val POLLS = 50
        const val DRAG_SPEED = 1_500
        const val HALF = 0.5f
        const val SETTLE_MS = 300L
        const val STEP_MS = 100L
        const val GLIDE_MS = 400L

        // A free-positioned icon's cell is worked out from a fraction.
        const val NEAR = 0.05f

        // An override under a key no app has: it changes the layout document
        // without showing anywhere.
        const val PROBE_APP = "0/com.jwlei.nebula.test.probe/Probe"
    }
}
