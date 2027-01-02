package com.jwlei.nebula.ui.settings.groups

import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.FolderPlaces
import com.jwlei.nebula.data.LabelOrder
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.TabFolders
import com.jwlei.nebula.databinding.ItemGroupAppBinding
import com.jwlei.nebula.databinding.PageGroupEditBinding
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.ListWords
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.settings.NeededRow

// One drawer group's page: its icon and name, its apps, where a folder is and
// where its apps are hidden, a folder's Hide label, and what turns it into the
// other kind or deletes it. What All's page has too is in EditPage.
class GroupEditPage(
    binding: PageGroupEditBinding,
    viewModel: LauncherViewModel,
    private val icons: GroupIcons,
    private val actions: Actions
) : EditPage(binding, viewModel, actions.showNeeded) {
    // What the page hands back to the pane that shows it.
    class Actions(
        // The group goes by a new name from here on.
        val renamed: (String) -> Unit,
        val selectApps: (DrawerGroup) -> Unit,
        val editIcon: (DrawerGroup) -> Unit,
        val delete: (DrawerGroup) -> Unit,
        val showNeeded: (NeededRow) -> Unit
    )

    private var group: DrawerGroup? = null

    private val places = GroupPlacePick(binding, viewModel)

    // What the Apps grid shows, to leave it alone when nothing changed.
    private var shownCells: List<Cell>? = null

    private class Cell(val label: String, val icon: () -> android.graphics.drawable.Drawable?) {
        override fun equals(other: Any?): Boolean = other is Cell && other.label == label
        override fun hashCode(): Int = label.hashCode()
    }

    init {
        wireControls()
    }

    private fun wireControls() {
        binding.groupHideAll.root.isVisible = false
        binding.groupChangeType.setOnClickListener { named()?.let(::changeType) }
        binding.groupIconButton.setOnClickListener { named()?.let(actions.editIcon) }
        binding.groupPlaceButton.setOnClickListener { named()?.let(places::pick) }
        binding.groupApps.setOnClickListener { named()?.let(actions.selectApps) }
        binding.groupSelectApps.setOnClickListener { named()?.let(actions.selectApps) }
        binding.groupDelete.setOnClickListener { named()?.let(actions.delete) }
        binding.groupResetOrder.setOnClickListener { named()?.let { askResetOrder(it.id) } }
        wireToggle(binding.groupHideInAll, R.string.group_hide_in_all) { on ->
            named()?.let { viewModel.setHidesFromAll(it, on) }
        }
        wireToggle(binding.groupHideInTab, R.string.group_hide_in_tab, R.string.group_hide_in_tab_about) { on ->
            named()?.let { viewModel.setLooseInTab(it, loose = !on) }
        }
        wireToggle(binding.groupHideLabel, R.string.hide_label) { on ->
            named()?.let { viewModel.setGroupHideLabel(it.id, on) }
        }
    }

    // The group for a control to act on, a name still in the field saved
    // first.
    private fun named(): DrawerGroup? {
        commitName()
        return group
    }

    // A tab into a folder, or back; it is then no tab to open the drawer on.
    private fun changeType(current: DrawerGroup) {
        val folder = current.type == DrawerGroupType.FOLDER
        val type = if (folder) DrawerGroupType.TAB else DrawerGroupType.FOLDER
        viewModel.setGroupType(current, type)
        val opensOnIt = viewModel.state.value.prefs.drawer.drawerDefaultTab == current.id
        if (!folder && opensOnIt) viewModel.set(Pref.drawerDefaultTab, "")
    }

    fun bind(next: DrawerGroup) = sync {
        // A name being typed is left alone; another group's, or one saved
        // elsewhere, replaces what the field shows.
        val another = group?.id != next.id
        if (another || !typing()) typedName = next.name
        group = next
        val tab = next.type == DrawerGroupType.TAB
        binding.groupNameLayout.hint = binding.root.context.getString(next.type.nameLabel)
        // A tab's icon shows in the bar when Tab content has icons.
        if (tab) {
            binding.showIcon(icons.tabIcon(next), R.string.group_tab_icon, glyph = true)
        } else {
            binding.showIcon(icons.folder(next), R.string.group_folder_icon, glyph = false)
        }
        binding.groupPlaceButton.isVisible = !tab
        if (!tab) places.bind(next)
        bindApps(next)
        bindHiding(next, tab)
        binding.showWhere()
        binding.groupLookLabel.isVisible = !tab
        binding.groupLookCard.isVisible = !tab
        binding.groupHideLabel.settingSwitch.isChecked = next.hideLabel
        binding.groupChangeType.setText(if (tab) R.string.group_to_folder else R.string.group_to_tab)
        binding.groupDelete.setText(if (tab) R.string.delete_tab else R.string.delete_folder_group)
        bindDeleteNote(next, tab)
        binding.groupResetOrder.isVisible = tab && viewModel.hasDrawerOrder(next.id)
        bindDock(next.id, tab)
    }

    // Where what is in a folder goes when it is deleted.
    private fun bindDeleteNote(next: DrawerGroup, tab: Boolean) {
        binding.groupDeleteNote.isVisible = !tab && next.members.isNotEmpty()
        if (tab) return
        val context = binding.root.context
        val all = DrawerTabSet.allName(context, viewModel.state.value.prefs)
        val left = viewModel.drawerPlaces().afterDeleting(next, all)
        binding.groupDeleteNote.text = when {
            left.someNowhere -> context.getString(R.string.group_delete_nowhere)
            viewModel.drawerTabGroups().isEmpty() && left.lists == listOf(all) ->
                context.getString(R.string.group_delete_to_list)
            else -> context.getString(R.string.group_delete_to, ListWords.join(context, left.lists))
        }
    }

    // Where its apps are left out: of All, and, for a folder on a tab, of that
    // tab, where they can stand beside the folder too.
    private fun bindHiding(next: DrawerGroup, tab: Boolean) {
        val byItsTab = !tab && viewModel.hiddenByItsTab(next)
        binding.groupHideInAll.settingSwitch.isChecked = byItsTab || viewModel.hidesFromAll(next)
        val waits = GroupWaits.hideInAll(viewModel.state.value.prefs, tab, byItsTab)
        val about = if (tab) R.string.group_hide_in_all_tab_about else R.string.group_hide_in_all_folder_about
        waitFor(binding.groupHideInAll, waits, about)
        val places = FolderPlaces.holding(next, viewModel.drawerTabGroups())
        binding.groupHideInTab.root.isVisible = !tab && viewModel.allBesideTabs() && places.isNotEmpty()
        binding.groupHideInTab.settingSwitch.isChecked = !next.looseInTab
    }

    // The group's apps in a grid, after the drawer folders a tab holds; past
    // three rows the last cell counts the rest.
    private fun bindApps(next: DrawerGroup) {
        val folders = if (next.type == DrawerGroupType.TAB) {
            TabFolders.inTab(next, viewModel.drawerFolderGroups())
        } else {
            emptyList()
        }
        val apps = LabelOrder.sorted(viewModel.appsInGroup(next)) { it.label }
        val cells = folders.map { folder -> Cell(folder.name) { icons.folder(folder) } } +
            apps.map { app -> Cell(app.label) { icons.app(app) } }
        binding.groupAppsCount.text = if (cells.isEmpty()) null else cells.size.toString()
        binding.groupApps.isVisible = cells.isNotEmpty()
        binding.groupAppsEmpty.isVisible = cells.isEmpty()
        if (cells == shownCells) return
        shownCells = cells
        val context = binding.root.context
        val inflater = LayoutInflater.from(context)
        val more = cells.size - MAX_CELLS + 1
        val shown = if (cells.size > MAX_CELLS) {
            cells.take(MAX_CELLS - 1) + Cell(context.getString(R.string.group_more_apps, more)) {
                androidx.appcompat.content.res.AppCompatResources
                    .getDrawable(context, R.drawable.bg_settings_tile_outline)
            }
        } else {
            cells
        }
        binding.groupApps.removeAllViews()
        // Blank cells fill the last row out: a column with nothing in it
        // would close up, and two apps would spread across the card.
        val blanks = (COLUMNS - shown.size % COLUMNS) % COLUMNS
        (shown + List(blanks) { null }).forEach { cell ->
            val view = ItemGroupAppBinding.inflate(inflater, binding.groupApps, false)
            if (cell == null) {
                view.root.visibility = View.INVISIBLE
            } else {
                view.appIcon.setImageDrawable(cell.icon())
                view.appLabel.text = cell.label
            }
            // Equal columns, whatever the names' widths.
            val column = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            val params = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), column).apply {
                width = 0
                bottomMargin = context.dp(CELL_GAP_DP)
            }
            binding.groupApps.addView(view.root, params)
        }
    }

    // An empty name puts the old one back in the field.
    override fun commitName() {
        val current = group ?: return
        val typed = typedName.trim()
        val name = if (typed.isEmpty()) current.name else viewModel.renameGroup(current, typed)
        typedName = name
        if (name != current.name) {
            group = current.copy(name = name)
            actions.renamed(name)
        }
    }

    private companion object {
        // Three rows of four.
        const val COLUMNS = 4
        const val MAX_CELLS = 12
        const val CELL_GAP_DP = 12
    }
}
