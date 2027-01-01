package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DockGesture
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrefLeaves
import com.jwlei.nebula.data.ShortcutMenu
import com.jwlei.nebula.data.ShortcutMenus
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.data.withPrivacy
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.ScreenGrid
import com.jwlei.nebula.modes.ScreenKind
import com.jwlei.nebula.modes.ScreenSettings
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelOverride
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// What a backup's card says of the settings no row tells of: a kind for each,
// and nothing passed over because another setting has a line.
class BackupKindsTest {

    private val now = LauncherPrefs()
    private val columns = SettingItem.Slider(1, 1, 9, { it.home.gridCols }, {}, { "$it" })
    private val locked = SettingItem.Toggle(2, get = { DrawerExtras.of(it).locked }, set = {})

    private fun kinds(then: LauncherPrefs, vararg rows: SettingItem, screen: String = "") =
        BackupKind.untold(now, then, rows.toList(), screen)

    private fun extras(change: DrawerExtras.() -> DrawerExtras) = DrawerExtras.with(now, change)

    @Test
    fun theSameSettingsHaveNoneHoweverTheyAreWritten() {
        assertEquals(emptySet(), kinds(now))
        // From a build with a field this one has not, and a default written out.
        assertEquals(emptySet(), kinds(now.withDrawer {
            copy(drawerExtras = """{"folderDimIn":"HOME","locked":false}""")
        }))
        assertEquals(emptyList(), PrefLeaves.of(now, now))
    }

    @Test
    fun whatHasNoRowIsToldByItsKind() {
        val gesture = mapOf("app:0/a/a" to mapOf("SWIPE_UP" to DockGesture("a")))
        val menus = ShortcutMenus().with(0, "a", ShortcutMenu(hideNew = true)).encode()
        listOf(
            now.withPrivacy { copy(hiddenApps = setOf("0/a/a")) } to BackupKind.HIDDEN,
            now.withPrivacy { copy(shortcutMenus = menus) } to BackupKind.SHORTCUTS,
            now.withPrivacy { copy(lockedApps = setOf("0/a/a")) } to BackupKind.PRIVATE,
            now.withGestures { copy(gestureBindings = setOf("SWIPE_UP:OPEN_SEARCH")) } to BackupKind.GESTURES,
            extras { copy(dock = DrawerDock(gestures = gesture)) } to BackupKind.GESTURES,
            extras { copy(dock = DrawerDock().withAdded(null, "app:0/a/a")) } to BackupKind.DRAWER_DOCK,
            extras { withOrder("tab", listOf("a")) } to BackupKind.DRAWER_ORDER,
            extras { withLook("box", FolderLook(showName = true)) } to BackupKind.FOLDER_LOOKS,
            HomeScreens.edited(now) { copy(list = list.copy(favorites = emptyList())) } to BackupKind.FAVORITES,
            now.withHome { copy(infiniteScroll = !now.home.infiniteScroll) } to BackupKind.SMALLER
        ).forEach { (then, kind) -> assertEquals(setOf(kind), kinds(then, columns, locked), "$kind") }
    }

    @Test
    fun aRowThatTellsOfItIsEnoughAndNotOfWhatIsBesideIt() {
        val then = extras { copy(locked = true) }.withHome { copy(gridCols = 4) }
        assertEquals(emptySet(), kinds(then, columns, locked))
        // One text for both, one of them told.
        val more = extras { copy(locked = true, badgePops = true) }
        assertEquals(setOf(BackupKind.SMALLER), kinds(more, columns, locked))
    }

    // Its row reads nothing until the page has labels of its own.
    @Test
    fun aValueThatCountsOnlyWithItsSwitchIsToldByItsRow() {
        fun own(prefs: LauncherPrefs) = LabelConfig.decode(prefs.labels.labelConfig).stored(LabelContext.DOCK)
        val switch = SettingItem.Toggle(3, get = { !own(it).off }, set = {})
        val size = SettingItem.Slider(4, 9, 18, { own(it).size ?: 12 }, {}, { "$it" })
        size.reset?.let { size.resettable(it.whileOwn { prefs -> !own(prefs).off }) }
        fun labels(own: LabelOverride) = now.withLabels { copy(labelConfig = LabelConfig(dock = own).encode()) }

        val off = labels(LabelOverride(size = 10, off = true))
        val on = labels(LabelOverride(size = 14))
        assertEquals(emptySet(), BackupKind.untold(off, on, listOf(switch, size), ""))
    }

    @Test
    fun theGridOfTheScreenComparedIsTheGrid() {
        val then = ScreenSettings.edited(now) { withGrid(ScreenKind.LANDSCAPE, ScreenGrid(cols = 9)) }
        assertEquals(setOf(BackupKind.OTHER_SCREENS), kinds(then))
        assertTrue(kinds(then, screen = ScreenKind.LANDSCAPE.key).isEmpty())
    }
}
