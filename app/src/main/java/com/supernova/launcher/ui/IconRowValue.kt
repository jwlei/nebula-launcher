package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.BlankIcon
import com.supernova.launcher.databinding.SheetAppEditBinding

// Nebula: the end of an Edit sheet's Icon row: the icon chosen, in place of its
// name in the pack, which says little ("Redditnews"). The name is kept for a
// screen reader. With none chosen the row says Default beside the icon. A
// Transparent one shows the checkerboard, and one lost on the row a plate.
internal object IconRowValue {

    // drawn: whether there is a picture to show; without one the name stands in.
    fun show(
        binding: SheetAppEditBinding,
        viewModel: LauncherViewModel,
        icon: FolderEditSheet.IconChoice,
        drawn: Boolean = true
    ) {
        val context = binding.root.context
        val blank = BlankIcon.isBlank(icon.pack)
        val name = when {
            icon.photo != null -> context.getString(R.string.icon_photo)
            blank -> context.getString(R.string.icon_transparent)
            else -> icon.name?.let { IconPickerSheet.pickLabel(viewModel, icon.pack, it) }
        }
        binding.iconValue.text = name ?: context.getString(R.string.option_default)
        // The value keeps the row's arrow: only its words go.
        val pictured = name != null && drawn
        if (pictured) binding.iconValue.text = ""
        binding.iconValueImage.contentDescription = name
        binding.iconValueImage.importantForAccessibility =
            if (pictured) View.IMPORTANT_FOR_ACCESSIBILITY_YES else View.IMPORTANT_FOR_ACCESSIBILITY_NO
        binding.iconValueImage.setBackgroundResource(if (blank) R.drawable.ic_checkerboard else 0)
        binding.iconValueImage.isVisible = drawn
    }

    fun backed(binding: SheetAppEditBinding, icon: Drawable): Drawable =
        IconBacking.on(binding.root.context.getColor(R.color.surface), icon)
}
