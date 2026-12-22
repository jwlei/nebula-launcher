package com.supernova.launcher.ui

import com.supernova.launcher.data.AppOverride
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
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
        assertRedraws(state.copy(prefs = LauncherPrefs(lockedApps = setOf(chatKey))))
    }

    @Test
    fun anAppHiddenLeavesItsFolderSoItRedraws() {
        assertRedraws(state.copy(prefs = LauncherPrefs(hiddenApps = setOf(chatKey))))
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

    // A rescan that found the same apps, a page swiped: another state object,
    // the same dock.
    @Test
    fun aStateWithTheSameAppsDoesNot() {
        val again = state.copy(apps = listOf(chat.copy()), currentPage = 2)
        assertEquals(DrawerDockKey.of(state, false), DrawerDockKey.of(again, false))
    }
}
