package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.settings.EnumLabels

// Nebula: under the icon in a folder's Edit sheet, how the apps in it are
// arranged (#13): as on the Folders page (null) or the folder's own way, each
// with its picture. A pick is stored at once. Their size is on the folder's own page, with this.
internal class FolderIconAppsChoice(
    private val binding: SheetAppEditBinding,
    private val viewModel: LauncherViewModel,
    private val pictures: (List<FolderArrangement?>) -> List<MenuIcon>?,
    private val onPick: (FolderArrangement?) -> Unit
) {
    private val context = binding.root.context

    init {
        binding.folderIconAppsRow.setOnClickListener(::pick)
    }

    private var own: FolderArrangement? = null

    // visible: only while the icon is drawn from the folder's apps.
    fun show(visible: Boolean, own: FolderArrangement?) {
        this.own = own
        binding.folderIconAppsRow.visibility = if (visible) View.VISIBLE else View.GONE
        binding.folderIconAppsValue.text = name(own)
    }

    private fun name(apps: FolderArrangement?): String =
        context.getString(apps?.let(EnumLabels::of) ?: R.string.folder_look_follow)

    private fun pick(row: View) {
        val prefs = viewModel.state.value.prefs
        val choices = listOf(null) + FolderArrangement.CHOICES
        ChoiceMenu.show(
            row, 0f, PickerLook.of(context, prefs).menu, choices.map(::name), selected = choices.indexOf(own),
            speed = Animations.factor(prefs), alignToAnchorEnd = true, icons = pictures(choices)
        ) { onPick(choices[it]) }
    }
}
