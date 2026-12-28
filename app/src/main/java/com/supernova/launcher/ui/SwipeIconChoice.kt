package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.databinding.SheetAppEditBinding

// Nebula: right under Swipe to open folder in a folder's Edit sheet, what its
// icon then shows: the first app, which a tap opens, or the folder's preview
// (upstream #711, #726). A pick is stored at once, as the switch is.
internal class SwipeIconChoice(
    private val binding: SheetAppEditBinding,
    stored: SwipeIcon,
    onPick: (SwipeIcon) -> Unit
) {
    init {
        say(stored)
        binding.swipeIconGroup.check(if (stored == SwipeIcon.PREVIEW) R.id.swipeIconPreview else R.id.swipeIconFirst)
        binding.swipeIconGroup.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            val picked = if (id == R.id.swipeIconPreview) SwipeIcon.PREVIEW else SwipeIcon.FIRST_APP
            say(picked)
            onPick(picked)
        }
    }

    // Only while it decides anything: the switch on, and no icon picked for
    // the folder, which it would show either way.
    fun show(visible: Boolean) {
        binding.swipeIconRow.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun say(shown: SwipeIcon) = binding.swipeIconHint.setText(
        if (shown == SwipeIcon.PREVIEW) R.string.swipe_icon_preview_hint else R.string.swipe_icon_first_hint
    )
}
