package com.supernova.launcher.data.imports

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupLeftoversTest {
    private val old = "com.launcher_preferences.xml" to mapOf("grid" to "4x4", "desktop_default_page" to "3")
    private val current = "current.xml" to mapOf("grid" to "6x5")
    private val drawer = DrawerGroupTables.GROUP_TABLES.associateWith { emptyList<Row>() }

    private fun row(id: Long) = listOf(Row(mapOf("_id" to id)))

    @Test
    fun settingsOfAnOldFileAreLeftOutBesideTheOneInUse() {
        assertEquals(current.second, BackupLeftovers.prefs(listOf(current, old), drawer))
        assertEquals(current.second, BackupLeftovers.prefs(listOf(old, current), drawer))
    }

    @Test
    fun anOldFileOnItsOwnIsRead() {
        assertEquals(old.second, BackupLeftovers.prefs(listOf(old), drawer))
        assertEquals(old.second, BackupLeftovers.prefs(listOf("current.xml" to emptyMap(), old), drawer))
    }

    @Test
    fun anotherLaunchersFilesAreAllRead() {
        assertEquals(old.second, BackupLeftovers.prefs(listOf(current, old), emptyMap()))
    }

    @Test
    fun anOldDatabaseFillsInTablesButNeverTheOrderOfThePages() {
        val inUse = mapOf("favorites" to row(1))
        val leftover = mapOf("favorites" to row(2), "workspacescreens" to row(3), "allapps" to row(4))
        val tables = BackupLeftovers.tables(listOf(inUse, leftover))
        assertEquals(setOf("favorites", "allapps"), tables.keys)
        assertEquals(1L, tables.getValue("favorites").single().long("_id"))
        assertEquals(leftover.keys, BackupLeftovers.tables(listOf(leftover)).keys)
    }
}
