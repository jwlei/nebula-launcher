package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// Which pages the Icons and labels page's Icon size says it does not change.
class OwnIconSizePagesTest {

    private val following = LauncherPrefs(
        dockEnabled = true, dockMatchDesktop = true, drawerMatchDesktop = true, folderMatchDesktop = true
    )

    @Test
    fun noneWhileAllFollowTheHomeScreen() {
        assertEquals(emptyList(), ownIconSizePages(following))
    }

    @Test
    fun eachWithASizeOfItsOwnIsNamed() {
        val own = following.copy(dockMatchDesktop = false, drawerMatchDesktop = false, folderMatchDesktop = false)

        assertEquals(
            listOf(R.string.settings_section_dock, R.string.settings_section_drawer, R.string.settings_section_folders),
            ownIconSizePages(own)
        )
    }

    @Test
    fun aDockThatIsOffIsNotNamed() {
        assertEquals(emptyList(), ownIconSizePages(following.copy(dockEnabled = false, dockMatchDesktop = false)))
    }
}
