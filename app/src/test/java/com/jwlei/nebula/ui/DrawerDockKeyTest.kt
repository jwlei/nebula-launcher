package com.jwlei.nebula.ui

import com.jwlei.nebula.data.AppOverride
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrivacyPrefs
import com.jwlei.nebula.data.SwipeIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

// Nebula: the drawer dock is drawn again when what its entries resolve to
// changes, and only then (DrawerController.updateDock).
class DrawerDockKeyTest {

    private val chat = LaunchableApp(packageName = "org.chat", className = "org.chat.Main", label = "Chat")
    private val chatKey = "0/org.chat/org.chat.Main"
    private val state = LauncherUiState(apps = listOf(chat))

    private fun assertRedraws(changed: LauncherUiState) =
        assertNotEquals(DrawerDockKey.of(state, false), DrawerDockKey.of(changed, false))

    @Test
    fun anAppMadePrivateRedrawsIt() {
        assertRedraws(state.copy(prefs = LauncherPrefs(privacy = PrivacyPrefs(lockedApps = setOf(chatKey)))))
    }

    @Test
    fun anAppHiddenLeavesItsFolderSoItRedraws() {
        assertRedraws(state.copy(prefs = LauncherPrefs(privacy = PrivacyPrefs(hiddenApps = setOf(chatKey)))))
    }

    @Test
    fun anAppUninstalledRedrawsIt() {
        assertRedraws(state.copy(apps = emptyList()))
    }

    @Test
    fun anAppRenamedRedrawsIt() {
        val renamed = mapOf(chatKey to AppOverride(customLabel = "Talk"))
        assertRedraws(state.copy(model = LauncherModel(appOverrides = renamed)))
    }

    @Test
    fun theUnlockAndItsEndRedrawIt() {
        assertNotEquals(DrawerDockKey.of(state, false), DrawerDockKey.of(state, true))
    }

    // A docked folder's icon: how its preview is arranged, and whether a
    // swipe-to-open one shows it, for all folders or for one.
    @Test
    fun aFolderIconSettingRedrawsIt() {
        assertRedraws(
            state.copy(
                prefs = LauncherPrefs(folders = FolderPrefs(folderPreviewStyle = FolderPreviewStyle.FIRST_ABOVE))
            )
        )
        val larger = DrawerExtras(folderAppSize = 130).encode()
        assertRedraws(state.copy(prefs = LauncherPrefs(drawer = DrawerPrefs(drawerExtras = larger))))
        val bare = DrawerExtras(folderIconPlate = false).encode()
        assertRedraws(state.copy(prefs = LauncherPrefs(drawer = DrawerPrefs(drawerExtras = bare))))
        val preview = FolderLook(swipeIcon = SwipeIcon.PREVIEW)
        val page = DrawerExtras(folderPage = preview).encode()
        assertRedraws(state.copy(prefs = LauncherPrefs(drawer = DrawerPrefs(drawerExtras = page))))
        val own = DrawerExtras(folderLooks = mapOf("g1" to preview)).encode()
        assertRedraws(state.copy(prefs = LauncherPrefs(drawer = DrawerPrefs(drawerExtras = own))))
    }

    // A rescan that found the same apps, a page swiped: another state object,
    // the same dock.
    @Test
    fun aStateWithTheSameAppsDoesNot() {
        val again = state.copy(apps = listOf(chat.copy()), currentPage = 2)
        assertEquals(DrawerDockKey.of(state, false), DrawerDockKey.of(again, false))
    }
}
