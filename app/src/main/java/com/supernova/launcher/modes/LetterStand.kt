package com.supernova.launcher.modes

import com.supernova.launcher.ui.itemAtLine

// Nebula: where a picked letter comes to stand (HomeList.letterPlace) in the
// A-Z list when it is one long scroll through all of them
// (LetterScroll.SMOOTH). The first letter has room over it and the last has
// room under it, for those two to reach their place as the others do.
internal class LetterStand(
    private val list: ListPiece,
    private val rows: () -> ListRows,
    private val settings: () -> HomeList
) {
    private val room: Int get() = list.roomBottom - list.roomTop

    private fun heightOf(label: String): Int = list.heightOf(rows().letter(label).size)

    // How far under the top of the list's room that letter starts.
    private fun lead(label: String): Int = settings().letterPlace.lead(room, heightOf(label))

    fun goTo(label: String, smooth: Boolean) {
        val letters = rows().letters
        val over = lead(letters.first())
        val last = letters.last()
        list.rest(over, under = list.recycler.height - list.roomTop - lead(last) - heightOf(last))
        list.scrollTo(rows().allLetters.indexOf(ListRow.Letter(label)), smooth, offset = lead(label) - over)
    }

    // The letter the list is at as it scrolls: the one whose rows are where a
    // picked letter's would be.
    fun letter(): String? {
        val line = list.roomTop + settings().letterPlace.line(room)
        return ListRows.letterAt(rows().allLetters, list.recycler.itemAtLine(line))
    }
}

// Whether an open letter stays where it is as the list's settings change: any
// of them but the favorites can make its rows another height, or have it stand
// elsewhere.
internal fun HomeList.standsAs(before: HomeList?): Boolean = copy(favorites = null) == before?.copy(favorites = null)
