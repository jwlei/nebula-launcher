package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withDrawer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PresetPickTest {

    private val dock = DrawerDock(enabled = true, perTab = true, radiusDp = 6, background = true)
    private val mine = LauncherPrefs(drawer = DrawerPrefs(drawerExtras = DrawerExtras(dock = dock).encode()))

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
        val again = worn.withDrawer {
            copy(drawerExtras = extras.copy(dock = extras.dock.copy(background = true)).encode())
        }

        val writes = ColorReset.writes(again)

        assertTrue(writes.none { it.spec == Pref.drawerExtras })
        assertTrue(DrawerExtras.of(LauncherPreferences.applied(again, writes)).dock.background)
    }
}
