package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes

// Nebula: one row of a page, by its title and which of the page's rows of that
// title it is: Theme has a Border per kind, the List style's page the same rows
// for the favorites and for all apps, and a title alone found the first of
// them, whichever was meant. It holds across a catalogue made anew, whose rows
// are new objects (the search index has its own). nth: from 0 down the page, or
// ANY for the first that shows, where only a title is known.
data class RowSpot(@StringRes val title: Int, val nth: Int = ANY) {

    // The row among a page's items, null for none.
    fun on(items: List<SettingItem>, shown: (SettingItem) -> Boolean = { true }): SettingItem? {
        val same = titled(title, items)
        return if (nth == ANY) same.firstOrNull(shown) ?: same.firstOrNull() else same.getOrNull(nth)
    }

    companion object {
        const val ANY = -1

        fun of(row: SettingItem, items: List<SettingItem>): RowSpot =
            RowSpot(row.title, titled(row.title, items).indexOfFirst { it === row })

        // The row called title that row depends on: the nearest over it, as a
        // switch stands over the rows waiting on it, else the first that shows.
        fun over(
            row: SettingItem?,
            @StringRes title: Int,
            items: List<SettingItem>,
            shown: (SettingItem) -> Boolean = { true }
        ): RowSpot {
            val over = items.takeWhile { it !== row }
            // All of them: row isn't on the page.
            val nearest = titled(title, over).lastOrNull(shown).takeIf { over.size < items.size }
            return nearest?.let { of(it, items) } ?: RowSpot(title)
        }

        // What tells apart the rows whose title the page repeats on another
        // card: the label over each, or its kind's row on Theme. And the row
        // over one that is named by it (SettingItem.partOf).
        fun cards(items: List<SettingItem>): Map<SettingItem, Int> {
            val cards = LinkedHashMap<SettingItem, Int>()
            var card = 0
            for (item in items) {
                if (item is SettingItem.Header || item.headsCard) card = item.title
                if (item.title != 0 && !item.isLabel()) cards[item] = card
            }
            val repeated = cards.entries.groupBy({ it.key.title }, { it.value })
                .filterValues { it.distinct().size > 1 }.keys
            return cards.filter { (row, over) -> row.title in repeated && over != 0 && over != row.title } +
                items.filter { it.partOf != 0 }.associateWith { it.partOf }
        }

        // A label can be called as a row is: it counts only where no row is.
        private fun titled(@StringRes title: Int, items: List<SettingItem>): List<SettingItem> {
            val same = items.filter { it.title == title && title != 0 }
            return same.filterNot { it.isLabel() }.ifEmpty { same }
        }

        private fun SettingItem.isLabel() =
            this is SettingItem.Header || (this is SettingItem.Row && look.label)
    }
}
