package com.jwlei.nebula.data

import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.modes.Favorite
import com.jwlei.nebula.modes.FavoriteWidget
import com.jwlei.nebula.modes.HomeScreens
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The orphan sweep deletes every host id WidgetIdSources doesn't name, so a
// new place that stores one must be listed there: this scans for them.
class WidgetIdSourcesTest {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
    private val java = File(main, "java/com/jwlei/nebula")

    // What a stored widget id looks like in the sources: a serialized field
    // named for one, a serialized widget record, a dock key, a pref.
    private val serializedField = Regex("""\bva[lr] \w*[wW]idgetIds?\w*\s*:\s*(?:Int|List<Int>|Set<Int>)""")
    private val serializedWidget = Regex("""@Serializable\s+(?:internal )?data class \w*Widget\(""")
    private val widgetKey = Regex("""\bfun \w*[wW]idgetKey\(""")
    private val widgetPref = Regex("""\bval \w*[wW]idget\w*Id\w* = (?:int|long|string)\(""")

    private fun holdersInSources(): Set<String> = java.walk().filter { it.extension == "kt" }.filter { file ->
        val text = file.readText()
        val serialized = "@Serializable" in text &&
            (serializedField.containsMatchIn(text) || serializedWidget.containsMatchIn(text))
        serialized || widgetKey.containsMatchIn(text) || widgetPref.containsMatchIn(text)
    }.map { it.relativeTo(java).invariantSeparatorsPath }.toSet()

    @Test
    fun everyHolderOfAWidgetIdIsASource() {
        val listed = WidgetIdSources.all.flatMap { it.holders }.toSet()
        assertEquals(
            emptySet(), holdersInSources() - listed,
            "add the new holder to data/WidgetIdSources.kt, or its widgets are deleted"
        )
        assertEquals(emptySet(), listed - holdersInSources(), "a listed holder no longer stores widget ids")
    }

    @Test
    fun everySourceIsRead() {
        val item = LauncherItem(
            id = "w", itemType = ItemType.WIDGET, appWidgetId = 1,
            stacked = listOf(StackedWidget(appWidgetId = 2))
        )
        val model = LauncherModel(items = listOf(item), feedCards = listOf(FeedCard(id = "c", appWidgetId = 3)))
        val dock = DrawerDock(enabled = true).withAdded(null, DrawerDock.widgetKey(5))
        val prefs = HomeScreens.withList(
            LauncherPrefs(
                search = SearchPrefs(searchBarWidgetId = 6),
                drawer = DrawerPrefs(drawerExtras = DrawerExtras(dock).encode())
            )
        ) { copy(favorites = listOf(Favorite(widget = FavoriteWidget(4, "com.c/W")))) }
        assertEquals(setOf(1, 2, 3, 4, 5, 6), WidgetIdSources.referenced(model, prefs))
    }

    // Two widgets waiting to be set up again still have 46 and 47, which
    // Android gives out next: the new widget gets 48, and the two go back.
    @Test
    fun aNewIdIsNoneTheLayoutHas() {
        val given = generateSequence(46) { it + 1 }.iterator()
        val released = mutableListOf<Int>()
        assertEquals(48, WidgetIdSources.newId(setOf(12, 46, 47), given::next, released::add))
        assertEquals(listOf(46, 47), released)
    }

    @Test
    fun aNewIdNothingHasIsKept() {
        val released = mutableListOf<Int>()
        assertEquals(46, WidgetIdSources.newId(setOf(12), { 46 }, released::add))
        assertEquals(emptyList(), released)
    }
}
