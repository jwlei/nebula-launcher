package com.supernova.launcher.modes

import com.supernova.launcher.data.LabelOrder
import com.supernova.launcher.data.LaunchableApp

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
    data class App(val app: LaunchableApp) : ListRow
}

// The app a row stands for; null for a letter, a folder, a widget.
val ListRow.app: LaunchableApp?
    get() = when (this) {
        is ListRow.Fav -> app
        is ListRow.Member -> app
        is ListRow.App -> app
        else -> null
    }

// Which rows the list shows, apart from the views. letterOf: the letter a
// name is under (LabelSections, which needs the phone's own alphabet data).
class ListRows(apps: List<LaunchableApp>, letterOf: (String) -> String) {

    // By name whatever the drawer's order: the letters need it.
    val apps: List<LaunchableApp> = LabelOrder.sorted(apps) { it.label }
    private val byLetter: Map<String, List<LaunchableApp>> = this.apps.groupBy { letterOf(it.label) }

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
        return listOfNotNull(ListRow.Letter(label).takeIf { header }) + held.map(ListRow::App)
    }

    companion object {
        // The letter the row at position is under, null over the first.
        fun letterAt(rows: List<ListRow>, position: Int): String? =
            rows.take(position + 1).lastOrNull { it is ListRow.Letter }?.let { (it as ListRow.Letter).label }

        // How many lines a letter's rows (letter()) take: its own, then its
        // apps, so many to a line.
        fun lines(count: Int, columns: Int): Int =
            if (count == 0) 0 else 1 + (count - 1 + columns - 1) / columns
    }
}
