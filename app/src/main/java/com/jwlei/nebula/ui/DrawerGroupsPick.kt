package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.databinding.SheetAppEditBinding

// The Edit sheet's Drawer groups row for an app opened from the drawer: the
// drawer tabs and folders, ticked where the app is in one, so a long-press
// can put an app in a folder without going through the folder's Select
// apps (#169). The ticks are held until the sheet's Save, which writes only
// the groups that changed.
class DrawerGroupsPick(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val app: LaunchableApp
) {
    private val groups = listed(viewModel.drawerGroups())
    private val saved = groups.map { viewModel.isPicked(GroupPick.App(app), it) }.toBooleanArray()
    private val ticks = saved.copyOf()

    fun bind(binding: SheetAppEditBinding) {
        if (groups.isEmpty()) return
        binding.drawerGroupsRow.visibility = View.VISIBLE
        render(binding)
        val lock = SheetLock.drawer(context, viewModel)
        lock.markValue(binding.drawerGroupsRow, binding.drawerGroupsValue)
        binding.drawerGroupsRow.setOnClickListener { row ->
            lock.ask(row, context.getString(R.string.drawer_tabs_folders)) {
                showTicks { pending ->
                    pending.copyInto(ticks)
                    render(binding)
                }
            }
        }
    }

    // The tick list, one row per drawer tab and folder. Save hands back the
    // ticks; Cancel leaves everything as it was.
    private fun showTicks(onOk: (BooleanArray) -> Unit) {
        val labels = groups.map { group ->
            val type = context.getString(
                if (group.type == DrawerGroupType.TAB) R.string.group_type_tab else R.string.folder
            )
            "${group.name} · $type"
        }
        val look = PickerLook.of(context, viewModel.state.value.prefs)
        PickSheet(look, context.getString(R.string.drawer_tabs_folders), labels).many(ticks, onSave = onOk)
    }

    companion object {
        // The tick list's order, as the Drawer groups page lists them: the
        // tabs in the tab bar's order, then the folders in theirs (#571).
        // Tabs and folders share one stored order, so the drawer's own list
        // had them interleaved.
        fun listed(groups: List<DrawerGroup>): List<DrawerGroup> =
            groups.filter { it.type == DrawerGroupType.TAB } + groups.filter { it.type == DrawerGroupType.FOLDER }

        // Only for an app opened from the drawer; a private space app has
        // no drawer groups. Nebula: in a locked drawer it waits for the unlock.
        fun forSheet(
            context: Context,
            viewModel: LauncherViewModel,
            app: LaunchableApp,
            fromDrawer: Boolean,
            binding: SheetAppEditBinding
        ): DrawerGroupsPick? =
            if (!fromDrawer || app.privateSpace) null
            else DrawerGroupsPick(context, viewModel, app).also { it.bind(binding) }

        // The drawer menu's Drawer groups row (#533): the same tick list,
        // saved on OK, with no Edit sheet in between.
        fun pickNow(context: Context, viewModel: LauncherViewModel, app: LaunchableApp) {
            val pick = DrawerGroupsPick(context, viewModel, app)
            if (pick.groups.isEmpty()) return
            pick.showTicks { pending ->
                pending.copyInto(pick.ticks)
                pick.save()
            }
        }
    }

    fun save() {
        groups.indices.filter { ticks[it] != saved[it] }.forEach { i ->
            viewModel.setGroupMembership(groups[i].id, mapOf(GroupPick.App(app) to ticks[i]))
        }
    }

    private fun render(binding: SheetAppEditBinding) {
        val names = groups.indices.filter { ticks[it] }.map { groups[it].name }
        // Nebula: joined as the language joins a list (ListWords).
        binding.drawerGroupsValue.text =
            if (names.isEmpty()) context.getString(R.string.option_none) else ListWords.join(context, names)
    }
}
