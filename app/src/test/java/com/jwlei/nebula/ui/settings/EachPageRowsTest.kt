package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelOverride
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What Icons and labels says of each page's labels and icon size.
class EachPageRowsTest {

    private val shown = LauncherPrefs(
        labels = LabelPrefs(
            showLabels = true
        ),
        dock = DockPrefs(
            dockEnabled = true,
            dockLabels = true
        ),
        drawer = DrawerPrefs(
            drawerLabels = true
        ),
        folders = FolderPrefs(
            folderLabels = true
        )
    )

    private fun page(title: Int) = EachPageRows.PAGES.first { it.title == title }

    private fun state(title: Int, prefs: LauncherPrefs) = EachPageRows.state(page(title), prefs)

    @Test
    fun offFollowingOrItsOwn() {
        val dock = R.string.settings_section_dock
        assertEquals(R.string.page_labels_here, state(dock, shown))
        assertEquals(R.string.page_labels_off, state(dock, shown.withDock { copy(dockLabels = false) }))
        val own = shown.withLabels { copy(labelConfig = LabelConfig(dock = LabelOverride(size = 14)).encode()) }
        assertEquals(R.string.page_labels_own, state(dock, own))
        assertEquals(R.string.page_labels_here, state(R.string.settings_section_home, own))
    }

    // Search's results are the app drawer's until Search has Custom labels.
    @Test
    fun searchGoesByTheDrawerUntilItHasItsOwn() {
        val search = R.string.settings_section_search
        assertEquals(R.string.page_labels_here, state(search, shown))
        val drawer = shown.withLabels { copy(labelConfig = LabelConfig(drawer = LabelOverride(size = 14)).encode()) }
        assertEquals(R.string.page_labels_own, state(search, drawer))
        val own = shown.withLabels { copy(labelConfig = LabelConfig(search = LabelOverride(size = 14)).encode()) }
        assertEquals(R.string.page_labels_own, state(search, own))
    }

    @Test
    fun anIconSizeIsNamedOnlyWhereItIsThePagesOwn() {
        val dock = page(R.string.settings_section_dock)
        assertNull(dock.size(shown.withDock { copy(dockMatchDesktop = true, dockIconScale = 0.9f) }))
        assertEquals(90, dock.size(shown.withDock { copy(dockMatchDesktop = false, dockIconScale = 0.9f) }))
    }
}
