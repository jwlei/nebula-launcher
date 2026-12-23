package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingInstallsTest {

    private val pending = PendingInstalls(setOf(PendingInstalls.App("b", 0L)))
    private val installed = { pkg: String, _: Long -> pkg == "a" }

    @Test
    fun anAppInstalledOrOnItsWayKeepsItsPlace() {
        assertTrue(pending.keeps("a", 0L, installed))
        assertTrue(pending.keeps("b", 0L, installed))
        assertFalse(pending.keeps("c", 0L, installed))
    }

    @Test
    fun anInstallForOneProfileKeepsNoPlaceInAnother() {
        assertFalse(pending.keeps("b", 10L, installed))
    }

    @Test
    fun withNoInstallUnderWayOnlyInstalledAppsKeepTheirPlace() {
        val none = PendingInstalls(emptySet())
        assertTrue(none.keeps("a", 0L, installed))
        assertFalse(none.keeps("b", 0L, installed))
    }

    // A restore with an app installed, one being installed and one neither.
    @Test
    fun aRestoreLeavesOutOnlyTheAppThatIsNotComing() {
        val items = listOf("a", "b", "c").map { LauncherItem(id = it, itemType = ItemType.APP, packageName = it) } +
            LauncherItem(id = "link", itemType = ItemType.SHORTCUT, intentUri = "https://example.com") +
            LauncherItem(id = "folder", itemType = ItemType.FOLDER)
        val skipped = SkippedApps.itemsOf(items) { pkg, serial -> pending.keeps(pkg, serial, installed) }
        assertEquals(listOf("c"), skipped.map { it.id })
    }
}
