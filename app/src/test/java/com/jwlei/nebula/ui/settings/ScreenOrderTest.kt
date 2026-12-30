package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

// The drawer's distances are listed in the order its bars stand in.
class ScreenOrderTest {

    private fun row(title: Int, at: Int? = null): SettingItem =
        SettingItem.Row(title, subtitle = { null }, onClick = {}).apply { if (at != null) standsAt = { at } }

    private fun sorted(vararg rows: SettingItem): List<Int> =
        ScreenOrder.sorted(rows.toList(), LauncherPrefs()).map { (it as SettingItem.Row).title }

    @Test
    fun rowsAboutThingsOnTheScreenAreListedAsThoseStand() {
        assertEquals(listOf(1, 4, 3, 2, 5), sorted(row(1), row(2, at = 6), row(3, at = 2), row(4, at = 0), row(5)))
    }

    // Each run by itself: none leaves the block it is in.
    @Test
    fun aRowBetweenKeepsItsPlace() {
        assertEquals(listOf(1, 2, 3, 4), sorted(row(1, at = 6), row(2), row(3, at = 0), row(4, at = 0)))
    }
}
