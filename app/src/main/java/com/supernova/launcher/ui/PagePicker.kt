package com.supernova.launcher.ui

import com.supernova.launcher.R

// Jump to page: one row per home page, 0-based. Shared by the action
// picker (gestures, icon swipes) and the home-screen shortcut list.
object PagePicker {

    fun show(look: PickerLook, pageCount: Int, onPage: (index: Int, label: String) -> Unit) {
        val labels = (1..pageCount.coerceAtLeast(1)).map { look.context.getString(R.string.page_number, it) }
        PickSheet(look, look.context.getString(R.string.action_jump_to_page), labels)
            .one { which -> onPage(which, labels[which]) }
    }
}
