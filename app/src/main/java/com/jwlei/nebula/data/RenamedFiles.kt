package com.jwlei.nebula.data

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

// Nebula: the files named after Supernova until Nebula's code was renamed,
// moved to their names of today. The first thing the app does, before anything
// opens one. A move is one rename inside its folder, so a start cut short
// leaves each file whole under one name or the other, and the next start goes
// on. Android's own restore can bring an old one later still (backup_rules).
object RenamedFiles {

    private const val STORES = "datastore"
    private const val STORE = ".preferences_pb"
    const val SETTINGS = "nebula_store"
    const val USAGE = "nebula_usage"
    const val UNREADABLE = "nebula_store.unreadable"
    const val CRASH_LOG = "nebula_crash.log"

    // Old to new, in the app's files folder.
    private val moves = mapOf(
        "$STORES/supernova_store$STORE" to "$STORES/$SETTINGS$STORE",
        "$STORES/supernova_usage$STORE" to "$STORES/$USAGE$STORE",
        "$STORES/supernova_store.unreadable" to "$STORES/$UNREADABLE",
        "supernova_crash.log" to CRASH_LOG
    )

    // Throws where a settings store can't be moved: opened all the same, it
    // would come up empty and be written, and the old one never read again.
    fun move(filesDir: File) = moves.forEach { (old, new) ->
        val from = File(filesDir, old)
        // What the store was writing as the app was last stopped: never read.
        if (old.endsWith(STORE)) File("${from.path}.tmp").delete()
        val to = File(filesDir, new)
        // One already here is the one in use. An empty one holds nothing.
        if (!from.exists() || to.isFile && to.length() > 0) return@forEach
        val moved = runCatching { Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE) }
        if (old.endsWith(STORE)) moved.getOrThrow()
    }
}
