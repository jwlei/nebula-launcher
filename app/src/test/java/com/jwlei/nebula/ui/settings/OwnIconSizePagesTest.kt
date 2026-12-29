package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import kotlin.test.Test
import kotlin.test.assertEquals

// Which pages the Icons and labels page's Icon size says it does not change.
class OwnIconSizePagesTest {

    private val following = LauncherPrefs(
        dock = DockPrefs(
            dockEnabled = true,
            dockMatchDesktop = true
        ),
        drawer = DrawerPrefs(
            drawerMatchDesktop = true
        ),
        folderMatchDesktop = true
    )

    @Test
    fun noneWhileAllFollowTheHomeScreen() {
        assertEquals(emptyList(), ownIconSizePages(following))
    }

    @Test
    fun eachWithASizeOfItsOwnIsNamed() {
        val own = following
            .copy(folderMatchDesktop = false)
            .withDock { copy(dockMatchDesktop = false) }
            .withDrawer { copy(drawerMatchDesktop = false) }

        assertEquals(
            listOf(R.string.settings_section_dock, R.string.settings_section_drawer, R.string.settings_section_folders),
            ownIconSizePages(own)
        )
    }

    @Test
    fun aDockThatIsOffIsNotNamed() {
        assertEquals(emptyList(), ownIconSizePages(following.withDock {
            copy(dockEnabled = false, dockMatchDesktop = false)
        }))
    }
}
