package com.jwlei.nebula.data

// Nebula: which of the drawer's lists show an app or a folder (by its member
// key), and why All leaves one out. Of the groups as they are stored, or as
// ticks not saved yet would have them (with). Pure, for tests.
class DrawerPlaces(private val groups: List<DrawerGroup>, private val rules: Rules) {

    // tabBar: it is shown, without which no tab can be reached. allHidden: Hide
    // the All tab is in force. allHidesFolders, allHidesFolderApps: All shows no
    // folders, and leaves out the apps in them.
    data class Rules(
        val tabBar: Boolean,
        val allHidden: Boolean,
        val allHidesFolders: Boolean,
        val allHidesFolderApps: Boolean
    )

    // What there is to say of All. LeftOut: by this tab or folder.
    sealed interface InAll {
        data object Only : InAll
        data object Too : InAll
        data class LeftOut(val by: String) : InAll

        // Out of sight: in neither All nor anything a tab leads to.
        data object Nowhere : InAll
    }

    private val folders = groups.filter { it.type == DrawerGroupType.FOLDER }
    private val tabs = groups.filter { it.type == DrawerGroupType.TAB && rules.tabBar }
    private val reachable = tabs + folders

    // The tabs that take what they hold out of All.
    private val closedTabs = tabs.filter(::leavesMainList)

    private val closedFolders: List<DrawerGroup> by lazy {
        AllList.closing(groups, tabs.isNotEmpty()) {
            // With All's folders hidden, the apps in one on no tab stay in All.
            val reached = !rules.allHidesFolders || it.type == DrawerGroupType.TAB || FolderPlaces.onTab(it, groups)
            reached && AllList.hides(it, tabs.isNotEmpty(), rules.allHidesFolderApps)
        }
    }

    // What the closed tabs hold, apps and folders.
    val isolated: Set<String> get() = closedTabs.flatMapTo(mutableSetOf()) { it.members }

    // The apps All has in its folders alone.
    val leftToFolders: Set<String> get() = closedFolders.flatMapTo(mutableSetOf()) { it.members }

    // Everything All leaves out, a folder inside another too.
    val offMainList: Set<String> get() = isolated + leftToFolders + TabFolders.nestedKeys(folders, ::leavesMainList)

    private fun leavesMainList(group: DrawerGroup) = AllList.hides(group, tabs = false, byAll = false)

    private fun leftOutBy(key: String): DrawerGroup? =
        (closedTabs + closedFolders).firstOrNull { key in it.members }
            ?: folders.firstOrNull { TabFolders.idOf(key) != null && key in it.members && leavesMainList(it) }

    private fun showsInAll(key: String): Boolean {
        val noFolder = rules.allHidesFolders && TabFolders.idOf(key) != null
        return !rules.allHidden && !noFolder && key !in offMainList
    }

    private fun onTab(key: String): Boolean = tabs.any { key in it.members } ||
        tabs.isNotEmpty() && folders.any { key in it.members && FolderPlaces.onTab(it, groups) }

    // Null where there is nothing to say: All is hidden, or shows no folders,
    // and a tab leads to it.
    fun inAll(key: String): InAll? {
        val out = leftOutBy(key).takeUnless { rules.allHidden }
        return when {
            showsInAll(key) -> if (reachable.any { key in it.members }) InAll.Too else InAll.Only
            out != null -> InAll.LeftOut(out.name)
            onTab(key) -> null
            else -> InAll.Nowhere
        }
    }

    // Where a folder shows now: All, by the name given, then each tab and
    // folder it is in, by its path. Empty for one that shows nowhere.
    fun of(folder: DrawerGroup, allName: String): List<String> =
        listOfNotNull(allName.takeIf { showsInAll(TabFolders.keyOf(folder.id)) }) +
            FolderPlaces.paths(folder, reachable)

    // What a folder holds, once it is deleted: the lists that show it, All by
    // the name given, and whether some of it is then in none.
    data class Left(val lists: List<String>, val someNowhere: Boolean)

    fun afterDeleting(folder: DrawerGroup, allName: String): Left {
        val after = DrawerPlaces(TabFolders.forgotten(groups.filterNot { it.id == folder.id }, folder.id), rules)
        val shown = folder.members.map { after.listOf(it, allName) }
        return Left(shown.filterNotNull().distinct(), someNowhere = null in shown)
    }

    // The list that shows it: All, else the tab or folder it is in.
    private fun listOf(key: String, allName: String): String? = when (val all = inAll(key)) {
        InAll.Only, InAll.Too -> allName
        is InAll.LeftOut -> all.by
        InAll.Nowhere -> null
        null -> reachable.firstOrNull { key in it.members }?.name
    }

    // The same with a key in exactly these groups, by their ids.
    fun with(key: String, holders: Set<String>): DrawerPlaces = DrawerPlaces(
        groups.map { it.copy(members = if (it.id in holders) it.members + key else it.members - key) }, rules
    )
}
