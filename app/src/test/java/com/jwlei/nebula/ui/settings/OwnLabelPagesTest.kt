package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

// Which pages Icons and labels says its labels do not reach.
class OwnLabelPagesTest {

    private val own = LabelOverride(size = 14)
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

    private fun LauncherPrefs.with(config: LabelConfig) = withLabels { copy(labelConfig = config.encode()) }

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
            emptyList(), ownLabelPages(all
                .withLabels { copy(showLabels = false) }
                .withDock { copy(dockEnabled = false) }
                .withFolders { copy(folderLabels = false) })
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
