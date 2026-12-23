package com.supernova.launcher.data

// Nebula: an automatic backup's file name, read here by both places that
// show its date: "layout-<when>-<id>_<cause>_<items>.json", so the list can
// tell a snapshot of an emptied home screen from the setup before it (U19).
// Older names still list and restore: "layout-<when>-<id>.json", and the
// oldest without the id.
object AutoBackupName {

    // Why a snapshot was taken, by the key its name holds.
    enum class Cause(val key: String) {
        // Once per session, as the home screen loads.
        OPENED("opened"),
        QUICK_START("quickstart"),
        RESET("reset"),
        RESTORE("restore"),
        // Labs: a screen's own home screen started again.
        SCREEN("screen"),
        COLORS("colors"),
        PRESET("preset"),
        THEME("theme");

        companion object {
            fun of(key: String): Cause? = entries.firstOrNull { it.key == key }
        }
    }

    // The names Automatic backups lists, old and new.
    val PATTERN = Regex("layout-\\d+(?:-[0-9a-f-]+)?(?:_[a-z]+_\\d+)?\\.json")

    private const val SEP = '_'

    fun of(time: Long, id: String, cause: Cause, homeItems: Int): String =
        "layout-$time-$id$SEP${cause.key}$SEP$homeItems.json"

    // When it was written, in epoch milliseconds; null for another file's name.
    fun time(name: String): Long? =
        name.removePrefix("layout-").removeSuffix(".json").substringBefore('-').toLongOrNull()

    // Why it was taken; null for an older name.
    fun cause(name: String): Cause? = parts(name)?.first?.let(Cause::of)

    // How many items were on the home screen then; null for an older name.
    fun homeItems(name: String): Int? = parts(name)?.second?.toIntOrNull()

    // What counts: on its pages or in the dock, a folder once whatever it holds.
    fun homeItems(items: List<LauncherItem>): Int = items.count { it.container != ContainerType.FOLDER }

    private fun parts(name: String): Pair<String, String>? {
        val parts = name.removeSuffix(".json").split(SEP)
        return if (PATTERN.matches(name) && parts.size == NAME_PARTS) parts[1] to parts[2] else null
    }

    // The file's own, its cause and its count.
    private const val NAME_PARTS = 3
}
