package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.settings.SettingItem.HiddenBy.Needs
import kotlin.test.Test
import kotlin.test.assertEquals

// Which way a greyed result's line says the row it waits on has to go.
class HitNeedsTest {

    private val switch = SettingItem.Toggle(1, get = { it.dockLabels }, set = {})

    @Test
    fun aSwitchGoesTheOtherWayThanItIs() {
        assertEquals(Needs.ON, HitNeeds.needs(switch, LauncherPrefs(dockLabels = false)))
        assertEquals(Needs.OFF, HitNeeds.needs(switch, LauncherPrefs(dockLabels = true)))
    }

    @Test
    fun anyOtherRowIsDependedOn() {
        assertEquals(Needs.OTHER, HitNeeds.needs(SettingItem.Row(1, onClick = {}), LauncherPrefs()))
        assertEquals(Needs.OTHER, HitNeeds.needs(null, LauncherPrefs()))
    }
}
