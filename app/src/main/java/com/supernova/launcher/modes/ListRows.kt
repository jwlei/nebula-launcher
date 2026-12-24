package com.supernova.launcher.modes

import com.supernova.launcher.data.LabelOrder
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.ChangedApps
import com.supernova.launcher.ui.LetterGroups

// One row of the A-Z list.
sealed interface ListRow {
    // All the favorites, as one row (FavoritesSection); those under it here
    // are what it holds.
    data class Favorites(val items: List<ListRow>) : ListRow
    data class Widget(val widget: FavoriteWidget) : ListRow
    data class Fav(val app: LaunchableApp) : ListRow

    // index: its place among the stored favorites.
    data class Folder(val index: Int, val name: String, val apps: List<LaunchableApp>, val open: Boolean) : ListRow

    // An app in the open folder.
    data class Member(val app: LaunchableApp) : ListRow
    data class Letter(val label: String) : ListRow

    // startsRest: the first of its letter's that follow by name, which the
    // line goes over (LetterGroups.Arranged.restAt, RestLine).
    data class App(val app: LaunchableApp, val startsRest: Boolean = false) : ListRow
}

// The app a row stands for; null for a letter, a folder, a widget.
val ListRow.app: LaunchableApp?
    get() = when (this) {
        is ListRow.Fav -> app
        is ListRow.Member -> app
        is ListRow.App -> app
        else -> null
    }

// Whether the row shows one of these. A folder's icon here carries no badge.
fun ListRow.shows(changed: ChangedApps): Boolean = when (this) {
    is ListRow.Favorites -> items.any { it.shows(changed) }
    is ListRow.Folder -> changed.icons && changed.onFolderOf(apps)
    else -> app?.let(changed::has) == true
}

// Which rows the list shows, apart from the views. letterOf: the letter a
// name is under (LabelSections, which needs the phone's own alphabet data).
// sorted: the same apps in the order they have under a letter, null for by
// name; first: how many rows of a letter's go by it (LetterGroups).
class ListRows(
    apps: List<LaunchableApp>,
    sorted: List<LaunchableApp>? = null,
    private val first: LetterGroups.First = LetterGroups.First(),
    letterOf: (String) -> String
) {

    // By name whatever the drawer's order: the letters need it.
    val apps: List<LaunchableApp> = LabelOrder.sorted(apps) { it.label }
    private val byLetter: Map<String, LetterGroups.Arranged<LaunchableApp>> =
        LetterGroups.of(this.apps, sorted ?: this.apps, first) { letterOf(it.label) }.toMap()

    val letters: List<String> get() = byLetter.keys.toList()

    // openFolder: the index of the favorite whose apps show under it.
    fun home(list: HomeList, openFolder: Int?): List<ListRow> = buildList {
        val favorites = list.favorites.orEmpty()
            .flatMapIndexed { index, favorite -> favoriteRows(index, favorite, open = index == openFolder) }
        if (favorites.isNotEmpty()) add(ListRow.Favorites(favorites))
        if (list.allApps) byLetter.keys.forEach { addAll(letterRows(it, list.headers)) }
    }

    private fun favoriteRows(index: Int, favorite: Favorite, open: Boolean): List<ListRow> {
        if (!favorite.isFolder) {
            return favorite.widget?.let { listOf(ListRow.Widget(it)) }
                ?: AppKeys.resolve(listOf(favorite.app), apps).map(ListRow::Fav)
        }
        val held = AppKeys.resolve(favorite.apps, apps)
        val folder = ListRow.Folder(index, favorite.folder, held, open)
        return when {
            held.isEmpty() -> emptyList()
            open -> listOf(folder) + held.map(ListRow::Member)
            else -> listOf(folder)
        }
    }

    // The letter after or before that one, null past the ends.
    fun beside(letter: String, next: Boolean): String? =
        letters.getOrNull(letters.indexOf(letter) + if (next) 1 else -1)

    // One letter's apps alone, as a finger on the letters shows them.
    fun letter(label: String): List<ListRow> = letterRows(label, header = true)

    // Every letter's, one after the other, to scroll through from any of them.
    val allLetters: List<ListRow> by lazy { letters.flatMap(::letter) }

    private fun letterRows(label: String, header: Boolean): List<ListRow> {
        val held = byLetter[label] ?: return emptyList()
        // Tiles with no letters over them run on from one letter's to the
        // next one's: the rest starts partway along a line there.
        val restAt = held.restAt.takeIf { header || first.columns == 1 }
        return listOfNotNull(ListRow.Letter(label).takeIf { header }) +
            held.items.mapIndexed { index, app -> ListRow.App(app, startsRest = index == restAt) }
    }

    companion object {
        // Where the favorite folder at index in before is now: itself, else
        // the one with its name or, renamed, its apps. Null once it is gone.
        fun followed(before: List<Favorite>, now: List<Favorite>, index: Int): Int? {
            val folder = before.getOrNull(index) ?: return null
            val same = listOf<(Favorite) -> Boolean>(
                { it == folder }, { it.isFolder && it.folder == folder.folder },
                { it.isFolder && it.apps == folder.apps }
            )
            return same.firstNotNullOfOrNull { matches ->
                // Where it was, if two are alike.
                index.takeIf { now.getOrNull(it)?.let(matches) == true } ?: now.indexOfFirst(matches).takeIf { it >= 0 }
            }
        }

        // The letter the row at position is under, null over the first.
        fun letterAt(rows: List<ListRow>, position: Int): String? =
            rows.take(position + 1).lastOrNull { it is ListRow.Letter }?.let { (it as ListRow.Letter).label }

        // How many lines a letter's rows (letter()) take: its own, then its
        // apps, so many to a line.
        fun lines(count: Int, columns: Int): Int =
            if (count == 0) 0 else 1 + (count - 1 + columns - 1) / columns

        // How tall those lines are together, in px. A small letter has a
        // whole line's room, a big one what it takes.
        fun height(count: Int, columns: Int, line: Int, letter: Int): Int =
            if (count == 0) 0 else maxOf(line, letter) + line * (lines(count, columns) - 1)
    }
}
