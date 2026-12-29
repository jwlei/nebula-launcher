package com.jwlei.nebula.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// The files with Supernova's name, moved to Nebula's at the first start.
class RenamedFilesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val files get() = folder.root

    private val oldNames = listOf(
        "datastore/supernova_store.preferences_pb" to "datastore/nebula_store.preferences_pb",
        "datastore/supernova_usage.preferences_pb" to "datastore/nebula_usage.preferences_pb",
        "datastore/supernova_store.unreadable" to "datastore/nebula_store.unreadable",
        "supernova_crash.log" to "nebula_crash.log"
    )

    private fun write(name: String, text: String) =
        File(files, name).apply { parentFile?.mkdirs() }.writeText(text)

    private fun read(name: String): String? = File(files, name).takeIf { it.exists() }?.readText()

    @Test
    fun everyFileComesOver() {
        oldNames.forEach { (old, _) -> write(old, old) }
        RenamedFiles.move(files)
        oldNames.forEach { (old, new) ->
            assertEquals(old, read(new))
            assertEquals(null, read(old))
        }
    }

    @Test
    fun aSecondRunChangesNothing() {
        oldNames.forEach { (old, _) -> write(old, old) }
        RenamedFiles.move(files)
        val once = files.walk().filter { it.isFile }.associate { it.name to it.readText() }
        RenamedFiles.move(files)
        assertEquals(once, files.walk().filter { it.isFile }.associate { it.name to it.readText() })
    }

    // Stopped after any number of the moves: the next start does the rest.
    @Test
    fun aMoveCutShortIsFinishedByTheNext() {
        (0..oldNames.size).forEach { done ->
            files.deleteRecursively()
            oldNames.forEachIndexed { i, (old, new) -> write(if (i < done) new else old, old) }
            RenamedFiles.move(files)
            oldNames.forEach { (old, new) -> assertEquals("$done done", old, read(new)) }
        }
    }

    @Test
    fun aFreshInstallHasNothingToMove() {
        RenamedFiles.move(files)
        assertEquals(emptyList<File>(), files.walk().filter { it.isFile }.toList())
    }

    // An old build put back over this one, say, wrote an old file again.
    @Test
    fun theOneInUseIsNeverWrittenOver() {
        write("datastore/supernova_store.preferences_pb", "old")
        write("datastore/nebula_store.preferences_pb", "new")
        RenamedFiles.move(files)
        assertEquals("new", read("datastore/nebula_store.preferences_pb"))
    }

    @Test
    fun anEmptyNewStoreGivesWay() {
        write("datastore/supernova_store.preferences_pb", "old")
        write("datastore/nebula_store.preferences_pb", "")
        RenamedFiles.move(files)
        assertEquals("old", read("datastore/nebula_store.preferences_pb"))
    }

    @Test
    fun aHalfWrittenStoreIsDropped() {
        write("datastore/supernova_store.preferences_pb", "old")
        write("datastore/supernova_store.preferences_pb.tmp", "ol")
        RenamedFiles.move(files)
        assertEquals("old", read("datastore/nebula_store.preferences_pb"))
        assertFalse(File(files, "datastore/supernova_store.preferences_pb.tmp").exists())
    }

    // Better no start than an empty home screen written over the user's.
    @Test
    fun aStoreThatCantBeMovedStopsTheStart() {
        write("datastore/supernova_store.preferences_pb", "old")
        // A folder in its place with a file in it can't be renamed over.
        write("datastore/nebula_store.preferences_pb/file", "")
        assertThrows(java.io.IOException::class.java) { RenamedFiles.move(files) }
        assertEquals("old", read("datastore/supernova_store.preferences_pb"))
    }

    // Android's own backup of a phone on an older build has the old name.
    @Test
    fun androidsBackupTakesTheStoreUnderBothNames() {
        val res = listOf(File("src/main/res/xml"), File("app/src/main/res/xml")).first { it.isDirectory }
        mapOf("backup_rules.xml" to 1, "data_extraction_rules.xml" to 2).forEach { (rules, sections) ->
            val text = File(res, rules).readText()
            listOf("supernova_store", RenamedFiles.SETTINGS).forEach { store ->
                val found = Regex("datastore/$store\\.preferences_pb").findAll(text).count()
                assertEquals("$store in $rules", sections, found)
            }
        }
    }
}
