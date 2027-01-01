package com.jwlei.nebula.data

// Nebula: what the All list leaves to the drawer's folders. Beside other tabs
// All is the one place with every app, so a folder takes none out of it, on
// whatever list the folder is; only a tab set to keep its apps to itself does,
// with the folders on it. With no other tab the drawer is that one list, and a
// folder tidies it: its apps are in it alone, unless it is set to keep them in
// the list too. Pure, for tests.
object AllList {

    // The members of the folders whose apps are left out. tabs: there are
    // tabs beside All. leaves: a group's own switch takes its apps out.
    fun leftToFolders(groups: List<DrawerGroup>, tabs: Boolean, leaves: (DrawerGroup) -> Boolean): Set<String> {
        val folders = groups.filter { it.type == DrawerGroupType.FOLDER }
        val closing = if (tabs) {
            val alone = groups.filter { it.type == DrawerGroupType.TAB && leaves(it) }
            val ids = alone.flatMap { TabFolders.inTab(it, folders) }
                .flatMapTo(mutableSetOf()) { TabFolders.nestedIds(it, folders) + it.id }
            folders.filter { it.id in ids }
        } else {
            folders
        }
        return closing.filter(leaves).flatMapTo(mutableSetOf()) { it.members }
    }
}
