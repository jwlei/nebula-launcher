package com.jwlei.nebula.ui.settings.groups

import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.databinding.PageGroupEditBinding
import com.jwlei.nebula.ui.AllFolders
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PickSheet
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.setAllFolders
import com.jwlei.nebula.ui.setAllHidesFolderApps
import com.jwlei.nebula.ui.setAllTabName
import com.jwlei.nebula.ui.settings.EnumLabels
import com.jwlei.nebula.ui.settings.NeededRow

// Nebula: the All tab's own page: its tab icon and name, where its list has
// the folders, whether it has the apps in them, and whether the bar leaves it out. A page beside GroupEditPage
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
        wireControls()
    }

    private fun leaveOutGroupParts() = listOf(
        binding.groupAppsHeader, binding.groupAppsCard,
        binding.groupHideInTab.root,
        binding.groupLookLabel, binding.groupLookCard, binding.groupEndCard
    ).forEach { it.isVisible = false }

    private fun wireControls() {
        binding.groupIconButton.setOnClickListener { actions.editIcon() }
        binding.groupPlaceTitle.setText(R.string.folder_place)
        binding.groupPlaceButton.setOnClickListener { pickFolders() }
        binding.groupResetOrder.setOnClickListener { askResetOrder(null) }
        wireToggle(binding.groupHideInAll, R.string.all_hide_folder_apps, R.string.all_hide_folder_apps_about) {
            viewModel.setAllHidesFolderApps(it)
        }
        wireToggle(binding.groupHideAll, R.string.drawer_hide_all_tab, R.string.drawer_hide_all_tab_about) {
            viewModel.set(Pref.drawerHideAllTab, it)
        }
    }

    fun bind() = sync {
        val prefs = viewModel.state.value.prefs
        val all = DrawerExtras.of(prefs).allTab
        name = all.name
        if (!typing()) typedName = name
        binding.showIcon(icons.allTab(all), R.string.group_tab_icon, glyph = true)
        bindFolders(prefs)
        // Without tabs beside it, All is the one list, and a folder's own
        // switch says it.
        binding.groupHideInAll.root.isVisible =
            viewModel.allBesideTabs() && viewModel.drawerFolderGroups().isNotEmpty()
        binding.groupHideInAll.settingSwitch.isChecked = all.hidesFolderApps
        binding.groupResetOrder.isVisible = viewModel.hasDrawerOrder(null)
        // As on the Tab bar page: it means nothing until there is a tab to
        // show instead of All.
        binding.groupHideAll.root.isVisible = viewModel.drawerTabGroups().isNotEmpty()
        binding.showWhere()
        binding.groupHideAll.settingSwitch.isChecked = prefs.drawer.drawerHideAllTab
        waitFor(binding.groupHideAll, GroupWaits.hideAll(prefs), R.string.drawer_hide_all_tab_about)
        bindDock(null)
    }

    // While there are any. Dragged, they are where they were put: then only
    // hiding them does anything, and the row says so.
    private fun bindFolders(prefs: LauncherPrefs) {
        val context = binding.root.context
        val folders = AllFolders.of(prefs, viewModel.allBesideTabs())
        val dragged = prefs.drawer.drawerSort == DrawerSort.CUSTOM && viewModel.hasDrawerOrder(null)
        val waits = R.string.needs_sort_not_custom.takeIf { dragged && folders != AllFolders.HIDDEN }
        binding.groupPlaceButton.isVisible = viewModel.drawerFolderGroups().isNotEmpty()
        binding.groupPlaceValue.text =
            listOfNotNull(EnumLabels.of(folders), waits).joinToString("\n") { context.getString(it) }
    }

    private fun pickFolders() {
        val context = binding.root.context
        val prefs = viewModel.state.value.prefs
        val besideTabs = viewModel.allBesideTabs()
        val offered = AllFolders.offered(besideTabs)
        val labels = offered.map { context.getString(EnumLabels.of(it)) }
        PickSheet(PickerLook.of(context, prefs), context.getString(R.string.folder_place), labels)
            .one(offered.indexOf(AllFolders.of(prefs, besideTabs))) { viewModel.setAllFolders(offered[it]) }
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
