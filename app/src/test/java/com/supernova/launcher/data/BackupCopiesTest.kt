package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Which copies of the automatic backups the user's folder still needs, and
// which of its files Nebula may delete there.
class BackupCopiesTest {

    private val copies = BackupCopies(
        "content://docs/tree/1", "Backups", made = mapOf("layout-1.json" to "doc/1", "layout-2.json" to "doc/2")
    )

    @Test
    fun `a backup without a copy gets one, in the order given`() {
        val backups = listOf("layout-4.json", "layout-3.json", "layout-2.json")
        assertEquals(listOf("layout-4.json", "layout-3.json"), copies.missing(backups))
        assertTrue(copies.missing(listOf("layout-2.json")).isEmpty())
    }

    @Test
    fun `only Nebula's own copy goes, and only with its backup`() {
        assertEquals(setOf("layout-1.json"), copies.outdated(listOf("layout-3.json", "layout-2.json")))
        // A folder with files from before a reinstall: none is on record.
        assertTrue(BackupCopies("content://docs/tree/1").outdated(listOf("layout-9.json")).isEmpty())
    }

    @Test
    fun `with no backups to go by, every copy stays`() {
        assertTrue(copies.outdated(emptyList()).isEmpty())
    }

    @Test
    fun `a copy cut off stays on record until it is whole`() {
        val cutOff = BackupCopies.decode(copies.writing("doc/3").encode())
        assertEquals("doc/3", cutOff?.pending)
        assertEquals(listOf("layout-3.json"), cutOff?.missing(listOf("layout-3.json")))
        val whole = copies.writing("doc/3").wrote("layout-3.json", "doc/3")
        assertNull(whole.pending)
        assertEquals("doc/3", whole.made["layout-3.json"])
    }

    @Test
    fun `a round that hangs counts as failed, one just begun doesn't`() {
        val began = copies.began(1_000L)
        assertFalse(began.isBehind(1_000L))
        assertFalse(began.isBehind(61_000L))
        assertTrue(began.isBehind(61_001L))
        // The clock was set back.
        assertTrue(began.isBehind(999L))
        assertFalse(began.ended(failed = false).isBehind(500_000L))
        assertTrue(began.ended(failed = true).isBehind(1_000L))
    }

    @Test
    fun `a round begun anew tells neither a failure nor a hang away`() {
        assertTrue(copies.began(1_000L).began(500_000L).isBehind(500_000L))
        assertTrue(copies.ended(failed = true).began(500_000L).isBehind(500_000L))
    }

    @Test
    fun `stored and read back, and what can't be read is no folder`() {
        val failed = copies.copy(failed = true, pending = "doc/3", started = 5L)
        assertEquals(failed, BackupCopies.decode(failed.encode()))
        // As kept before there was a copy on record while it is written.
        assertEquals(BackupCopies("tree/1"), BackupCopies.decode("""{"folder":"tree/1"}"""))
        assertNull(BackupCopies.decode("{"))
        assertNull(BackupCopies.decode("{}"))
    }
}
