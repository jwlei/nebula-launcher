package com.supernova.launcher.data

import com.supernova.launcher.modes.FavoriteWidgets
import com.supernova.launcher.modes.LauncherModes

// Nebula: every place that keeps an app widget's host id, in one list. The
// orphan sweep (WidgetController) and Reset free each id nothing here names,
// so a holder left out loses its live widgets. WidgetIdSourcesTest scans
// the sources for widget-id fields and fails on a holder not listed here.
object WidgetIdSources {

    // One holder: a name, the source files that declare what it stores
    // (relative to the package root, as the test finds them), and its ids.
    class Source(
        val name: String,
        val holders: List<String>,
        val ids: (LauncherModel, LauncherPrefs) -> Collection<Int>
    )

    val all: List<Source> = listOf(
        // Widgets and stacks on the home pages of every mode and screen; a
        // widget alone keeps its id in LauncherItem's own fields.
        Source("pages", listOf("data/Models.kt", "data/WidgetStacks.kt")) { model, _ ->
            LauncherModes.itemsOf(model).flatMap(WidgetStacks::ids)
        },
        Source("feed cards", listOf("feed/FeedCards.kt")) { model, _ ->
            model.feedCards.mapNotNull { it.appWidgetId }
        },
        Source("list favorites", listOf("modes/FavoriteWidgets.kt")) { _, prefs -> FavoriteWidgets.ids(prefs) },
        Source("drawer dock", listOf("data/DrawerExtras.kt")) { _, prefs ->
            DrawerExtras.of(prefs).dock.widgetIds()
        },
        // LauncherPrefs.searchBarWidgetId, stored as Pref.searchBarWidgetId.
        Source("search bar", listOf("data/Models.kt", "data/Pref.kt")) { _, prefs ->
            listOfNotNull(prefs.searchBarWidgetId.takeIf { it != 0 })
        }
    )

    fun referenced(model: LauncherModel, prefs: LauncherPrefs): Set<Int> =
        all.flatMapTo(HashSet()) { it.ids(model, prefs) }

    // A new id from Android that nothing in `held` has. A widget waiting on
    // its placeholder to be set up again keeps the id it was stored with (a
    // reinstall brings the layout back, not the widgets), and Android, which
    // no longer knows that id, can give it out anew: the two then shared one
    // view, and the waiting one was gone from its page. Those passed over are
    // given back only once there is another, so none comes twice.
    fun newId(held: Set<Int>, allocate: () -> Int, release: (Int) -> Unit): Int {
        val passedOver = mutableListOf<Int>()
        var id = allocate()
        while (id in held) {
            passedOver += id
            id = allocate()
        }
        passedOver.forEach(release)
        return id
    }
}
