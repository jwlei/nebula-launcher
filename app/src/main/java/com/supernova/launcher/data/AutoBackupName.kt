package com.supernova.launcher.data

// Nebula: an automatic backup's file name, "layout-<when>-<id>.json", the id
// missing on the oldest ones. Both places that show its date read it here.
object AutoBackupName {

    // When it was written, in epoch milliseconds; null for another file's name.
    fun time(name: String): Long? =
        name.removePrefix("layout-").removeSuffix(".json").substringBefore('-').toLongOrNull()
}
