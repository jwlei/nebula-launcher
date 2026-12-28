package com.supernova.launcher.ui.settings.groups

import android.content.res.ColorStateList
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.databinding.ItemSettingToggleBinding
import com.supernova.launcher.databinding.PageGroupEditBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.ResetOrderConfirm
import com.supernova.launcher.ui.settings.NeededRow

// Nebula: what a tab's or folder's own page (GroupEditPage) and All's
// (AllTabPage) have in common, each on a page_group_edit of its own: the
// cards, the name field, the switches, Reset order and the drawer dock.
// Every control commits as it changes and the page is bound again from what
// was stored, so nothing here holds a value of its own; the name commits when
// its field is left (Done, a tap elsewhere, Back).
abstract class EditPage(
    protected val binding: PageGroupEditBinding,
    protected val viewModel: LauncherViewModel,
    // Opens the setting a greyed switch needs.
    private val showNeeded: (NeededRow) -> Unit
) {
    private val dockCard = DockEntriesCard(binding.groupDockCard, viewModel)

    private val cards = listOf(
        binding.groupMainCard, binding.groupAppsCard, binding.groupOptionsCard, binding.groupResetOrder,
        binding.groupDockCard, binding.groupDelete
    )

    // True while a bind sets the controls, so that is not taken for a tap.
    protected var syncing = false
        private set

    var cardColor: Int = 0
        set(value) {
            field = value
            val tint = ColorStateList.valueOf(value)
            cards.forEach { it.backgroundTintList = tint }
        }

    var shown: Boolean
        get() = binding.root.isVisible
        set(value) {
            binding.root.isVisible = value
        }

    // What the name field holds, stored or not.
    protected var typedName: String
        get() = binding.groupNameField.text?.toString().orEmpty()
        set(value) {
            if (typedName != value) binding.groupNameField.setText(value)
        }

    init {
        // Press ripples keep to the cards' rounded corners.
        cards.forEach { it.clipToOutline = true }
        wireName()
    }

    // The typed name stored.
    abstract fun commitName()

    // Whether the name field has focus: what is typed there is not saved yet.
    fun typing(): Boolean = binding.groupNameField.hasFocus()

    // From its top. The page, not its name field, has focus as it opens.
    fun open() {
        binding.root.scrollTo(0, 0)
        shown = true
        binding.groupEditContent.requestFocus()
    }

    private fun wireName() {
        val field = binding.groupNameField
        field.setOnEditorActionListener { view, actionId, _ ->
            val done = actionId == EditorInfo.IME_ACTION_DONE
            if (done) {
                view.clearFocus()
                view.context.getSystemService(InputMethodManager::class.java)
                    ?.hideSoftInputFromWindow(view.windowToken, 0)
            }
            done
        }
        field.setOnFocusChangeListener { _, focused -> if (!focused) commitName() }
    }

    // A settings switch row, as the list pages bind theirs. A recreated page
    // is bound from what is stored: Android would bring its switches back by
    // their id, which they all share, each set as the last of them was and
    // taken for a tap. tap: what one on the row does while it isn't greyed.
    protected fun wireToggle(
        row: ItemSettingToggleBinding,
        title: Int,
        summary: Int? = null,
        tap: () -> Unit = { row.settingSwitch.toggle() },
        set: (Boolean) -> Unit
    ) {
        row.settingTitle.setText(title)
        summary?.let(row.settingSubtitle::setText)
        row.settingSubtitle.isVisible = summary != null
        row.settingSwitch.isSaveEnabled = false
        row.settingSwitch.setOnCheckedChangeListener { _, checked -> if (!syncing) set(checked) }
        row.root.setOnClickListener { needs[row]?.let(showNeeded) ?: tap() }
    }

    // What each greyed switch needs (waitFor).
    private val needs = HashMap<ItemSettingToggleBinding, NeededRow>()

    // As a list page greys a row (SettingsAdapter): the reason as its summary,
    // and a tap leads to the setting it needs.
    protected fun waitFor(row: ItemSettingToggleBinding, reason: Int?, summary: Int) {
        val needed = reason?.let(NeededRow::forReason)
        if (needed == null) needs.remove(row) else needs[row] = needed
        row.settingSubtitle.setText(reason ?: summary)
        row.settingSubtitle.isVisible = true
        val alpha = if (reason == null) 1f else WAITING_ALPHA
        row.settingTitle.alpha = alpha
        row.settingSwitch.alpha = alpha
        row.settingSwitch.isEnabled = reason == null
        row.root.isEnabled = reason == null || needed != null
    }

    protected fun sync(controls: () -> Unit) {
        syncing = true
        controls()
        syncing = false
    }

    // tab: whose order made by drag, null for All's.
    protected fun askResetOrder(tab: String?) = ResetOrderConfirm.show(binding.root.context) {
        viewModel.resetDrawerOrder(tab)
        binding.groupResetOrder.isVisible = false
    }

    // A tab's drawer dock (null for All's), while there is one; a folder has
    // none. With one dock for every tab, the card edits that one and says so.
    protected fun bindDock(tab: String?, isTab: Boolean = true) {
        val dock = DrawerExtras.of(viewModel.state.value.prefs).dock
        val showsDock = isTab && dock.enabled
        binding.groupDockLabel.isVisible = showsDock
        binding.groupDockCard.isVisible = showsDock
        if (showsDock) dockCard.bind(tab, listOfNotNull(R.string.drawer_dock_shared_hint.takeUnless { dock.perTab }))
    }
}
