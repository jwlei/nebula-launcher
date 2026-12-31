package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.settings.SettingItem.HiddenBy.Needs
import kotlin.test.Test
import kotlin.test.assertEquals

// Which way a greyed result's line says the row it waits on has to go.
class HitNeedsTest {

    private val switch = SettingItem.Toggle(1, get = { it.dock.dockLabels }, set = {})

    @Test
    fun aSwitchGoesTheOtherWayThanItIs() {
        assertEquals(Needs.ON, HitNeeds.needs(switch, LauncherPrefs(dock = DockPrefs(dockLabels = false))))
        assertEquals(Needs.OFF, HitNeeds.needs(switch, LauncherPrefs(dock = DockPrefs(dockLabels = true))))
    }

    @Test
    fun anyOtherRowIsDependedOn() {
        assertEquals(Needs.OTHER, HitNeeds.needs(SettingItem.Row(1, onClick = {}), LauncherPrefs()))
        assertEquals(Needs.OTHER, HitNeeds.needs(null, LauncherPrefs()))
    }
}
