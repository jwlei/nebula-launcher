package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.modes.FavoriteWidget
import com.supernova.launcher.modes.ListRow
import com.supernova.launcher.ui.settings.preview.ListPreviewFew.Line
import kotlin.test.Test
import kotlin.test.assertEquals

// How much of the List its preview shows at rest.
class ListPreviewFewTest {

    private fun app(name: String) = LaunchableApp(packageName = name, className = "", label = name, userSerial = 0)
    private val favorites = List(6) { ListRow.Fav(app("f$it")) }
    private val apps = listOf(ListRow.Letter("A")) + List(4) { ListRow.App(app("a$it")) } +
        ListRow.Letter("B") + ListRow.App(app("b"))
    private val rows = listOf(ListRow.Favorites(favorites)) + apps

    private fun few(favorite: Line = Line(60, 1), app: Line = Line(60, 1), alone: Boolean = false) =
        ListPreviewFew(tall = 240, favorite, app, letterTall = 40, alone, letters = 10)

    @Test
    fun twoFavoritesThenALetterAndItsFirstApp() =
        assertEquals(listOf(ListRow.Favorites(favorites.take(2))) + apps.take(2), few().home(rows))

    @Test
    fun aLockedListOrOneWithNoAppsUnderThemHasFavoritesAlone() =
        assertEquals(listOf<ListRow>(ListRow.Favorites(favorites.take(4))), few(alone = true).home(rows))

    @Test
    fun tilesComeInWholeLines() {
        val shown = few(favorite = Line(90, 4), app = Line(90, 3)).home(rows)
        assertEquals(listOf(ListRow.Favorites(favorites.take(4))) + apps.take(4), shown)
    }

    @Test
    fun aRowTooTallForTheRoomShowsAllTheSame() {
        val shown = few(favorite = Line(200, 1), app = Line(200, 1)).home(rows)
        assertEquals(listOf(ListRow.Favorites(favorites.take(1))) + apps.take(2), shown)
    }

    @Test
    fun aWidgetTakesTheLinesItCovers() {
        val widget = ListRow.Widget(FavoriteWidget(id = 1, provider = "", cols = 1, rows = 2, label = ""))
        val held = listOf(ListRow.Favorites(listOf(widget) + favorites)) + apps
        assertEquals(ListRow.Favorites(listOf(widget)), few().home(held).first())
    }

    @Test
    fun aPickedLetterHasTheAppsThatFit() {
        assertEquals(apps.take(4), few().ofLetter(apps.take(5)))
        assertEquals(List(10) { "$it" }, few().letters(List(26) { "$it" }))
    }
}
