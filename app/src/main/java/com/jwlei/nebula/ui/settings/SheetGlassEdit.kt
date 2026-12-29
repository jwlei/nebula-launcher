package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.GlassPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PaneGlass
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.theme.SurfaceId

// Nebula: the glass a colour sheet's Glass block edits (SheetGlass): where
// each surface keeps it, and the edit shown ahead of its write (which lands
// later) and while a bar is dragged, for the page's preview (shownOn).
internal class SheetGlassEdit(private val surface: SurfaceId, private val blurSupported: Boolean) {

    private var edited: PaneGlass.Stored? = null

    // The folder window's Glass blur as dragged, ahead of its write.
    var editedBlur: Int? = null
        set(value) {
            field = value
            onChange()
        }

    // Told of every change shown, for the sheet to draw its preview again.
    var onChange: () -> Unit = {}

    fun stored(prefs: LauncherPrefs): PaneGlass.Stored = when (surface) {
        SurfaceId.SEARCH_BAR -> SearchBarPrefs.desktopBar(prefs).glassStored
        SurfaceId.DRAWER_SEARCH_BAR -> SearchBarPrefs.drawerBar(prefs).glassStored
        else -> GlassPrefs.folderStored(prefs)
    }

    // The glass as the sheet has it now, the last edit's until it is saved.
    fun current(prefs: LauncherPrefs): PaneGlass.Stored = edited ?: stored(prefs)

    fun show(glass: PaneGlass.Stored) {
        edited = glass
        onChange()
    }

    fun folderWrites(prefs: LauncherPrefs, glass: PaneGlass.Stored) =
        GlassPrefs.folderEditWrites(prefs, glass, blurSupported)

    // prefs with this glass, as its write will leave them.
    fun withGlass(prefs: LauncherPrefs, glass: PaneGlass.Stored): LauncherPrefs = when (surface) {
        SurfaceId.SEARCH_BAR -> SearchBarPrefs.withDesktopBar(prefs) { it.withGlass(glass) }
        SurfaceId.DRAWER_SEARCH_BAR -> SearchBarPrefs.withDrawerBar(prefs) { it.withGlass(glass) }
        else -> LauncherPreferences.applied(prefs, folderWrites(prefs, glass))
    }

    // prefs with the sheet's glass in them, for its page's preview.
    fun shownOn(prefs: LauncherPrefs): LauncherPrefs {
        val glazed = edited?.let { withGlass(prefs, it) } ?: prefs
        return editedBlur?.let { glazed.withFolders { copy(folderGlassBlur = it) } } ?: glazed
    }
}
