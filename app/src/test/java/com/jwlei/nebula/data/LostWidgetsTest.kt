package com.jwlei.nebula.data

import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.modes.Favorite
import com.jwlei.nebula.modes.FavoriteWidget
import com.jwlei.nebula.modes.FavoriteWidgets
import com.jwlei.nebula.modes.HomeScreens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val OWN = "com.jwlei.nebula/com.jwlei.nebula.widget.ClockWidgetProvider"
private const val PHOTO = "com.jwlei.nebula/com.jwlei.nebula.widget.own.PhotoWidgetProvider"
private const val OTHER = "org.other/.Provider"

// Nebula's own widgets after Android dropped their ids (LostWidgets), in every
// place that keeps one. 1 to 7 and 9 are Nebula's own, 20 and up others'.
class LostWidgetsTest {

    private fun widget(id: String, widgetId: Int?, provider: String, vararg stacked: StackedWidget) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, appWidgetId = widgetId, widgetProvider = provider,
        stacked = stacked.toList()
    )

    private val model = LauncherModel(
        items = listOf(
            widget("clock", 1, OWN), widget("stack", 20, OTHER, StackedWidget(2, PHOTO)), widget("waits", null, OWN)
        ),
        feedCards = listOf(
            FeedCard(id = "card", appWidgetId = 3, widgetProvider = OWN, featuredTarget = "3"),
            FeedCard(id = "other", appWidgetId = 21, widgetProvider = OTHER, featuredTarget = "21")
        ),
        layouts = mapOf("LIST" to HomeLayout(items = listOf(widget("list", 4, OWN)))),
        screens = mapOf("cover" to ScreenLayout(home = HomeLayout(items = listOf(widget("cover", 5, OWN)))))
    )

    private val dock = DrawerDock(
        enabled = true,
        entries = mapOf(DrawerDock.SHARED to listOf("widget:6", "app:0/a/b", "widget:22")),
        spans = mapOf("widget:6" to 2)
    )

    private val prefs = HomeScreens.withList(
        LauncherPrefs(
            search = SearchPrefs(
                searchBarWidgetId = 7,
                searchBarWidgetProvider = OWN
            ),
            drawer = DrawerPrefs(
                drawerExtras = DrawerExtras(dock).encode()
            )
        )
    ) { copy(favorites = listOf(Favorite(app = "0/a/b"), Favorite(widget = FavoriteWidget(9, PHOTO, rows = 3)))) }

    private fun find(model: LauncherModel, prefs: LauncherPrefs, alive: Set<Int> = emptySet()) =
        LostWidgets.find(model, prefs, mapOf(6 to OWN)::get) { id, provider -> provider != OTHER && id !in alive }

    private val lost = find(model, prefs)
    private val all = lost.keys.associateWith { it + 100 }

    @Test
    fun everyPlaceIsLookedIn() {
        assertEquals(setOf(1, 2, 3, 4, 5, 6, 7, 9), lost.keys)
        assertEquals(PHOTO, lost[2])
        // The same places the sweep knows of, the others' widgets with them.
        assertEquals(lost.keys + setOf(20, 21, 22), WidgetIdSources.referenced(model, prefs))
    }

    @Test
    fun allBoundAgainAllAreBack() {
        val layout = LostWidgets.layout(model, lost.keys, all)
        val settings = LostWidgets.settings(prefs, lost, all)
        assertEquals(all.values.toSet() + setOf(20, 21, 22), WidgetIdSources.referenced(layout, settings))
        assertEquals("103", layout.feedCards.first().featuredTarget)
        assertEquals("21", layout.feedCards.last().featuredTarget)
        assertEquals(OWN, settings.search.searchBarWidgetProvider)
        assertEquals(3, FavoriteWidgets.of(settings).single().rows)
        val moved = DrawerExtras.of(settings).dock
        assertEquals(listOf("widget:106", "app:0/a/b", "widget:22"), moved.entries[DrawerDock.SHARED])
        assertEquals(mapOf("widget:106" to 2), moved.spans)
        assertEquals(emptyMap<String, String>(), moved.providers)
    }

    @Test
    fun withoutLeaveEachWaitsInItsPlace() {
        val layout = LostWidgets.layout(model, lost.keys, emptyMap())
        val settings = LostWidgets.settings(prefs, lost, emptyMap())
        assertNull(layout.items[0].appWidgetId)
        assertEquals(OWN, layout.items[0].widgetProvider)
        assertEquals(listOf(20, null), WidgetStacks.of(layout.items[1]).map { it.appWidgetId })
        assertNull(layout.feedCards[0].appWidgetId)
        assertEquals(OWN, layout.feedCards[0].widgetProvider)
        assertEquals(-2, FavoriteWidgets.of(settings).single().id)
        assertEquals(0, settings.search.searchBarWidgetId)
        assertEquals("", settings.search.searchBarWidgetProvider)
        val left = DrawerExtras.of(settings).dock
        assertEquals(dock.entries, left.entries)
        assertEquals(mapOf("widget:6" to OWN), left.providers)
    }

    @Test
    fun eachWaitingOnesPlaceIsWhereItIsBoundAgain() {
        assertEquals(
            mapOf(
                1 to "clock#0", 2 to "stack#1", 3 to "card#0", 4 to "list#0", 5 to "cover#0",
                6 to WidgetPlace.dock(6), 9 to WidgetPlace.favorite(-2)
            ),
            LostWidgets.places(model, prefs, lost.keys)
        )
        // One that was bound doesn't wait.
        assertEquals(setOf(2), LostWidgets.places(model, prefs, setOf(2)).keys)
    }

    // Stopped after the layout was written, or run again for any reason: what
    // was put back is alive and nothing is lost any more.
    @Test
    fun aSecondRunFindsNothing() {
        val layout = LostWidgets.layout(model, lost.keys, all)
        val settings = LostWidgets.settings(prefs, lost, all)
        assertEquals(emptyMap<Int, String>(), find(layout, settings, alive = all.values.toSet()))
        assertEquals(layout, LostWidgets.layout(layout, emptySet(), emptyMap()))
        assertEquals(settings, LostWidgets.settings(settings, emptyMap(), emptyMap()))
    }

    // Stopped before it: the layout still has the old ids, and the ids noted
    // down make the same layout.
    @Test
    fun aRunCutShortEndsTheSame() {
        val once = LostWidgets.layout(model, lost.keys, all)
        assertEquals(lost, find(model, prefs))
        assertEquals(once, LostWidgets.layout(model, lost.keys, all))
    }

    @Test
    fun aFavoriteAndADockWidgetAreBoundAgain() {
        val waiting = LostWidgets.settings(prefs, lost, emptyMap())
        val favorites = HomeScreens.list(waiting).favorites.orEmpty()
        assertEquals(50, FavoriteWidgets.boundAgain(favorites, -2, 50).last().widget?.id)
        assertEquals(favorites, FavoriteWidgets.boundAgain(favorites, -5, 50))
        val back = DockWidgetRestore.boundAgain(DrawerExtras.of(waiting).dock, 6, 60)
        assertEquals(listOf("widget:60", "app:0/a/b", "widget:22"), back.entries[DrawerDock.SHARED])
        assertEquals(emptyMap<String, String>(), back.providers)
        assertEquals(mapOf("widget:60" to 2), back.spans)
    }
}
