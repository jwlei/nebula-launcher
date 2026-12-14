package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: which of its two lists Search by index's preview shows: the letters
// (Index list) or a letter's apps (App list). Picked with its chips, and it
// goes by itself to the one a changed setting is about; a setting both share
// leaves it where it is. Pure, for tests.
class IndexPreviewPage {

    var last: LauncherPrefs? = null
        private set
    var showsApps = false
        private set

    fun pick(apps: Boolean) {
        showsApps = apps
    }

    fun follow(prefs: LauncherPrefs) {
        val before = last
        last = prefs
        if (before == null || before == prefs) return
        if (ofApps(before) != ofApps(prefs)) {
            showsApps = true
        } else if (ofLetters(before) != ofLetters(prefs)) {
            showsApps = false
        }
    }

    private fun ofApps(prefs: LauncherPrefs): List<Any?> {
        val room = SurfaceSpacing.index(prefs)
        return listOf(IndexApps.stored(prefs), prefs.labelConfig, room.fixedSize, room.fill)
    }

    private fun ofLetters(prefs: LauncherPrefs): List<Any?> = listOf(
        prefs.indexTileSize, prefs.indexColumns, prefs.indexRows, prefs.indexTitle,
        prefs.indexTileStyle, prefs.indexTileShape, prefs.indexTileShadow,
        SurfaceSpacing.numbersTogether(prefs), SurfaceSpacing.index(prefs).gap,
        StyleConfig.decode(prefs.styleConfig).effective(SurfaceId.INDEX_TILE)
    )
}
