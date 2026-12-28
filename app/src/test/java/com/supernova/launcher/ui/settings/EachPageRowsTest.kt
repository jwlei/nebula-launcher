package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelOverride
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What Icons and labels says of each page's labels and icon size.
class EachPageRowsTest {

    private val shown = LauncherPrefs(
        showLabels = true, dockEnabled = true, dockLabels = true, drawerLabels = true, folderLabels = true
    )

    private fun page(title: Int) = EachPageRows.PAGES.first { it.title == title }

    private fun state(title: Int, prefs: LauncherPrefs) = EachPageRows.state(page(title), prefs)

    @Test
    fun offFollowingOrItsOwn() {
        val dock = R.string.settings_section_dock
        assertEquals(R.string.page_labels_here, state(dock, shown))
        assertEquals(R.string.page_labels_off, state(dock, shown.copy(dockLabels = false)))
        val own = shown.copy(labelConfig = LabelConfig(dock = LabelOverride(size = 14)).encode())
        assertEquals(R.string.page_labels_own, state(dock, own))
        assertEquals(R.string.page_labels_here, state(R.string.settings_section_home, own))
    }

    // Search's results are the app drawer's until Search has Custom labels.
    @Test
    fun searchGoesByTheDrawerUntilItHasItsOwn() {
        val search = R.string.settings_section_search
        assertEquals(R.string.page_labels_here, state(search, shown))
        val drawer = shown.copy(labelConfig = LabelConfig(drawer = LabelOverride(size = 14)).encode())
        assertEquals(R.string.page_labels_own, state(search, drawer))
        val own = shown.copy(labelConfig = LabelConfig(search = LabelOverride(size = 14)).encode())
        assertEquals(R.string.page_labels_own, state(search, own))
    }

    @Test
    fun anIconSizeIsNamedOnlyWhereItIsThePagesOwn() {
        val dock = page(R.string.settings_section_dock)
        assertNull(dock.size(shown.copy(dockMatchDesktop = true, dockIconScale = 0.9f)))
        assertEquals(90, dock.size(shown.copy(dockMatchDesktop = false, dockIconScale = 0.9f)))
    }
}
