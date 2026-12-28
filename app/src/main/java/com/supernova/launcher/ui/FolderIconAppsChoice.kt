package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.settings.Choice
import com.supernova.launcher.ui.settings.FolderIconRows
import com.supernova.launcher.ui.settings.PictureChoicePage

// Nebula: under the icon in a folder's Edit sheet, how the apps in it are
// arranged (#13): as on the Folders page (null) or the folder's own way,
// picked on a page of pictures over the sheet. A pick is stored at once.
// Their size is on the folder's own page, with this.
internal class FolderIconAppsChoice(
    private val binding: SheetAppEditBinding,
    private val viewModel: LauncherViewModel,
    // What draws the folder arranged one way or another, as it is now.
    private val painter: () -> ((FolderArrangement?) -> Drawable?)?,
    private val onPick: (FolderArrangement?) -> Unit
) {
    private val context = binding.root.context

    init {
        binding.folderIconAppsRow.setOnClickListener { pick() }
    }

    private var own: FolderArrangement? = null

    // visible: only while the icon is drawn from the folder's apps.
    fun show(visible: Boolean, own: FolderArrangement?) {
        this.own = own
        binding.folderIconAppsRow.visibility = if (visible) View.VISIBLE else View.GONE
        binding.folderIconAppsValue.text = name(own)
    }

    private fun name(apps: FolderArrangement?): String =
        apps?.let { FolderIconRows.name(context, it) } ?: context.getString(R.string.folder_look_follow)

    private fun pick() {
        val draw = painter() ?: return
        val choices = listOf(null) + FolderArrangement.CHOICES
        val choice = Choice(
            R.string.folder_icon_apps, choices.map(::name), choices.indexOf(own), onPick = { onPick(choices[it]) }
        )
        choice.picture = { draw(choices[it]) }
        PictureChoicePage.show(context, viewModel, choice)
    }
}
