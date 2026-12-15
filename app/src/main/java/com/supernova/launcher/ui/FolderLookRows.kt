package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetAppEditBinding

// Nebula: a folder's Edit sheet rows for how that one folder opens
// (FolderLook): as a card, full screen, static or in its row's spot; for a
// static one the edge it grows from; and its background. Each starts as
// "As in Folder settings". The choice lands with Save; look is what it
// would write.
internal class FolderLookRows(
    private val binding: SheetAppEditBinding,
    private val prefs: LauncherPrefs,
    var look: FolderLook,
    private val onChanged: () -> Unit
) {
    private val context = binding.root.context
    private val original = look

    // Whether Save has a change of look to write.
    val changed: Boolean get() = look != original

    fun bind() {
        binding.folderOpenRow.visibility = View.VISIBLE
        binding.folderBackgroundRow.visibility = View.VISIBLE
        binding.folderOpenRow.setOnClickListener { pickOpen() }
        binding.folderGrowRow.setOnClickListener { pickGrow() }
        binding.folderBackgroundRow.setOnClickListener { pickBackground() }
        render()
    }

    // The open choice's name, for the preview's chips.
    fun openLabel(): String = look.open?.let(::label) ?: context.getString(R.string.folder_look_follow)

    private fun render() {
        binding.folderOpenValue.text = openLabel()
        binding.folderGrowRow.visibility = if (look.open == FolderOpen.STATIC) View.VISIBLE else View.GONE
        binding.folderGrowValue.text = label(look.grow)
        binding.folderBackgroundValue.text = when (look.background) {
            null -> context.getString(R.string.folder_look_follow)
            true -> context.getString(R.string.mode_on)
            false -> context.getString(R.string.mode_off)
        }
    }

    private fun pickOpen() {
        val options = listOf<FolderOpen?>(null) + FolderOpen.entries
        val labels = options.map { it?.let(::label) ?: context.getString(R.string.folder_look_follow) }
        choose(binding.folderOpenRow, labels, options.indexOf(look.open)) { look = look.copy(open = options[it]) }
    }

    private fun pickGrow() {
        val options = FolderGrow.entries
        choose(binding.folderGrowRow, options.map(::label), options.indexOf(look.grow)) {
            look = look.copy(grow = options[it])
        }
    }

    private fun pickBackground() {
        val options = listOf(null, true, false)
        val labels = listOf(R.string.folder_look_follow, R.string.mode_on, R.string.mode_off).map(context::getString)
        choose(binding.folderBackgroundRow, labels, options.indexOf(look.background)) {
            look = look.copy(background = options[it])
        }
    }

    private fun choose(row: View, labels: List<CharSequence>, selected: Int, pick: (Int) -> Unit) {
        val location = IntArray(2).also(row::getLocationInWindow)
        ChoiceMenu.show(
            anchor = row,
            touchX = (location[0] + row.width).toFloat(),
            surface = PickerLook.of(context, prefs).menu,
            labels = labels,
            selected = selected,
            speed = Animations.factor(prefs),
            alignToAnchorEnd = true
        ) {
            pick(it)
            render()
            onChanged()
        }
    }

    private fun label(open: FolderOpen): String = context.getString(
        when (open) {
            FolderOpen.WINDOW -> R.string.folder_open_window
            FolderOpen.FULL_SCREEN -> R.string.folder_open_full_screen
            FolderOpen.STATIC -> R.string.folder_open_static
            FolderOpen.SAME_ROW -> R.string.folder_open_same_row
        }
    )

    private fun label(grow: FolderGrow): String = context.getString(
        when (grow) {
            FolderGrow.TOP -> R.string.folder_grow_top
            FolderGrow.CENTER -> R.string.folder_grow_center
            FolderGrow.BOTTOM -> R.string.folder_grow_bottom
        }
    )
}
