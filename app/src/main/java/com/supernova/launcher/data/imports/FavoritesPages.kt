package com.supernova.launcher.data.imports

// Nebula: the home pages of a table of placed items. An item names its page
// by an id, and ids have gaps: a page left empty goes, and the others keep
// theirs. The pages are the ids in use, in order, or as a table of the pages
// ranks them where there is one (older backups), which has the empty ones
// too. The page Home lands on, and one an icon jumps to, are places in that
// list.
internal object FavoritesPages {
    const val PLACED = "favorites"
    const val TABLE = "workspacescreens"

    // Each page's place, counted from 0, by its id.
    fun places(used: Collection<Int>, pages: List<Row>): Map<Int, Int> {
        val ranks = pages.mapNotNull { row -> row.int("_id")?.let { it to (row.int("screenRank") ?: Int.MAX_VALUE) } }
            .toMap()
        return (ranks.keys + used).sortedWith(compareBy({ ranks[it] ?: Int.MAX_VALUE }, { it }))
            .withIndex().associate { it.value to it.index }
    }
}
