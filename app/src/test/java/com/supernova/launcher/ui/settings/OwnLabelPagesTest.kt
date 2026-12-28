package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

// Which pages Icons and labels says its labels do not reach.
class OwnLabelPagesTest {

    private val own = LabelOverride(size = 14)
    private val shown = LauncherPrefs(
        showLabels = true, dockEnabled = true, dockLabels = true, drawerLabels = true, folderLabels = true
    )

    private fun LauncherPrefs.with(config: LabelConfig) = copy(labelConfig = config.encode())

    @Test
    fun noneWhileAllFollow() {
        assertEquals(emptyList(), ownLabelPages(shown))
        assertEquals(emptyList(), ownLabelPages(shown.with(LabelConfig(dock = own.copy(off = true)))))
    }

    @Test
    fun eachWithLabelsOfItsOwnIsNamed() {
        assertEquals(
            listOf(
                R.string.settings_section_home, R.string.settings_section_dock, R.string.settings_section_drawer,
                R.string.settings_section_folders, R.string.settings_section_search
            ),
            ownLabelPages(shown.with(LabelConfig(own, own, own, own, own)))
        )
    }

    // Its results are the app drawer's until it has labels of its own.
    @Test
    fun searchIsNamedWithItsOwnOrTheDrawersOwn() {
        assertEquals(listOf(R.string.settings_section_search), ownLabelPages(shown.with(LabelConfig(search = own))))
        assertEquals(
            listOf(R.string.settings_section_drawer, R.string.settings_section_search),
            ownLabelPages(shown.with(LabelConfig(drawer = own)))
        )
    }

    @Test
    fun aPageThatShowsNoLabelsIsNotNamed() {
        val all = shown.with(LabelConfig(dock = own, folder = own, home = own))

        assertEquals(
            emptyList(), ownLabelPages(all.copy(showLabels = false, dockEnabled = false, folderLabels = false))
        )
    }

    @Test
    fun searchByIndexIsNamedOnlyWithALayoutOfItsOwn() {
        val prefs = shown.with(LabelConfig(index = own))
        val laidOut = SurfaceSpacing.with(prefs, SurfaceId.INDEX) { it.copy(apps = IndexApps(own = true)) }

        assertEquals(emptyList(), ownLabelPages(prefs))
        assertEquals(listOf(R.string.action_index_search), ownLabelPages(laidOut))
    }
}
