package com.jwlei.nebula.ui.settings.groups

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.LabelOrder
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.TabFolders
import com.jwlei.nebula.ui.DrawerFolderPlace
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.allHidesFolderApps
import com.jwlei.nebula.ui.settings.DefaultTabPick
import com.jwlei.nebula.ui.settings.TabBarPage

// The Drawer groups page's list from what is stored: the tab the drawer
// opens on, the Tabs card (All among them), the Folders card, each with its New row,
// and the way to the Tab bar page;
// or, with no group yet, what tabs and folders are.
class GroupListBuilder(private val context: Context, private val viewModel: LauncherViewModel) {

    fun rows(): List<GroupListRow> {
        val groups = viewModel.drawerGroups()
        if (groups.isEmpty()) {
            return listOf(
                GroupListRow.Caption(R.string.tabs_folders_intro),
                GroupListRow.Empty(DrawerGroupType.TAB),
                GroupListRow.Empty(DrawerGroupType.FOLDER)
            )
        }
        val apps = LabelOrder.sorted(viewModel.visibleApps()) { it.label }
        val tabs = groups.filter { it.type == DrawerGroupType.TAB }
        val folders = groups.filter { it.type == DrawerGroupType.FOLDER }
        val prefs = viewModel.state.value.prefs
        val tabRows = tabs.map {
            row(it, apps, TabFolders.inTab(it, folders).size, it.id == prefs.drawer.drawerDefaultTab)
        }
        return buildList {
            if (tabs.isNotEmpty()) add(opensOn(prefs, tabs, context::getString))
            add(GroupListRow.Header(R.string.group_tabs_header))
            addAll(tabsCard(prefs, tabRows, context::getString))
            // Nebula: with one tab there is All to put it before or after.
            if (tabs.isNotEmpty()) add(GroupListRow.Caption(R.string.group_tab_hint))
            add(GroupListRow.Header(R.string.group_folders_header))
            folders.forEach { add(row(it, apps, 0, false)) }
            add(GroupListRow.Add(DrawerGroupType.FOLDER))
            if (folders.isNotEmpty()) add(GroupListRow.Caption(folderHint(prefs)))
            // Nebula: what Smart on a folder or a tab means, and what stops them.
            if (groups.any { it.smart }) add(GroupListRow.Caption(R.string.group_smart_hint))
            val noTabs = tabs.isEmpty() && !viewModel.hasWorkApps()
            add(GroupListRow.TabBar(TabBarPage.state(context, prefs, noTabs)))
        }
    }

    // "3 tabs · 2 folders", the Drawer groups row's value on the App drawer
    // page; null with no group.
    fun summary(): CharSequence? {
        val groups = viewModel.drawerGroups()
        val tabs = groups.count { it.type == DrawerGroupType.TAB }
        val folders = groups.size - tabs
        val resources = context.resources
        return listOfNotNull(
            tabs.takeIf { it > 0 }?.let { resources.getQuantityString(R.plurals.group_tabs_count, it, it) },
            folders.takeIf { it > 0 }?.let { resources.getQuantityString(R.plurals.group_folders_count, it, it) }
        ).joinToString(context.getString(R.string.separator)).ifEmpty { null }
    }

    private fun row(group: DrawerGroup, apps: List<LaunchableApp>, folders: Int, isDefault: Boolean) =
        GroupListRow.Group(
            group = group,
            members = apps.filter { viewModel.hiddenKey(it) in group.members },
            folders = folders,
            kept = keptInAll(group),
            isDefault = isDefault
        )

    // Said of a group whose apps All has too, where that is not so of every folder.
    private fun keptInAll(group: DrawerGroup): Boolean {
        val worthSaying = viewModel.keepIsAsked(group.type) || viewModel.allHidesFolderApps()
        return worthSaying && !viewModel.hidesFromAll(group) && !viewModel.hiddenByItsTab(group)
    }

    internal companion object {
        // Nebula: the tab the drawer opens on, once there is one to pick.
        fun opensOn(prefs: LauncherPrefs, tabs: List<DrawerGroup>, text: (Int) -> String): GroupListRow.DefaultTab {
            val pick = DefaultTabPick(prefs, tabs, text)
            return GroupListRow.DefaultTab(pick.label(pick.current), GroupWaits.defaultTab(prefs))
        }

        // Nebula: the Tabs card: the tabs with All in its place among them,
        // and New tab.
        fun tabsCard(
            prefs: LauncherPrefs,
            tabs: List<GroupListRow.Group>,
            text: (Int) -> String
        ): List<GroupListRow> {
            val pick = DefaultTabPick(prefs, tabs.map { it.group }, text)
            val allTab = DrawerExtras.of(prefs).allTab
            val all = GroupListRow.All(
                tab = allTab,
                name = DrawerTabSet.allName(prefs, text),
                hidden = DrawerTabSet.hidesAll(prefs, groups = tabs.isNotEmpty()),
                isDefault = tabs.isNotEmpty() && pick.onAll
            )
            return buildList {
                addAll(tabs)
                add(allTab.placeAmong(tabs.map { it.id }), all)
                add(GroupListRow.Add(DrawerGroupType.TAB))
            }
        }

        // Nebula: the folders keep this page's order in the drawer's list
        // unless Folder placement puts each at its letter there.
        fun folderHint(prefs: LauncherPrefs): Int {
            val outside = setOf(DrawerFolderPlace.TOP, DrawerFolderPlace.BOTTOM)
            val atLetters = DrawerFolderPlace.of(prefs) !in outside &&
                DrawerLetters.lettered(prefs) && prefs.drawer.drawerSort != DrawerSort.CUSTOM
            return if (atLetters) R.string.group_folder_letter_hint else R.string.group_folder_hint
        }
    }
}
