package com.jwlei.nebula.ui.settings.groups

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.databinding.PageGroupEditBinding
import com.jwlei.nebula.databinding.PaneDrawerGroupsBinding
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.GroupChecklist
import com.jwlei.nebula.ui.ItemIcons
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PillBar
import com.jwlei.nebula.ui.UndoBar
import com.jwlei.nebula.ui.followLauncherAnimations
import com.jwlei.nebula.ui.settings.DefaultTabPick
import com.jwlei.nebula.ui.settings.NeededRow

// The Drawer groups page: the tabs and folders in two cards, each group, and All, opening on a page of its own. It
// stands in for the settings list inside SettingsActivity, which keeps the
// toolbar, Back and the page's place in the settings; this holds everything
// under them.
//
// Nothing here keeps a copy of a group. Every edit is written at once and
// the page is drawn again from what was stored (refresh, on each state the
// activity collects), so it cannot drift from the drawer.
@Suppress("LongParameterList")
class DrawerGroupsPane(
    private val activity: AppCompatActivity,
    private val container: ViewGroup,
    private val viewModel: LauncherViewModel,
    private val itemIcons: ItemIcons,
    // The toolbar's title follows the page: on a group's own, what it is and
    // its name.
    private val onTitleChanged: () -> Unit,
    // A drawer folder's icon: its Edit sheet, which can rename the folder
    // too; the page follows the name from the state.
    private val editFolderIcon: (DrawerGroup) -> Unit,
    // A tab's icon picker, by the group's id, or All's (AllTab.ID).
    private val editTabIcon: (String) -> Unit,
    // The Tab bar page, from the row that leads there.
    private val openTabBarSetting: () -> Unit,
    // The setting a greyed switch on a tab's page needs.
    private val openNeeded: (NeededRow) -> Unit
) : GroupListAdapter.Listener {

    private val binding = PaneDrawerGroupsBinding.inflate(activity.layoutInflater, container, true)
    private val icons = GroupIcons(activity, viewModel, itemIcons)
    private val builder = GroupListBuilder(activity, viewModel)
    private val adapter = GroupListAdapter(icons, this)
    private val cards = GroupsCardDecoration(activity, adapter)
    private val editPage = GroupEditPage(binding.groupEdit, viewModel, icons, editActions())

    // Nebula: All's page, made the first time it is opened.
    private var allPage: AllTabPage? = null

    // The page over the list, null on the list.
    private val openPage: EditPage? get() = listOfNotNull(editPage, allPage).firstOrNull { it.shown }

    // A drag holds the list: a state arriving mid-drag would put the rows
    // back under the finger.
    private var dragging = false
    private val touchHelper = ItemTouchHelper(
        GroupReorder(adapter, onDragging = { dragging = it }) { moved -> if (moved) dropped() else refresh() }
    )

    // The group whose page is open (null: the list), by its id; AllTab.ID on
    // All's.
    var editing: String? = null
        private set

    // What the open group is and its name, for the toolbar: a rename shows at
    // once, before the state has it. All is a tab.
    val title: String? get() = openName?.let { openType.pageTitle(activity, it) }
    private var openName: String? = null
    private var openType = DrawerGroupType.TAB

    // A new group's id, that the state has yet to show: the page waits for
    // it rather than taking the group for deleted.
    private var awaiting: String? = null

    // A new group opens on its Select apps, once.
    private var pickAppsFor: String? = null

    var cardColor: Int = 0
        set(value) {
            field = value
            cards.cardColor = value
            adapter.cardColor = value
            editPage.cardColor = value
            allPage?.cardColor = value
            binding.groupsList.invalidateItemDecorations()
        }

    init {
        binding.groupsList.layoutManager = LinearLayoutManager(activity)
        binding.groupsList.adapter = adapter
        binding.groupsList.addItemDecoration(cards)
        touchHelper.attachToRecyclerView(binding.groupsList)
    }

    // On the page, or off it. A group's page, or All's, restored after a
    // recreate comes back by its id.
    fun show(visible: Boolean, group: String? = editing) {
        container.isVisible = visible
        if (!visible) return
        editing = group
        refresh()
    }

    fun refresh() {
        if (!container.isVisible || dragging) return
        binding.groupsList.followLauncherAnimations(viewModel.state.value.prefs)
        val id = editing
        val group = id?.let { wanted -> viewModel.drawerGroups().firstOrNull { it.id == wanted } }
        when {
            id == AllTab.ID -> showAll(allPage ?: makeAllPage())
            group != null -> showGroup(group)
            id != null && id == awaiting -> if (openPage == null) adapter.submit(builder.rows())
            else -> showList()
        }
    }

    // On the list, or the open group was deleted.
    private fun showList() {
        val left = openPage
        editing = null
        openName = null
        left?.shown = false
        binding.groupsList.isVisible = true
        adapter.submit(builder.rows())
        if (left != null) onTitleChanged()
    }

    // A page over the list, or in place of the other one: that one goes
    // first, storing a name still in its field as it loses the focus.
    private fun showPage(page: EditPage) {
        awaiting = null
        if (page.shown) return
        openPage?.shown = false
        binding.groupsList.isVisible = false
        page.open()
    }

    private fun showTitle(page: EditPage, type: DrawerGroupType, name: String) {
        // A name still being typed stays the title until it is saved.
        if (!page.typing()) openName = name
        openType = type
        onTitleChanged()
    }

    private fun showAll(page: AllTabPage) {
        showPage(page)
        page.bind()
        showTitle(page, DrawerGroupType.TAB, DrawerTabSet.allName(activity, viewModel.state.value.prefs))
    }

    private fun makeAllPage(): AllTabPage {
        // The pane's own context, for the settings pages' theme over it.
        val inflater = LayoutInflater.from(binding.root.context)
        val layout = PageGroupEditBinding.inflate(inflater, binding.root, true)
        val actions = AllTabPage.Actions(
            renamed = ::followRename,
            editIcon = { editTabIcon(AllTab.ID) },
            showNeeded = openNeeded
        )
        return AllTabPage(layout, viewModel, icons, actions).also {
            it.shown = false
            it.cardColor = cardColor
            allPage = it
        }
    }

    private fun showGroup(group: DrawerGroup) {
        showPage(editPage)
        editPage.bind(group)
        showTitle(editPage, group.type, group.name)
        if (pickAppsFor == group.id) {
            pickAppsFor = null
            selectApps(group)
        }
    }

    // Back from a group's page to the list, its typed name saved on the
    // way; false on the list, which Back leaves as any settings page, and on
    // the page of the group entered: one with no list behind it.
    fun handleBack(entered: String? = null): Boolean {
        if (editing == null) return false
        openPage?.commitName()
        activity.getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(binding.root.windowToken, 0)
        val toList = editing != entered
        if (toList) {
            editing = null
            openName = null
            awaiting = null
            refresh()
        }
        return toList
    }

    override fun open(id: String) {
        editing = id
        refresh()
    }

    override fun add(type: DrawerGroupType) {
        NewGroupSheet.show(activity, viewModel, type) { created ->
            editing = created.id
            openName = created.name
            openType = created.type
            awaiting = created.id
            pickAppsFor = created.id
            refresh()
        }
    }

    // Both cards' order stored, All's place among the tabs with it, and a
    // group dragged onto the other card turned into a tab or a folder there
    // (#267).
    private fun dropped() = viewModel.arrangeGroups(
        GroupCards.ids(adapter.rows, DrawerGroupType.TAB), GroupCards.ids(adapter.rows, DrawerGroupType.FOLDER)
    )

    override fun startDrag(holder: RecyclerView.ViewHolder) = touchHelper.startDrag(holder)

    // Nebula: a tab's step is along the bar, past All too, which moveGroup
    // knows nothing about.
    override fun step(id: String, delta: Int) {
        val bar = GroupCards.ids(adapter.rows, DrawerGroupType.TAB)
        if (id in bar) {
            GroupCards.stepped(bar, id, delta)?.let(viewModel::arrangeTabs)
        } else {
            viewModel.moveGroup(id, delta)
        }
    }

    override fun showTabBarSetting() = openTabBarSetting()

    override fun showNeeded(needed: NeededRow) = openNeeded(needed)

    override fun pickDefaultTab() = DefaultTabPick.show(activity, viewModel)

    private fun editActions() = GroupEditPage.Actions(
        renamed = ::followRename,
        selectApps = ::selectApps,
        editIcon = { if (it.type == DrawerGroupType.TAB) editTabIcon(it.id) else editFolderIcon(it) },
        delete = ::delete,
        showNeeded = openNeeded
    )

    // The open group, or All, goes by a new name, which the state has yet to
    // show.
    private fun followRename(name: String) {
        if (editing == null) return
        openName = name
        onTitleChanged()
    }

    // Its name can be typed over in the checklist's title, too.
    private fun selectApps(group: DrawerGroup) =
        GroupChecklist(activity, viewModel, itemIcons).show(group, viewModel.visibleApps())

    // Deleted at once, with Undo: the list as it stood goes with the
    // snackbar, to bring the group and its place in its tabs back.
    private fun delete(group: DrawerGroup) {
        val before = viewModel.drawerGroups()
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        viewModel.removeGroup(group)
        editing = null
        openName = null
        awaiting = null
        refresh()
        PillBar.make(container, activity.getString(R.string.group_deleted, group.name), UndoBar.DURATION_MS)
            .setAction(R.string.undo) { viewModel.restoreGroup(before, extras, group.id) }
            .show()
    }
}
