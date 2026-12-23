package com.supernova.launcher.ui

// Nebula: a list of apps under their letters, each letter's in an order of
// its own: by name, or the most opened (or newest, or last opened) first,
// with folders before them or among them. The app drawer, the A-Z list and
// Search by index all go by it. Sorting comes first and grouping second, and
// grouping keeps the order, so every sort there is works inside a letter.
object LetterGroups {

    // How many rows go first: every one the sort has, or up to MOST of them.
    const val ALL = 0
    const val MOST = 5

    // So many rows of `columns` apps. Counted in rows and not in apps, so a
    // grid's last one is a full one; in a list with one app to a row the two
    // are the same.
    data class First(val rows: Int = ALL, val columns: Int = 1) {

        // The places in those rows. The first of them is the row the leading
        // ones end in, where they leave room in it.
        internal fun places(leading: Int): Int {
            val across = columns.coerceAtLeast(1)
            return if (rows == ALL) Int.MAX_VALUE else rows * across - leading % across
        }
    }

    // restAt: where in `items` the ones that follow by name begin, which is
    // always the start of a row (RestLine); null with none, all of them sorted.
    data class Arranged<T>(val items: List<T>, val restAt: Int? = null)

    // Each letter with what is under it. byName: all of them by name, in the
    // direction the letters run. sorted: the same ones in the order they are
    // to have within a letter.
    fun <T> of(
        byName: List<T>,
        sorted: List<T>,
        first: First = First(),
        leads: (T) -> Boolean = { false },
        letterOf: (T) -> String
    ): List<Pair<String, Arranged<T>>> {
        val ranked = sorted.groupBy(letterOf)
        return byName.groupBy(letterOf).map { (letter, named) ->
            letter to within(named, ranked[letter].orEmpty(), first, leads)
        }
    }

    // One letter's: those that lead (its folders) before the rest, then the
    // first so many rows as they are sorted, then the others by name.
    fun <T> within(
        byName: List<T>,
        sorted: List<T>,
        first: First = First(),
        leads: (T) -> Boolean = { false }
    ): Arranged<T> {
        val (leading, rest) = sorted.partition(leads)
        val count = first.places(leading.size)
        if (count >= rest.size) return Arranged(leading + rest)
        val ahead = leading + rest.take(count)
        val placed = ahead.toSet()
        return Arranged(ahead + byName.filterNot { it in placed }, restAt = ahead.size)
    }
}
