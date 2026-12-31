package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.TabFolders
import com.jwlei.nebula.data.withDrawer

// Nebula: the picked part of another launcher's drawer tabs and folders in
// the drawer's own. With the tabs, the drawer becomes that launcher's
// (DrawerGroupConverter.merged); folders alone join the drawer as it is.
// The smart folders stay, but for those the groups brought overlap
// (withSmartKept).
internal object DrawerImport {

    fun applied(
        base: LauncherPrefs,
        groups: List<ForeignGroup>?,
        pick: ImportPick?,
        phone: LayoutConverter.Phone
    ): LauncherPrefs {
        val picked = groups?.filter { !it.folder || pick == null || it.id in pick.folders }
        val (smart, own) = base.drawer.drawerGroups.partition { DrawerGroup.decode(it)?.smart == true }
        val made = when {
            picked == null -> null
            // merged would drop the smart folders: they are kept aside.
            pick == null || pick.tabs -> DrawerGroupConverter.merged(picked, own.toSet(), phone) + smart
            picked.any { it.folder } -> withFolders(picked, base.drawer.drawerGroups, phone)
            else -> null
        }
        return made?.let { withSmartKept(base, it) } ?: base
    }

    // [groups] with the smart folders the import leaves: one named as a
    // group it brought goes, as a smart folder never shadows the user's
    // (LauncherPreferences.withSmartGroups), and a folder it brought takes
    // its apps out of them, as the next pass would
    // (LauncherViewModel.regenerateSmartFolders); one left empty goes. Those
    // that go are dismissed, so no later pass brings them back.
    private fun withSmartKept(base: LauncherPrefs, groups: Set<String>): LauncherPrefs {
        val brought = (groups - base.drawer.drawerGroups).mapNotNull(DrawerGroup::decode).filterNot { it.smart }
        val claimed = brought.filter { it.type == DrawerGroupType.FOLDER }.flatMap { it.members }.toSet()
        val smart = groups.mapNotNull { encoded ->
            DrawerGroup.decode(encoded)?.takeIf { it.smart }?.let { encoded to it }
        }
        val left = smart.associate { (encoded, group) ->
            val apps = group.members - claimed
            val named = brought.any { it.name.equals(group.name, ignoreCase = true) }
            encoded to when {
                named || apps.isEmpty() -> null
                apps == group.members -> encoded
                else -> group.copy(members = apps).encode()
            }
        }
        val gone = smart.filter { (encoded, _) -> left[encoded] == null }
            .map { (_, group) -> LauncherPreferences.smartKey(group) }
        return base.withDrawer {
            copy(
                drawerGroups = groups - left.keys + left.values.filterNotNull(),
                smartFoldersDismissed = base.drawer.smartFoldersDismissed + gone
            )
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
