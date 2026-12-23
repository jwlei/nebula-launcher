package com.supernova.launcher.gesture

// Launcher actions other apps can start: an edge-gesture app, Tasker, a Quick
// Settings tile app, the Search shortcut on Nebula's icon, or a shortcut made
// with the Nebula actions picker (ActionShortcutActivity). One intent action
// each, run on the home screen by LauncherActivity.
//
// Any app can send these, so only actions that open one of the launcher's own
// surfaces or the phone's own panels are offered: nothing that locks the
// screen, changes a setting or launches something else. The manifest's filter
// on LauncherActivity lists the same actions (ExternalActionsTest checks).
object ExternalActions {

    // Nebula's own prefix, so an intent meant for the official Supernova
    // never reaches Nebula beside it (or the other way round).
    const val PREFIX = "com.jwlei.nebula.action."

    // Text to open search with. SearchManager.QUERY's key, the one Tasker
    // and gesture apps already offer for a search intent.
    const val EXTRA_QUERY = "query"

    val offered: List<GestureAction> = listOf(
        GestureAction.OPEN_SEARCH,
        GestureAction.INDEX_SEARCH,
        GestureAction.OPEN_DRAWER,
        GestureAction.OPEN_FEED,
        GestureAction.EXPAND_NOTIFICATIONS,
        GestureAction.QUICK_SETTINGS,
        GestureAction.RECENTS,
        GestureAction.DEFAULT_PAGE,
        GestureAction.DESKTOP_PREVIEWS,
        GestureAction.OPEN_SETTINGS
    )

    fun intentAction(action: GestureAction): String = PREFIX + action.name

    // Actions that open in the app drawer. One sent while it is open keeps it
    // there: closed and opened again, the home screen showed in between.
    fun opensInDrawer(binding: GestureBinding): Boolean =
        binding.action == GestureAction.INDEX_SEARCH || binding.action == GestureAction.OPEN_DRAWER

    // What an incoming intent asks for, or null when it isn't one of these
    // (a Home press, a launch from the drawer). Search with a query runs
    // that query, as a pinned recent search does.
    fun binding(intentAction: String?, query: String?): GestureBinding? {
        val action = offered.firstOrNull { intentAction == intentAction(it) } ?: return null
        return if (action == GestureAction.OPEN_SEARCH && !query.isNullOrBlank()) {
            GestureBinding(GestureAction.SEARCH_QUERY, query)
        } else {
            GestureBinding(action)
        }
    }
}
