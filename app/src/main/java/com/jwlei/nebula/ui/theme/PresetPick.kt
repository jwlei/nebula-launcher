package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.theme.DrawerFolderBlur.blurred

// Nebula: what picking a preset writes, on the Theme page and in the first
// run: the preset (ColorPresets.writes), and the drawer's dock without a
// background of its own, which over a see-through drawer shows as a band
// across it. That is no part of the preset: Reset all colors goes back to
// the preset and leaves a background turned on since, and a saved theme
// carries its own (Corners.drawerDockPanel).
object PresetPick {

    fun writes(prefs: LauncherPrefs, preset: ColorPreset): List<PrefWrite<*>> {
        // In place of the preset's own, so it says what the preset's reset
        // does: a folder in the drawer has no blur of its own behind it.
        return ColorPresets.writes(prefs, preset).filterNot { it.spec == Pref.drawerExtras } +
            PartWrite.extras(prefs) { blurred(null).copy(dock = dock.copy(background = false)) }
    }
}
