package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula: what picking a preset writes, on the Theme page and in the first
// run: the preset (ColorPresets.writes), and the drawer's dock without a
// background of its own, which over a see-through drawer shows as a band
// across it. That is no part of the preset: Reset all colors goes back to
// the preset and leaves a background turned on since, and a saved theme
// carries its own (Corners.drawerDockPanel).
object PresetPick {

    fun writes(prefs: LauncherPrefs, preset: ColorPreset): List<PrefWrite<*>> {
        // Written last, so it says what the preset's reset does: a folder in the
        // drawer has no blur of its own behind it.
        val extras = DrawerExtras.of(DrawerFolderBlur.with(prefs, null))
        val bare = extras.copy(dock = extras.dock.copy(background = false))
        return ColorPresets.writes(prefs, preset) + PrefWrite(Pref.drawerExtras, bare.encode())
    }
}
