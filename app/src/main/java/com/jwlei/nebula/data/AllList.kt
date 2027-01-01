package com.jwlei.nebula.data

// Nebula: what the All list leaves to the drawer's folders. Beside other tabs
// All has every app, those in folders too, unless its own switch leaves those
// out (AllTab.hidesFolderApps). A folder can be set otherwise than that, and a
// tab that hides its apps takes its folders' with them. With no other tab the drawer is
// that one list, and a folder tidies it: its apps are in it alone, unless it is
// set to keep them in the list too. Pure, for tests.
object AllList {

    // Whether a group's own switch takes its apps out of All. tabs: there are
    // tabs beside All. byAll: All's switch, which a folder beside tabs goes by
    // until set otherwise. Until chosen, a folder's leave where there are no
    // tabs, and a tab's stay.
    fun hides(group: DrawerGroup, tabs: Boolean, byAll: Boolean): Boolean {
        val folder = group.type == DrawerGroupType.FOLDER
        return if (folder && tabs) group.hideInAll ?: byAll else group.keepInMain?.not() ?: folder
    }

    // The members of the folders whose apps are left out. hides: as above.
    fun leftToFolders(groups: List<DrawerGroup>, tabs: Boolean, hides: (DrawerGroup) -> Boolean): Set<String> =
        closing(groups, tabs, hides).flatMapTo(mutableSetOf()) { it.members }

    // Those folders.
    fun closing(groups: List<DrawerGroup>, tabs: Boolean, hides: (DrawerGroup) -> Boolean): List<DrawerGroup> {
        val folders = groups.filter { it.type == DrawerGroupType.FOLDER }
        val own = folders.filter(hides)
        val ids = if (tabs) withInner(own, folders) + onHidingTabs(groups, hides) else own.map { it.id }.toSet()
        return folders.filter { it.id in ids }
    }

    // The folders on a tab that hides its apps from All, which takes theirs
    // out with its own, whatever they are set to.
    fun onHidingTabs(groups: List<DrawerGroup>, hides: (DrawerGroup) -> Boolean): Set<String> {
        val folders = groups.filter { it.type == DrawerGroupType.FOLDER }
        val tabs = groups.filter { it.type == DrawerGroupType.TAB && hides(it) }
        return withInner(tabs.flatMap { TabFolders.inTab(it, folders) }, folders)
    }

    // Their ids, and those of the folders inside them.
    private fun withInner(outer: List<DrawerGroup>, folders: List<DrawerGroup>): Set<String> =
        outer.flatMapTo(mutableSetOf()) { TabFolders.nestedIds(it, folders) + it.id }
}
