package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withApp
import com.jwlei.nebula.ui.PopupExtraRow
import kotlin.test.Test
import kotlin.test.assertEquals

class MenuItemRowTest {

    private val apart = LauncherPrefs().withApp { copy(oneLock = false) }
    private val one = LauncherPrefs().withApp { copy(oneLock = true) }

    @Test
    fun theLockIsNamedAsInTheMenu() {
        val lock = MenuItemRow(PopupExtraRow.DRAWER_LOCK) {}

        assertEquals(R.string.lock_drawer_order, lock.name(apart))
        assertEquals(R.string.lock_both, lock.name(one))
    }

    @Test
    fun oneLockRenamesNoOtherRow() {
        val others = (PopupExtraRow.entries - PopupExtraRow.DRAWER_LOCK).map { MenuItemRow(it) {} }

        assertEquals(others.map { it.title }, others.map { it.name(one) })
    }
}
