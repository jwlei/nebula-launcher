package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.IconPrefs
import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Icon sizes, labels and the icon pack from a backup's preferences (#597).
class IconLookPrefsTest {

    private val packs = setOf("com.pack.lines")

    private fun applied(prefs: Map<String, String>, base: LauncherPrefs = LauncherPrefs()) =
        IconLookPrefs.read(prefs)!!.withPacks { it in packs }.appliedTo(base)

    @Test
    fun smallerIconsWithoutNamesAndAnInstalledPack() {
        val prefs = applied(
            mapOf(
                "desktop_cellspecs" to "0.8:false:12.0:0:true:{sans-serif:NORMAL}:true:false",
                "dock_cellspecs" to "1.0:false:12.0:0:true:{sans-serif:NORMAL}:true:true",
                "drawer_cellspecs" to "1.1:true:12.0:0:true:{sans-serif:NORMAL}:true:false",
                "folder_cellspecs" to "0.9:false:12.0:0:true:{sans-serif:NORMAL}:true:true",
                "icon_theme" to "Lines:ADW:com.pack.lines:false:"
            )
        )
        assertEquals(0.8f, prefs.icons.iconScale, 0.001f)
        assertFalse(prefs.labels.showLabels)
        // The dock and the folder follow the home pages' size.
        assertEquals(0.8f, prefs.dock.dockIconScale, 0.001f)
        assertTrue(prefs.dock.dockMatchDesktop)
        assertFalse(prefs.drawer.drawerMatchDesktop)
        assertFalse(prefs.dock.dockLabels)
        assertEquals(1.1f, prefs.drawer.drawerIconScale, 0.001f)
        assertTrue(prefs.drawer.drawerLabels)
        assertEquals(0.8f, prefs.folders.folderIconScale, 0.001f)
        assertTrue(prefs.folders.folderMatchDesktop)
        assertFalse(prefs.folders.folderLabels)
        assertEquals("com.pack.lines", prefs.icons.iconPack)
    }

    @Test
    fun aPercentageScaleIsAFraction() {
        val prefs = applied(mapOf("desktop_cellspecs" to "120:true"))
        assertEquals(1.2f, prefs.icons.iconScale, 0.001f)
        assertTrue(prefs.labels.showLabels)
    }

    @Test
    fun aScaleBelowTheMinimumUsesTheSmallestSize() {
        assertEquals(0.5f, applied(mapOf("desktop_cellspecs" to "0.3:true")).icons.iconScale, 0.001f)
    }

    @Test
    fun smallIndependentIconsKeepTheirScaleAndNormalization() {
        val prefs = applied(
            mapOf(
                "desktop_cellspecs" to "0.6:true",
                "dock_cellspecs" to "0.5:false:12:0:true:{sans-serif:NORMAL}:true:false",
                "drawer_cellspecs" to "0.9:true:12:0:true:{sans-serif:NORMAL}:true:true",
                "icon_normalization" to "false"
            ),
            LauncherPrefs(drawer = DrawerPrefs(drawerMatchDesktop = false))
        )
        assertFalse(prefs.icons.iconNormalization)
        assertEquals(0.6f, prefs.icons.iconScale)
        assertEquals(0.5f, prefs.dock.dockIconScale)
        assertFalse(prefs.dock.dockMatchDesktop)
        assertTrue(prefs.drawer.drawerMatchDesktop)
        assertEquals(0.6f, prefs.drawer.drawerIconScale)
    }

    @Test
    fun aPackThisPhoneLacksKeepsTheIcons() {
        val base = LauncherPrefs(icons = IconPrefs(iconPack = "com.pack.other"))
        val prefs = applied(mapOf("icon_theme" to "Gone:ADW:com.pack.gone:false:"), base)
        assertEquals("com.pack.other", prefs.icons.iconPack)
    }

    @Test
    fun theAppsOwnIconsClearThePack() {
        val base = LauncherPrefs(icons = IconPrefs(iconPack = "com.pack.other"))
        assertEquals("", applied(mapOf("icon_theme" to "System:BUILTIN::false:"), base).icons.iconPack)
    }

    @Test
    fun whatTheBackupLeavesOutStays() {
        val base = LauncherPrefs(
            icons = IconPrefs(iconScale = 1.3f, iconPack = "com.pack.lines"), dock = DockPrefs(dockLabels = true)
        )
        val prefs = applied(mapOf("drawer_cellspecs" to "1.0:false"), base)
        assertEquals(1.3f, prefs.icons.iconScale, 0.001f)
        assertTrue(prefs.dock.dockLabels)
        assertFalse(prefs.drawer.drawerLabels)
        assertEquals("com.pack.lines", prefs.icons.iconPack)
    }

    @Test
    fun nothingWithoutThePreferences() {
        assertNull(IconLookPrefs.read(mapOf("desktop_grid" to "6x5")))
    }

    @Test
    fun theConversionTakesThePack() {
        val layout = ForeignLayout(
            items = listOf(
                ForeignItem(
                    1, ForeignKind.APP, ForeignPlace.DESKTOP, title = "mail",
                    intent = IntentText.parse("#Intent;component=com.mail/.Main;end")
                )
            ),
            grid = ForeignGrid(),
            iconLook = ForeignIconLook(iconPack = "com.pack.lines", desktop = ForeignCells(labels = false))
        )
        val prefs = LayoutConverter.convert(layout, LauncherPrefs()).prefs
        assertEquals("com.pack.lines", prefs.icons.iconPack)
        assertFalse(prefs.labels.showLabels)
    }
}
