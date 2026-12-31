package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.IndexFill
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: which of its two lists Search by index's preview shows: the letters
// (Index list) or a letter's apps (App list). Picked with its chips, and it
// goes by itself to the one a changed setting is about; a setting both share
// leaves it where it is. Pure, for tests.
class IndexPreviewPage {

    var last: LauncherPrefs? = null
        private set
    var showsApps = false
        private set

    // Whether the apps' position was the last change: a letter with few apps
    // then shows where they lie, which a full one can't.
    var aboutPosition = false
        private set

    fun pick(apps: Boolean) {
        showsApps = apps
    }

    fun follow(prefs: LauncherPrefs) {
        val before = last
        last = prefs
        if (before == null || before == prefs) return
        aboutPosition = position(before) != position(prefs)
        if (ofApps(before) != ofApps(prefs)) {
            showsApps = true
        } else if (ofLetters(before) != ofLetters(prefs)) {
            showsApps = false
        }
    }

    // The kept height only where rows share it out: else the preview, at one
    // height itself, shows no difference.
    private fun ofApps(prefs: LauncherPrefs): List<Any?> = listOf(
        IndexApps.stored(prefs), prefs.labels.labelConfig, position(prefs),
        SurfaceSpacing.index(prefs).fixedSize && IndexApps.look(prefs).drawer.drawerRows > 0
    )

    companion object {
        // Where a letter's apps lie: at the top in a panel that fits them.
        fun position(prefs: LauncherPrefs): IndexFill =
            SurfaceSpacing.index(prefs).let { if (it.fixedSize) it.fill else IndexFill.TOP }

        // The letter to show, by how many apps each has: the one with the
        // most, to fill the most columns, or the fullest that fits one row.
        fun letterAt(counts: List<Int>, columns: Int, oneRow: Boolean): Int? {
            val fits = counts.indices.filter { oneRow && counts[it] <= columns }
            return fits.ifEmpty { counts.indices }.maxByOrNull { counts[it] }
        }
    }

    private fun ofLetters(prefs: LauncherPrefs): List<Any?> = listOf(
        prefs.index.indexTileSize, prefs.index.indexColumns, prefs.index.indexRows, prefs.index.indexTitle,
        prefs.index.indexTileStyle, prefs.index.indexTileShape, prefs.index.indexTileShadow,
        SurfaceSpacing.numbersTogether(prefs), SurfaceSpacing.index(prefs).gap,
        StyleConfig.decode(prefs.colors.styleConfig).effective(SurfaceId.INDEX_TILE)
    )
}
