package com.jwlei.nebula.ui.settings.groups

import android.content.Context
import android.view.LayoutInflater
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.databinding.SheetNewGroupBinding
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.SettingsContext
import com.jwlei.nebula.ui.Sheets

// New tab / New folder, from the Drawer groups page: a name, tab or folder
// (opened on the one whose New row was tapped), and whether its apps are left
// out of All. Select apps makes the group and hands its stored name
// on; the page then opens it on its apps. A name missing or taken shows under
// the field and keeps the sheet up.
object NewGroupSheet {

    fun show(context: Context, viewModel: LauncherViewModel, type: DrawerGroupType, onCreated: (DrawerGroup) -> Unit) {
        val colors = SettingsContext.of(context, viewModel.state.value.prefs)
        val binding = SheetNewGroupBinding.inflate(LayoutInflater.from(colors))
        val dialog = Sheets.open(colors)
        dialog.setContentView(binding.root)
        Sheets.guardEdits(dialog)

        fun picked(): DrawerGroupType {
            val folder = binding.newGroupType.checkedButtonId == R.id.newGroupFolder
            return if (folder) DrawerGroupType.FOLDER else DrawerGroupType.TAB
        }

        fun render() {
            val tab = picked() == DrawerGroupType.TAB
            binding.newGroupTitle.setText(if (tab) R.string.new_tab else R.string.new_folder_group)
            binding.newGroupNameLayout.hint = colors.getString(picked().nameLabel)
            binding.newGroupHint.setText(if (tab) R.string.group_type_tab_hint else R.string.group_type_folder_hint)
            val asksHide = viewModel.keepIsAsked(picked())
            binding.newGroupHide.isVisible = asksHide
            binding.newGroupHideHint.isVisible = asksHide
            binding.newGroupHideHint.setText(
                if (tab) R.string.group_hide_in_all_tab_about else R.string.group_hide_in_all_folder_about
            )
        }

        fun create() {
            val name = binding.newGroupName.text?.toString().orEmpty().trim()
            val keep = binding.newGroupHide.isVisible && !binding.newGroupHide.isChecked
            val created = if (name.isEmpty()) null else viewModel.createGroup(name, picked(), keep)
            if (created == null) {
                binding.newGroupNameLayout.error = context.getString(R.string.group_name_required)
            } else {
                dialog.dismiss()
                onCreated(created)
            }
        }

        binding.newGroupType.check(if (type == DrawerGroupType.FOLDER) R.id.newGroupFolder else R.id.newGroupTab)
        binding.newGroupType.addOnButtonCheckedListener { _, _, checked -> if (checked) render() }
        render()
        binding.newGroupName.doAfterTextChanged { binding.newGroupNameLayout.error = null }
        binding.newGroupName.setOnEditorActionListener { _, actionId, _ ->
            val done = actionId == EditorInfo.IME_ACTION_DONE
            if (done) create()
            done
        }
        binding.newGroupCreate.setOnClickListener { create() }
        binding.newGroupCancel.setOnClickListener { dialog.dismiss() }

        // The name is the first thing to give: the keyboard comes up with
        // the sheet, which resizes to stay over it.
        dialog.window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
        binding.newGroupName.requestFocus()
        dialog.show()
    }
}
