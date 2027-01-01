package com.jwlei.nebula.data

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.HomeButtonAction
import com.jwlei.nebula.ui.BadgeStyle
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.DrawerPullSearch
import com.jwlei.nebula.ui.HomeOrientation
import com.jwlei.nebula.ui.LockedLook
import com.jwlei.nebula.ui.WallpaperScrollMode
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A store or a backup from 0.1.8, holding settings since retired, has to
// draw the same once read: each one's meaning lands in its replacement.
class RetiredPrefsTest {

    private fun stored(vararg pairs: Preferences.Pair<*>): LauncherPrefs =
        LauncherPreferences.decode(RetiredPrefs.migrated(mutablePreferencesOf(*pairs)))

    @Test
    fun `the old flags read as the settings that replaced them`() {
        val prefs = stored(
            booleanPreferencesKey("wallpaper_scroll") to false,
            booleanPreferencesKey("home_rotation") to true,
            booleanPreferencesKey("icon_normalize") to true,
            stringPreferencesKey("reshape_legacy") to "",
            booleanPreferencesKey("badge_counts") to true,
            booleanPreferencesKey("home_search") to true,
            stringPreferencesKey("home_button_action") to ""
        )
        assertEquals(WallpaperScrollMode.OFF, WallpaperScrollMode.fromPrefs(prefs))
        assertEquals(HomeOrientation.AUTO_ROTATE, HomeOrientation.fromPrefs(prefs))
        assertEquals(ReshapeLegacy.AUTO, ReshapeLegacy.fromPrefs(prefs))
        assertEquals(BadgeStyle.NUMERIC, BadgeStyle.effective(prefs))
        assertEquals(GestureAction.OPEN_SEARCH, HomeButtonAction.effective(prefs.gestures.homeButtonAction).action)
    }

    @Test
    fun `Show locked actions off is Hidden, and on leaves the look as chosen`() {
        val key = booleanPreferencesKey("popup_locked_rows")
        assertEquals(LockedLook.HIDDEN, stored(key to false).menu.lockedLook)
        assertEquals(LockedLook.PADLOCK, stored(key to true).menu.lockedLook)
        assertEquals(LockedLook.DIM, stored(key to true, stringPreferencesKey("locked_look") to "DIM").menu.lockedLook)
    }

    // What nothing stored meant before is what it means now.
    @Test
    fun `an untouched store keeps its defaults`() {
        val prefs = stored(booleanPreferencesKey("labs_enabled") to true)
        assertEquals(WallpaperScrollMode.ON, WallpaperScrollMode.fromPrefs(prefs))
        assertEquals(HomeOrientation.DEFAULT, HomeOrientation.fromPrefs(prefs))
        assertEquals(ReshapeLegacy.ON, ReshapeLegacy.fromPrefs(prefs))
        assertEquals(BadgeStyle.DOTS, BadgeStyle.effective(prefs))
        assertEquals(GestureAction.OPEN_DRAWER, HomeButtonAction.effective(prefs.gestures.homeButtonAction).action)
        assertEquals(DrawerPullSearch.OFF, prefs.drawer.drawerPullSearch)
    }

    // A newer setting already chosen wins over the old flag.
    @Test
    fun `a chosen replacement is kept`() {
        val prefs = stored(
            booleanPreferencesKey("wallpaper_scroll") to false,
            stringPreferencesKey("wallpaper_scroll_mode") to "REVERSE",
            booleanPreferencesKey("badge_counts") to true,
            stringPreferencesKey("badge_style") to "DYNAMIC"
        )
        assertEquals(WallpaperScrollMode.REVERSE, WallpaperScrollMode.fromPrefs(prefs))
        assertEquals(BadgeStyle.DYNAMIC, BadgeStyle.effective(prefs))
    }

    @Test
    fun `the dock's inset switch becomes its background's side margin`() {
        val on = stored(booleanPreferencesKey("dock_bg_padding") to true, intPreferencesKey("dock_margin") to 14)
        assertEquals(listOf(14, 14), listOf(DockFrame.iconSide(on), DockFrame.bgSide(on)))
        val off = stored(booleanPreferencesKey("dock_bg_padding") to false, intPreferencesKey("dock_margin") to 14)
        assertEquals(listOf(0, 0), listOf(DockFrame.iconSide(off), DockFrame.bgSide(off)))
        // A default margin, never stored, is the one carried.
        val default = stored(booleanPreferencesKey("dock_bg_padding") to true)
        assertEquals(LauncherPrefs().dock.dockMargin, DockFrame.bgSide(default))
    }

    @Test
    fun `isolate tabs takes each undecided tab's apps out of All`() {
        val tab = DrawerGroup("Games", setOf("0/a/a.A"), id = "t1")
        val keeps = DrawerGroup("Work", setOf("0/b/b.B"), id = "t2", keepInMain = true)
        val folder = DrawerGroup("Tools", setOf("0/c/c.C"), id = "f1", type = DrawerGroupType.FOLDER)
        val prefs = stored(
            booleanPreferencesKey("drawer_isolate_tabs") to true,
            stringSetPreferencesKey("drawer_groups") to setOf(tab, keeps, folder).map { it.encode() }.toSet()
        )
        val groups = prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode).associateBy { it.id }
        assertEquals(false, groups.getValue("t1").keepInMain)
        assertEquals(true, groups.getValue("t2").keepInMain)
        assertNull(groups.getValue("f1").keepInMain)
    }

    @Test
    fun `pull to search's switch and choice become one choice`() {
        val pull = booleanPreferencesKey("drawer_pull_to_search")
        assertEquals(DrawerPullSearch.TYPE, stored(pull to true).drawer.drawerPullSearch)
        assertEquals(
            DrawerPullSearch.INDEX,
            stored(
                booleanPreferencesKey("drawer_pull_to_search") to true,
                stringPreferencesKey("drawer_pull_search") to "INDEX"
            ).drawer.drawerPullSearch
        )
        assertEquals(
            DrawerPullSearch.OFF,
            stored(
                booleanPreferencesKey("drawer_pull_to_search") to false,
                stringPreferencesKey("drawer_pull_search") to "INDEX"
            ).drawer.drawerPullSearch
        )
    }

    @Test
    fun `the old drawer and folder colours stand under their surfaces' styles`() {
        val prefs = stored(
            stringPreferencesKey("drawer_bg_color") to "#FF112233",
            stringPreferencesKey("folder_bg_color") to ""
        )
        assertEquals(mapOf(SurfaceId.DRAWER to "#FF112233"), StyleConfig.decode(prefs.colors.styleConfig).baseColors)
    }

    @Test
    fun `the store drops the retired keys and writes only what changed`() {
        val before = mutablePreferencesOf(
            booleanPreferencesKey("wallpaper_scroll") to true,
            booleanPreferencesKey("feed_show_frequent") to false,
            intPreferencesKey("grid_rows") to 7
        )
        runBlocking { assertTrue(RetiredPrefs.Migration.shouldMigrate(before)) }
        val after = runBlocking { RetiredPrefs.Migration.migrate(before) }
        assertEquals(setOf("wallpaper_scroll_mode", "grid_rows"), after.asMap().keys.map { it.name }.toSet())
        runBlocking { assertFalse(RetiredPrefs.Migration.shouldMigrate(after)) }
    }

    // A backup names settings as LauncherPrefs' fields, and holds every one.
    @Test
    fun `a 0_1_8 backup carries the same way`() {
        val raw = """
            {"wallpaperScroll":false,"wallpaperScrollMode":"","homeRotation":true,"homeOrientation":"",
             "iconNormalize":true,"reshapeLegacy":"","badgeCounts":true,"badgeStyle":"",
             "homeSearch":true,"homeButtonAction":"","dockBgPadding":true,"dockMargin":12,
             "drawerPullToSearch":true,"drawerBgColor":"#FF445566","folderBgColor":"#FF778899",
             "drawerIsolateTabs":false,"feedShortcutRows":2,"labsEnabled":true}
        """
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(LauncherPrefs.serializer(), raw)
        val prefs = RetiredPrefs.carried(decoded, RetiredPrefs.fromBackup(json.parseToJsonElement(raw).jsonObject))
        assertEquals(WallpaperScrollMode.OFF, WallpaperScrollMode.fromPrefs(prefs))
        assertEquals(HomeOrientation.AUTO_ROTATE, HomeOrientation.fromPrefs(prefs))
        assertEquals(ReshapeLegacy.AUTO, ReshapeLegacy.fromPrefs(prefs))
        assertEquals(BadgeStyle.NUMERIC, BadgeStyle.effective(prefs))
        assertEquals(GestureAction.OPEN_SEARCH, HomeButtonAction.effective(prefs.gestures.homeButtonAction).action)
        assertEquals(12, DockFrame.bgSide(prefs))
        assertEquals(DrawerPullSearch.TYPE, prefs.drawer.drawerPullSearch)
        assertEquals(
            mapOf(SurfaceId.DRAWER to "#FF445566", SurfaceId.FOLDER to "#FF778899"),
            StyleConfig.decode(prefs.colors.styleConfig).baseColors
        )
    }

    // One written since holds none of them, and comes back as it was.
    @Test
    fun `a new backup is left as it is`() {
        val prefs = LauncherPrefs(
            home = HomePrefs(wallpaperScrollMode = "REVERSE"),
            drawer = DrawerPrefs(drawerPullSearch = DrawerPullSearch.INDEX)
        )
        val json = Json { encodeDefaults = true }
        val raw = json.encodeToString(LauncherPrefs.serializer(), prefs)
        val old = RetiredPrefs.fromBackup(json.parseToJsonElement(raw).jsonObject)
        assertEquals(prefs, RetiredPrefs.carried(prefs, old))
    }
}
