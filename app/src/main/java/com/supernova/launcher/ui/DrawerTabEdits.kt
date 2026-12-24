package com.supernova.launcher.ui

import android.app.Application
import com.supernova.launcher.R
import com.supernova.launcher.data.AllTab
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup

// Nebula: the edits of a drawer tab that All takes too, though it is no group
// (AllTab). Their order is LauncherViewModel.arrangeTabs.

// All's name as typed; empty, or the phone language's own word for it, goes
// back to that word. Returns the name stored, "" for none.
internal fun LauncherViewModel.setAllTabName(typed: String): String {
    val standard = getApplication<Application>().getString(R.string.drawer_all)
    val named = DrawerExtras.of(state.value.prefs).allTab.named(groupName(typed), standard)
    editDrawerExtras { copy(allTab = allTab.copy(name = named.name)) }
    return named.name
}

// A tab's picked icon: a group's by its id, or All's (AllTab.ID). With no
// pack icon and no photo the tab is back to the glyph it has by itself.
internal fun LauncherViewModel.setTabIcon(
    tab: String,
    pack: String? = null,
    name: String? = null,
    photo: String? = null,
    raw: Boolean = false
) {
    if (tab == AllTab.ID) {
        editDrawerExtras { copy(allTab = allTab.withIcon(pack, name, photo, raw)) }
    } else {
        // setGroupIcon reads nothing but the icon off the group it is given.
        val icon = DrawerGroup("", emptySet(), iconPack = pack, iconName = name, iconBase64 = photo, iconRaw = raw)
        setGroupIcon(tab, icon)
    }
}
