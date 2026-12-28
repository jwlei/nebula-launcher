package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupNameTest {

    @Test
    fun `another file has no time`() {
        assertNull(AutoBackupName.time("unreadable_model.json"))
    }

    // Nebula: why it was taken and how much was on the home screen (U19).
    private val id = "3f2a9c1e-0b7d-4c55-9e21-aa10bb20cc30"

    @Test
    fun `a new name says its cause and its home items and keeps its time`() {
        val name = AutoBackupName.of(1_765_700_000_000, id, AutoBackupName.Cause.RESET, 7)

        assertTrue(AutoBackupName.PATTERN.matches(name))
        assertEquals(1_765_700_000_000, AutoBackupName.time(name))
        assertEquals(AutoBackupName.Cause.RESET, AutoBackupName.cause(name))
        assertEquals(7, AutoBackupName.homeItems(name))
    }

    @Test
    fun `older names still list with their time, with no cause and no count`() {
        for (name in listOf("layout-1765700000000-$id.json", "layout-1765700000000.json")) {
            assertTrue(name, AutoBackupName.PATTERN.matches(name))
            assertEquals(name, 1_765_700_000_000, AutoBackupName.time(name))
            assertNull(name, AutoBackupName.cause(name))
            assertNull(name, AutoBackupName.homeItems(name))
        }
    }

    @Test
    fun `an empty home screen counts none and every cause reads back`() {
        for (cause in AutoBackupName.Cause.entries) {
            val name = AutoBackupName.of(1L, id, cause, 0)
            assertEquals(cause, AutoBackupName.cause(name))
            assertEquals(0, AutoBackupName.homeItems(name))
        }
    }

    @Test
    fun `home items are what is on the pages and in the dock, a folder once`() {
        fun item(id: String, container: ContainerType) =
            LauncherItem(id = id, itemType = ItemType.APP, container = container)
        val items = listOf(
            item("a", ContainerType.WORKSPACE), item("b", ContainerType.DOCK),
            item("c", ContainerType.WORKSPACE), item("d", ContainerType.FOLDER), item("e", ContainerType.FOLDER)
        )

        assertEquals(3, AutoBackupName.homeItems(items))
    }

    @Test
    fun `a name with an unknown cause has none`() {
        assertNull(AutoBackupName.cause("layout-1765700000000-${id}_later_3.json"))
        assertFalse(AutoBackupName.PATTERN.matches("layout-1765700000000-${id}_Reset_3.json"))
    }
}
