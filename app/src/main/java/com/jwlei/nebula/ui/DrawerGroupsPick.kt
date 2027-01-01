package com.jwlei.nebula.ui

import android.content.Context
import androidx.core.view.isVisible
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.databinding.SheetAppEditBinding

// Which drawer tabs and folders an app is in (ShownInPick), from its Edit page
// and from its menu in the drawer, so a long-press can put an app in a folder
// without going through the folder's Select apps (#169).
object DrawerGroupsPick {

    // The list's order, as the Drawer groups page lists them: the
    // tabs in the tab bar's order, then the folders in theirs (#571).
    // Tabs and folders share one stored order, so the drawer's own list
    // had them interleaved.
    fun listed(groups: List<DrawerGroup>): List<DrawerGroup> =
        groups.filter { it.type == DrawerGroupType.TAB } + groups.filter { it.type == DrawerGroupType.FOLDER }

    // The Edit page's Shown in row. Only for an app opened from the drawer; a
    // private space app has no drawer groups. Nebula: in a locked drawer it
    // waits for the unlock.
    fun forSheet(
        context: Context,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        fromDrawer: Boolean,
        binding: SheetAppEditBinding
    ) {
        val groups = viewModel.drawerGroups()
        if (!fromDrawer || app.privateSpace || groups.isEmpty()) return
        listOf(binding.drawerLabel, binding.drawerCard, binding.drawerGroupsRow).forEach { it.isVisible = true }
        val pick = ShownInPick(context, viewModel, GroupPick.App(app), listed(groups))
        fun render() {
            binding.drawerGroupsValue.text = pick.value()
        }
        render()
        val lock = SheetLock(context, viewModel)
        lock.mark(binding.drawerGroupsRow, binding.drawerGroupsEnd)
        binding.drawerGroupsRow.setOnClickListener { row -> lock.ask(row) { pick.show(::render) } }
    }

    // The drawer menu's Drawer groups row (#533): the same list, with no Edit
    // page in between.
    fun pickNow(context: Context, viewModel: LauncherViewModel, app: LaunchableApp) =
        ShownInPick(context, viewModel, GroupPick.App(app), listed(viewModel.drawerGroups())).show()
}
