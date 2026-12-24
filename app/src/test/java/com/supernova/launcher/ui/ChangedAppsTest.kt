package com.supernova.launcher.ui

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangedAppsTest {

    private val mail = LaunchableApp("com.mail", "com.mail.Main", "Mail")
    private val maps = LaunchableApp("com.maps", "com.maps.Main", "Maps", userSerial = 10L)

    @Test
    fun `a folder shows its apps' icons, and their badges only with folder badges on`() {
        val holds = { packageName: String, _: String?, _: Long -> packageName == "com.mail" }
        val badge = ChangedApps(icons = false, onFolders = false, holds = holds)
        assertTrue(badge.has(mail))
        assertFalse(badge.has(maps))
        assertFalse(badge.onFolderOf(listOf(maps, mail)))
        val icon = ChangedApps(icons = true, onFolders = true, holds = holds)
        assertTrue(icon.onFolderOf(listOf(maps, mail)))
        assertFalse(icon.onFolderOf(listOf(maps)))
    }

    @Test
    fun `a home item goes by its app, and one with none never changes`() {
        val changed = ChangedApps(icons = true, onFolders = true) { packageName, _, serial ->
            packageName == "com.maps" && serial == 10L
        }
        assertTrue(changed.has(LauncherItem("a", ItemType.APP, packageName = "com.maps", userSerial = 10L)))
        assertFalse(changed.has(LauncherItem("b", ItemType.APP, packageName = "com.maps")))
        assertFalse(changed.has(LauncherItem("c", ItemType.SHORTCUT)))
    }
}
