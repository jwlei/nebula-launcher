package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs

// Nebula: which of the user's saved themes the look is, for the rows of the
// Theme page, which are bound again with every change. The themes are read
// from their file only once it has changed, and the look compared only for
// new settings.
class WornTheme(private val store: SavedThemes, private val names: ThemeNames) {

    private var stamp: Any? = null
    private var themes: List<ThemeNames.Named> = emptyList()
    private var asked: LauncherPrefs? = null
    private var name: String? = null

    // Its name; null while the look is none of them.
    fun name(prefs: LauncherPrefs): String? {
        val now = store.stamp()
        if (now == stamp && prefs === asked) return name
        if (now != stamp) themes = names.of(store.all())
        stamp = now
        asked = prefs
        // The look is only written out as a theme with one to compare it to.
        name = if (themes.isEmpty()) null else worn(ThemeFiles.of(prefs, ""))
        return name
    }

    private fun worn(look: ThemeFile): String? = themes.firstOrNull { ThemeFiles.sameLook(it.theme, look) }?.name
}
