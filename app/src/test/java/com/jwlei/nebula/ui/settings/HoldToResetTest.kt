package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withApp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

// Which row a hold in Settings puts back (HoldToReset), and which page has the
// lock buttons.
class HoldToResetTest {

    private val on = LauncherPrefs().withApp { copy(holdToReset = true) }

    private val switch = SettingItem.Toggle(1, get = { it.labels.showLabels }, set = {})
    private val link = SettingItem.Row(2, onClick = {})

    @Test
    fun `a hold does nothing until it is turned on`() {
        assertNull(HoldToReset.target(switch, LauncherPrefs()))
        assertSame(switch, HoldToReset.target(switch, on))
    }

    @Test
    fun `a row that stores nothing takes no hold`() {
        assertNull(HoldToReset.target(link, on))
    }

    // Its value is not in the prefs, so it would always read as at its default.
    @Test
    fun `a switch kept outside the prefs takes no hold`() {
        val apart = SettingItem.Toggle(3, get = { true }, set = {}).withoutReset()
        assertNull(HoldToReset.target(apart, on))
    }

    // A result of the search is a copy: a surface's own switch goes back to the
    // theme's value, which only the page's row knows.
    @Test
    fun `a result puts back the row it stands for`() {
        val copy = SettingItem.Toggle(1, get = switch.get, set = switch.set).apply { standsFor = switch }
        assertSame(switch, HoldToReset.target(copy, on))
        val leads = SettingItem.Row(2, onClick = {}).apply { standsFor = link }
        assertNull(HoldToReset.target(leads, on))
    }

    @Test
    fun `the lock buttons are on the page the setting says`() {
        assertEquals(PageTrail.ROOT, LockButtons.pageIn(LauncherPrefs()))
        val moved = LauncherPrefs().withApp { copy(lockButtonsOnTop = false) }
        assertEquals(R.string.launcher_settings, LockButtons.pageIn(moved))
    }
}
