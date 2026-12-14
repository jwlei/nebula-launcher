package com.supernova.launcher.modes

import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

class FavoriteWidgetsTest {

    private val clock = FavoriteWidget(7, "com.c/W", "Clock", cols = 4, rows = 1)
    private val notes = FavoriteWidget(8, "com.n/W", "Notes")
    private val app = Favorite(app = "0/com.a/Main")
    private val prefs = prefs(app, Favorite(widget = clock), Favorite(widget = notes))

    private fun prefs(vararg favorites: Favorite) =
        HomeScreens.withList(LauncherPrefs()) { copy(favorites = favorites.toList()) }

    private fun cell(x: Int, y: Int, cols: Int = 1, rows: Int = 1) = TilePacking.Cell(x, y, cols, rows)
    private fun span(cols: Int = 1, rows: Int = 1) = TilePacking.Span(cols, rows)

    @Test
    fun appsFillTheRoomBesideAWidget() {
        val spans = listOf(span(), span(cols = 2, rows = 2), span(), span(), span(), span())
        val expected = listOf(cell(0, 0), cell(1, 0, 2, 2), cell(3, 0), cell(0, 1), cell(3, 1), cell(0, 2))
        val packed = TilePacking.pack(spans, columns = 4)
        assertEquals(expected, packed)
        assertEquals(3, TilePacking.rows(packed))
    }

    // A list is one column: a widget has its width, and keeps its rows.
    @Test
    fun aWidgetIsNoWiderThanTheGrid() {
        val packed = TilePacking.pack(listOf(span(4, 2), span()), columns = 1)
        assertEquals(listOf(cell(0, 0, rows = 2), cell(0, 2)), packed)
        assertEquals(0, TilePacking.rows(emptyList()))
    }

    @Test
    fun aWidgetShowsAmongTheFavorites() {
        val rows = ListRows(emptyList()) { it }
        assertEquals(
            listOf<ListRow>(ListRow.Favorites(listOf(ListRow.Widget(clock), ListRow.Widget(notes)))),
            rows.home(HomeScreens.list(prefs), openFolder = null)
        )
    }

    @Test
    fun picksLeaveTheWidgetsWhereTheyAre() {
        val before = HomeScreens.list(prefs).favorites.orEmpty()
        assertEquals(before.drop(1), Favorites.picked(before, offered = listOf(app.app), ticked = emptyList()))
    }

    // The orphan sweep deletes every id this leaves out.
    @Test
    fun onlyLiveIdsAreKept() {
        assertEquals(listOf(7, 8), FavoriteWidgets.ids(prefs))
        val waiting = notes.copy(id = -2)
        assertEquals(listOf(7), FavoriteWidgets.ids(prefs(Favorite(widget = clock), Favorite(widget = waiting))))
    }

    @Test
    fun aRestoreFollowsTheIdsThatAreReallyBound() {
        val moved = FavoriteWidgets.remapped(prefs, mapOf(7 to 70, 8 to 80)) { id, _ -> id == 70 }
        assertEquals(listOf(clock.copy(id = 70), notes), FavoriteWidgets.of(moved))
    }

    // Each keeps an id of its own, so a tap sets up the right one.
    @Test
    fun aWidgetFromElsewhereIsSetUpAgainInItsPlace() {
        val stale = FavoriteWidgets.withStaleCleared(prefs) { _, _ -> false }
        assertEquals(listOf(-2, -3), FavoriteWidgets.of(stale).map { it.id })

        val again = FavoriteWidget(90, clock.provider, "Clock", cols = 2, rows = 2)
        val placed = FavoriteWidgets.placed(HomeScreens.list(stale).favorites.orEmpty(), again, replaces = -2)
        assertEquals(clock.copy(id = 90), placed[1].widget)
        assertEquals(3, placed.size)
        assertEquals(again, FavoriteWidgets.placed(placed, again, replaces = 0).last().widget)
    }
}
