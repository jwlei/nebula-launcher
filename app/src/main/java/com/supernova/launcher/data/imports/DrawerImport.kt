package com.supernova.launcher.data.imports

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.TabFolders

// Nebula: the picked part of another launcher's drawer tabs and folders in
// the drawer's own. With the tabs, the drawer becomes that launcher's
// (DrawerGroupConverter.merged); folders alone join the drawer as it is.
internal object DrawerImport {

    fun applied(
        base: LauncherPrefs,
        groups: List<ForeignGroup>?,
        pick: ImportPick?,
        phone: LayoutConverter.Phone
    ): LauncherPrefs {
        val picked = groups?.filter { !it.folder || pick == null || it.id in pick.folders }
        return when {
            picked == null -> base
            // Smart Folders go off, so no folder made here sorts the same
            // apps a second time.
            pick == null || pick.tabs -> base.copy(
                smartFolders = false,
                drawerGroups = DrawerGroupConverter.merged(picked, base.drawerGroups, phone)
            )
            picked.any { it.folder } -> base.copy(drawerGroups = withFolders(picked, base.drawerGroups, phone))
            else -> base
        }
    }

    // The folders added to the stored groups, each in the tab of the same
    // name as the one that held it there. Nothing stored is replaced: the
    // same folder, by its name and an app in common, gets the apps it lacks,
    // and one that only shares its name stays beside the new one.
    private fun withFolders(
        groups: List<ForeignGroup>,
        stored: Set<String>,
        phone: LayoutConverter.Phone
    ): Set<String> {
        val (folders, tabs) = DrawerGroupConverter.convert(groups, phone)
            .partition { it.type == DrawerGroupType.FOLDER }
        val unreadable = stored.filter { DrawerGroup.decode(it) == null }
        val here = stored.mapNotNull(DrawerGroup::decode)
        val twins = folders.mapNotNull { folder -> twin(folder, here)?.let { folder.id to it.id } }.toMap()
        // A folder that went into one already here is known by that one's id.
        fun keys(members: Set<String>) = members.map { key ->
            TabFolders.idOf(key)?.let(twins::get)?.let(TabFolders::keyOf) ?: key
        }.toSet()

        val placed = here.filter { it.type == DrawerGroupType.TAB }.flatMap { it.members }.toSet()
        val kept = here.map { group ->
            val more = if (group.type == DrawerGroupType.TAB) {
                tabs.filter { it.name.equals(group.name, ignoreCase = true) }
                    .flatMap { tab -> keys(tab.members).filter { TabFolders.idOf(it) != null && it !in placed } }
            } else {
                folders.filter { twins[it.id] == group.id }.flatMap { keys(it.members) }
            }
            group.copy(members = group.members + more)
        }
        val first = here.filter { it.type == DrawerGroupType.FOLDER && it.order != Int.MAX_VALUE }
            .maxOfOrNull { it.order + 1 } ?: 0
        val added = folders.filter { it.id !in twins }
            .mapIndexed { index, folder -> folder.copy(members = keys(folder.members), order = first + index) }
        return unreadable.toSet() + (kept + added).map { it.encode() }
    }

    private fun twin(folder: DrawerGroup, here: List<DrawerGroup>): DrawerGroup? = here.firstOrNull {
        it.type == DrawerGroupType.FOLDER && !it.smart && it.name.equals(folder.name, ignoreCase = true) &&
            it.members.any(folder.members::contains)
    }
}
