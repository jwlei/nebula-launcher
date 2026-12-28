package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.DockGesture
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrefLeaves
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenSettings
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelOverride
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// What a backup's card says of the settings no row tells of: a kind for each,
// and nothing passed over because another setting has a line.
class BackupKindsTest {

    private val now = LauncherPrefs()
    private val columns = SettingItem.Slider(1, 1, 9, { it.gridCols }, {}, { "$it" })
    private val locked = SettingItem.Toggle(2, get = { DrawerExtras.of(it).locked }, set = {})

    private fun kinds(then: LauncherPrefs, vararg rows: SettingItem, screen: String = "") =
        BackupKind.untold(now, then, rows.toList(), screen)

    private fun extras(change: DrawerExtras.() -> DrawerExtras) = DrawerExtras.with(now, change)

    @Test
    fun theSameSettingsHaveNoneHoweverTheyAreWritten() {
        assertEquals(emptySet(), kinds(now))
        // From a build with a field this one has not, and a default written out.
        assertEquals(emptySet(), kinds(now.copy(drawerExtras = """{"folderDimIn":"HOME","locked":false}""")))
        assertEquals(emptyList(), PrefLeaves.of(now, now))
    }

    @Test
    fun whatHasNoRowIsToldByItsKind() {
        val gesture = mapOf("app:0/a/a" to mapOf("SWIPE_UP" to DockGesture("a")))
        listOf(
            now.copy(hiddenApps = setOf("0/a/a")) to BackupKind.HIDDEN,
            now.copy(lockedApps = setOf("0/a/a")) to BackupKind.PRIVATE,
            now.copy(gestureBindings = setOf("SWIPE_UP:OPEN_SEARCH")) to BackupKind.GESTURES,
            extras { copy(dock = DrawerDock(gestures = gesture)) } to BackupKind.GESTURES,
            extras { copy(dock = DrawerDock().withAdded(null, "app:0/a/a")) } to BackupKind.DRAWER_DOCK,
            extras { withOrder("tab", listOf("a")) } to BackupKind.DRAWER_ORDER,
            extras { withLook("box", FolderLook(showName = true)) } to BackupKind.FOLDER_LOOKS,
            HomeScreens.edited(now) { copy(list = list.copy(favorites = emptyList())) } to BackupKind.FAVORITES,
            now.copy(infiniteScroll = !now.infiniteScroll) to BackupKind.SMALLER
        ).forEach { (then, kind) -> assertEquals(setOf(kind), kinds(then, columns, locked), "$kind") }
    }

    @Test
    fun aRowThatTellsOfItIsEnoughAndNotOfWhatIsBesideIt() {
        val then = extras { copy(locked = true) }.copy(gridCols = 4)
        assertEquals(emptySet(), kinds(then, columns, locked))
        // One text for both, one of them told.
        val more = extras { copy(locked = true, badgePops = true) }
        assertEquals(setOf(BackupKind.SMALLER), kinds(more, columns, locked))
    }

    // Its row reads nothing until the page has labels of its own.
    @Test
    fun aValueThatCountsOnlyWithItsSwitchIsToldByItsRow() {
        fun own(prefs: LauncherPrefs) = LabelConfig.decode(prefs.labelConfig).stored(LabelContext.DOCK)
        val switch = SettingItem.Toggle(3, get = { !own(it).off }, set = {})
        val size = SettingItem.Slider(4, 9, 18, { own(it).size ?: 12 }, {}, { "$it" })
        size.reset?.let { size.resettable(it.whileOwn { prefs -> !own(prefs).off }) }
        fun labels(own: LabelOverride) = now.copy(labelConfig = LabelConfig(dock = own).encode())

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
