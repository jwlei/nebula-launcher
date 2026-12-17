package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PresetPickTest {

    private val dock = DrawerDock(enabled = true, perTab = true, radiusDp = 6, background = true)
    private val mine = LauncherPrefs(drawerExtras = DrawerExtras(dock = dock).encode())

    @Test
    fun aPresetPickedLeavesTheDrawersDockWithoutABackground() {
        for (preset in ColorPreset.entries) {
            val worn = LauncherPreferences.applied(mine, PresetPick.writes(mine, preset))

            // Only its background: the dock itself stays as it was set up.
            assertEquals(dock.copy(background = false), DrawerExtras.of(worn).dock, "$preset")
            assertEquals(preset, ColorPresets.of(worn), "$preset")
        }
    }

    @Test
    fun resetAllColorsLeavesABackgroundTurnedOnSince() {
        val worn = LauncherPreferences.applied(mine, PresetPick.writes(mine, ColorPreset.BLACK_GRAPHITE))
        val extras = DrawerExtras.of(worn)
        val again = worn.copy(drawerExtras = extras.copy(dock = extras.dock.copy(background = true)).encode())

        val writes = ColorReset.writes(again)

        assertTrue(writes.none { it.spec == Pref.drawerExtras })
        assertTrue(DrawerExtras.of(LauncherPreferences.applied(again, writes)).dock.background)
    }
}
