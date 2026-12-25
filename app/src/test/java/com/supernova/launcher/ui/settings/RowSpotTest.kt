package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.theme.SurfaceGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

// A row is found by which one it is, not by its title alone: Theme has a
// Border per kind, the List style's page its rows once per list.
class RowSpotTest {

    private fun toggle(title: Int) = SettingItem.Toggle(title, get = { false }, set = {})

    private fun kind(title: Int, group: SurfaceGroup) =
        SettingItem.StyleTarget(title, group.sample, onClick = {}, group = group)

    // Theme in short, made anew at each call as the search index makes it.
    private fun theme() = listOf(
        kind(PANELS, SurfaceGroup.PANELS), toggle(BORDER), toggle(COLOR),
        kind(WINDOWS, SurfaceGroup.WINDOWS), toggle(BORDER), toggle(COLOR), toggle(OTHER)
    )

    @Test
    fun aRepeatedTitleLeadsToTheRowMeantAcrossCatalogues() {
        val index = theme()
        val live = theme()

        assertSame(live[1], RowSpot.of(index[1], index).on(live))
        assertSame(live[4], RowSpot.of(index[4], index).on(live))
    }

    @Test
    fun aTitleAloneIsTheFirstRowThatShows() {
        val page = theme()

        assertSame(page[4], RowSpot(BORDER).on(page) { it !== page[1] })
        // None shows: the first, as its page has it.
        assertSame(page[1], RowSpot(BORDER).on(page) { false })
        assertNull(RowSpot(0).on(page))
        assertNull(RowSpot(BORDER, nth = 2).on(page))
    }

    @Test
    fun aLabelCalledAsARowIsNotTheRow() {
        val row = toggle(BORDER)
        val page = listOf(SettingItem.Header(BORDER), row)

        assertSame(row, RowSpot(BORDER).on(page))
        assertEquals(RowSpot(BORDER, nth = 0), RowSpot.of(row, page))
        assertSame(page[0], RowSpot(BORDER).on(page.take(1)))
    }

    @Test
    fun aWaitingRowLeadsToItsOwnCardsRow() {
        val page = theme()

        assertSame(page[1], RowSpot.over(page[2], BORDER, page).on(page))
        assertSame(page[4], RowSpot.over(page[5], BORDER, page).on(page))
        // The one it waits on is under it, or it isn't on this page.
        assertEquals(RowSpot(OTHER), RowSpot.over(page[2], OTHER, page))
        assertEquals(RowSpot(BORDER), RowSpot.over(toggle(COLOR), BORDER, page))
        assertEquals(RowSpot(BORDER), RowSpot.over(null, BORDER, page))
    }

    @Test
    fun onlyRowsWithARepeatedTitleNameTheirCard() {
        val page = theme()
        val cards = RowSpot.cards(page)

        assertEquals(listOf(PANELS, PANELS), listOf(cards[page[1]], cards[page[2]]))
        assertEquals(listOf(WINDOWS, WINDOWS), listOf(cards[page[4]], cards[page[5]]))
        assertNull(cards[page[6]])
        assertNull(cards[page[3]])
    }

    // Darken, under Behind an open folder: its title alone is too short.
    @Test
    fun aRowNamedByTheOneOverItSaysSo() {
        val page = listOf(toggle(OTHER), toggle(COLOR).nested(partOf = OTHER), toggle(BORDER))

        assertEquals(mapOf(page[1] to OTHER), RowSpot.cards(page))
    }

    private companion object {
        const val PANELS = 1
        const val WINDOWS = 2
        const val BORDER = 3
        const val COLOR = 4
        const val OTHER = 5
    }
}
