package com.supernova.launcher.ui.settings.groups

import android.content.res.ColorStateList
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.PageGroupEditBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.setAllTabName
import com.supernova.launcher.ui.settings.DefaultTabPick
import com.supernova.launcher.ui.settings.NeededRow

// Nebula: the All tab's own page: its name, its tab icon, whether the drawer
// opens on it and whether the bar leaves it out. A page beside GroupEditPage
// and not a case of it, which is written around one DrawerGroup: All is none
// (AllTab), so its page picks no apps, has no type to change and deletes
// nothing.
internal class AllTabPage(
    binding: PageGroupEditBinding,
    viewModel: LauncherViewModel,
    private val icons: GroupIcons,
    private val actions: Actions
) : EditPage(binding, viewModel, actions.showNeeded) {

    // What the page hands back to the pane that shows it.
    class Actions(
        // The name All goes by from here on.
        val renamed: (String) -> Unit,
        val editIcon: () -> Unit,
        val pickDefault: () -> Unit,
        val showNeeded: (NeededRow) -> Unit
    )

    // Its own name as stored, "" for the phone language's.
    private var name = ""

    init {
        // These views have the same ids as the group page's beside them, and
        // Android saves by id: after a recreate one page would show the other's.
        binding.root.isSaveFromParentEnabled = false
        leaveOutGroupParts()
        // Empty is a name here too: the language's own word, shown as a hint.
        binding.groupNameLayout.hint = binding.root.context.getString(R.string.edit_name)
        binding.groupNameLayout.isExpandedHintEnabled = false
        binding.groupNameLayout.placeholderText = binding.root.context.getString(R.string.drawer_all)
        binding.groupIconLabel.setText(R.string.group_tab_icon)
        binding.groupIconPreview.imageTintList = ColorStateList.valueOf(binding.groupIconLabel.currentTextColor)
        wireControls()
    }

    private fun leaveOutGroupParts() = listOf(
        binding.groupTypeLabel, binding.groupType, binding.groupTypeHint, binding.groupPlaceRow,
        binding.groupAppsHeader, binding.groupAppsCard,
        binding.groupKeep.root, binding.groupKeepDivider, binding.groupHideLabel.root,
        binding.groupDelete
    ).forEach { it.isVisible = false }

    private fun wireControls() {
        binding.groupIconButton.setOnClickListener { actions.editIcon() }
        binding.groupResetOrder.setOnClickListener { askResetOrder(null) }
        val default = binding.groupDefault
        // All is the default for want of another, so there is nothing to turn
        // it off to: a tap then asks which tab instead.
        wireToggle(
            default, R.string.drawer_default_tab, R.string.group_default_tab_summary,
            tap = { if (default.settingSwitch.isChecked) actions.pickDefault() else default.settingSwitch.toggle() }
        ) {
            viewModel.set(Pref.drawerDefaultTab, DefaultTabPick.ALL)
        }
        binding.groupHideAllRow.isVisible = true
        wireToggle(binding.groupHideAll, R.string.drawer_hide_all_tab, R.string.drawer_hide_all_tab_about) {
            viewModel.set(Pref.drawerHideAllTab, it)
        }
    }

    fun bind() = sync {
        val prefs = viewModel.state.value.prefs
        val all = DrawerExtras.of(prefs).allTab
        name = all.name
        if (!typing()) typedName = name
        binding.groupIconPreview.setImageDrawable(icons.allTab(all))
        binding.groupResetOrder.isVisible = viewModel.hasDrawerOrder(null)
        // As on the App drawer page: neither means anything until there is a
        // tab to open on, or to show, instead of All.
        binding.groupOptionsCard.isVisible = viewModel.drawerTabGroups().isNotEmpty()
        binding.groupDefault.settingSwitch.isChecked = DefaultTabPick.of(binding.root.context, viewModel).onAll
        binding.groupHideAll.settingSwitch.isChecked = prefs.drawerHideAllTab
        // While there is a group tab.
        waitFor(
            binding.groupDefault, GroupWaits.defaultAll(prefs, groups = true), R.string.group_default_tab_summary
        )
        waitFor(binding.groupHideAll, GroupWaits.hideAll(prefs), R.string.drawer_hide_all_tab_about)
        bindDock(null)
    }

    // An empty name, or the language's own word, leaves the field empty.
    override fun commitName() {
        val typed = typedName.trim()
        val stored = if (typed == name) name else viewModel.setAllTabName(typed)
        typedName = stored
        if (stored == name) return
        name = stored
        actions.renamed(stored.ifEmpty { binding.root.context.getString(R.string.drawer_all) })
    }
}
