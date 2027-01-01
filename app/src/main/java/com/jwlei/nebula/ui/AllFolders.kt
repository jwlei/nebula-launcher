package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import kotlinx.serialization.Serializable

// Nebula: where the All list has its folders (AllTab.folders), apart from the
// drawer's other tabs, which go by Folder placement (DrawerFolderPlace).
@Serializable
enum class AllFolders {
    // As the other tabs.
    AS_SET,
    TOP,
    BOTTOM,

    // None shown. Only beside tabs, where All has their apps all the same
    // (AllList): without any, the apps in them would be nowhere.
    HIDDEN;

    companion object {
        fun offered(besideTabs: Boolean): List<AllFolders> = entries.filter { it != HIDDEN || besideTabs }

        // The one in force.
        fun of(prefs: LauncherPrefs, besideTabs: Boolean): AllFolders =
            DrawerExtras.of(prefs).allTab.folders.takeIf { it in offered(besideTabs) } ?: AS_SET

        // The prefs All's list goes by, as DrawerTabOrder.over has a tab's.
        fun over(prefs: LauncherPrefs): LauncherPrefs = when (DrawerExtras.of(prefs).allTab.folders) {
            TOP -> DrawerFolderPlace.with(prefs, DrawerFolderPlace.TOP)
            BOTTOM -> DrawerFolderPlace.with(prefs, DrawerFolderPlace.BOTTOM)
            AS_SET, HIDDEN -> prefs
        }
    }
}

// Nebula: stores where All has its folders.
internal fun LauncherViewModel.setAllFolders(folders: AllFolders) =
    editDrawerExtras { copy(allTab = allTab.copy(folders = folders)) }

// Nebula: All's switch for the apps in folders (AllTab.hidesFolderApps).
internal fun LauncherViewModel.allHidesFolderApps(): Boolean =
    DrawerExtras.of(state.value.prefs).allTab.hidesFolderApps

internal fun LauncherViewModel.setAllHidesFolderApps(hide: Boolean) =
    editDrawerExtras { copy(allTab = allTab.copy(hidesFolderApps = hide)) }
