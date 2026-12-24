package com.supernova.launcher.data.imports

// Nebula: an archive's databases and preferences files put together. A
// launcher that changed the names of its files over the years backs the old
// ones up too where they are still there, after those in use: what they say
// is out of date.
internal object BackupLeftovers {

    // The ending of the name the system gives an app's preferences by
    // default, which such a launcher used first.
    private const val DEFAULT_PREFS = "_preferences.xml"

    // Every table by name, the first database to hold one having it. The
    // order of the pages goes with the placed items it is of, so it never
    // comes from another database than theirs.
    fun tables(databases: List<Map<String, List<Row>>>): Map<String, List<Row>> {
        val out = LinkedHashMap<String, List<Row>>()
        databases.forEach { database ->
            val leftover = FavoritesPages.PLACED in out
            database.filterKeys { !leftover || it != FavoritesPages.TABLE }
                .forEach { (name, rows) -> out.putIfAbsent(name, rows) }
        }
        return out
    }

    // The entries of every preferences file, by the file's name in lower
    // case. Beside another file, one of the default name is left out where the
    // tables are of the launcher known to leave it behind: that launcher
    // passes it over too when it restores the backup.
    fun prefs(files: List<Pair<String, Map<String, String>>>, tables: Map<String, List<Row>>): Map<String, String> {
        val current = files.filterNot { (name, _) -> name.endsWith(DEFAULT_PREFS) }
        val replaced = DrawerGroupTables.GROUP_TABLES.all { it in tables } && current.any { it.second.isNotEmpty() }
        val read = if (replaced) current else files
        return read.flatMap { it.second.entries }.associate { it.key to it.value }
    }
}
