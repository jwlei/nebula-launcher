package com.jwlei.nebula.data

import kotlinx.serialization.Serializable

// Nebula: what the user made of the drawer's All tab: its name, its icon and
// its place among the group tabs. It is no DrawerGroup: it lists what the
// other tabs left, and can't be deleted or turned into a folder.
@Serializable
data class AllTab(
    // Empty is the phone language's "All" (DrawerTabSet.allName).
    val name: String = "",
    // The ids of the group tabs that stand before it; with none it is first,
    // as it was before it could be moved. Ids and not an index, which every
    // edit of the groups would have to mend: a tab deleted or turned into a
    // folder on either side leaves All between the neighbours it had. An id
    // with no tab counts for nothing, and is right again once Undo brings
    // the tab back.
    val before: Set<String> = emptySet(),
    // Its picked icon, as DrawerGroup has one.
    val iconPack: String? = null,
    val iconName: String? = null,
    val iconBase64: String? = null,
    val iconRaw: Boolean = false,
    // Where its list has the folders (ui/AllFolders).
    val folders: com.jwlei.nebula.ui.AllFolders = com.jwlei.nebula.ui.AllFolders.AS_SET,
    // Beside tabs: the apps in folders are left out of its list, but for the
    // folders set otherwise (DrawerGroup.hideInAll). On for a drawer from
    // before there was a choice (FolderAppsMove).
    val hidesFolderApps: Boolean = false
) {
    val hasCustomIcon: Boolean get() = iconName != null || !iconBase64.isNullOrEmpty()

    // How many of these group tabs, by id, stand before All.
    fun placeAmong(tabs: List<String>): Int = tabs.count { it in before }

    // Where a drag left it: order is the tabs' ids as they now stand, All's
    // own (ID) among them. An order without All, as when it is hidden, says
    // nothing about its place.
    fun withOrder(order: List<String>): AllTab =
        if (ID in order) copy(before = order.takeWhile { it != ID }.toSet()) else this

    // The name typed for it. standard, the phone language's, is no name of
    // its own: kept as one, it would stay in that language after a change.
    fun named(typed: String, standard: String): AllTab = copy(name = if (typed == standard) "" else typed)

    // All null takes the picked icon off.
    fun withIcon(pack: String?, name: String?, photo: String?, raw: Boolean = false): AllTab =
        copy(iconPack = pack, iconName = name, iconBase64 = photo, iconRaw = raw)

    companion object {
        // All's entry in a list of tab ids. No group can have it: a group is
        // stored with '|' between its fields (DrawerGroup.encode).
        const val ID = "|all"

        // The group tabs of such a list, in its order.
        fun groupsIn(order: List<String>): List<String> = order.filter { it != ID }
    }
}
