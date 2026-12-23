package com.supernova.launcher.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: the folder the user picked for copies of the automatic backups
// (BackupFolder), and the copies Nebula made there. The folder follows the
// app's own backups: each has a copy, and one the app has let go
// (AutoBackupKeep) loses its copy too. Nothing else in the folder is
// Nebula's to delete, copies from before a reinstall included.
@Serializable
data class BackupCopies(
    // The folder's address, and the name it goes by on its row.
    val folder: String,
    val name: String = "",
    // Each copied backup's file name, and its copy's address.
    val made: Map<String, String> = emptyMap(),
    // The last round of copying didn't get through.
    val failed: Boolean = false,
    // The address of the copy being written. One still here when the next
    // round starts was cut off, by the app's end mostly.
    val pending: String? = null,
    // When the round now copying began, 0 between them.
    val started: Long = 0L
) {
    // A round begins. One that never ended keeps its time: it is that long
    // since a copy got through.
    fun began(now: Long): BackupCopies = if (started == 0L) copy(started = now) else this

    fun writing(document: String): BackupCopies = copy(pending = document)

    fun wrote(backup: String, document: String): BackupCopies =
        copy(made = made + (backup to document), pending = null)

    fun ended(failed: Boolean): BackupCopies = copy(failed = failed, started = 0L)

    // Whether the row says the last copy failed: it did, or it hangs. A
    // round just begun doesn't count, or every backup would flash it.
    fun isBehind(now: Long): Boolean = failed || (started != 0L && now - started !in 0..HANGS_MILLIS)

    // The backups still to copy, in the order given.
    fun missing(backups: List<String>): List<String> = backups.filter { it !in made }

    // The copies to delete, by their backup's name. No backups at all is a
    // list that couldn't be read, or an app just cleared: nothing goes then.
    fun outdated(backups: List<String>): Set<String> =
        if (backups.isEmpty()) emptySet() else made.keys - backups.toSet()

    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private const val HANGS_MILLIS = 60_000L
        private val json = Json { ignoreUnknownKeys = true }

        // Null for text that isn't one: no folder, rather than a wrong one.
        fun decode(stored: String): BackupCopies? =
            runCatching { json.decodeFromString(serializer(), stored) }.getOrNull()
    }
}
