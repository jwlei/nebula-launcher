package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.supernova.launcher.databinding.ActivityLauncherBinding

// The home screen's own chrome, which makes way for edit mode's: it fades out
// as edit mode opens and back in as it closes. Nebula: what takes taps also
// leaves the touches meanwhile. Clear alone it still took them, and a tap
// beside the house button opened search.
class EditHomeChrome(binding: ActivityLauncherBinding, private val editing: () -> Boolean) {

    // The slot holds a Replace widget in the search bar's place.
    private val tappable: List<View> =
        listOf(binding.dockBar, binding.desktopSearchBar, binding.desktopSearchWidget)
    private val all: List<View> = tappable + binding.dockSwipeIndicator + binding.pageIndicator

    fun hide(durationMs: Long) = all.forEach { it.fade(0f, durationMs, ::keepHidden) }

    // Shown before it fades in. What the home screen itself has put away (a
    // dock that is off) is GONE, and stays so.
    fun show(durationMs: Long) = all.forEach { view ->
        if (view.isInvisible) view.visibility = View.VISIBLE
        view.fade(1f, durationMs)
    }

    // Asked again when the home screen lays its chrome out with edit mode
    // open, which makes it visible.
    fun keepHidden() {
        if (!editing()) return
        tappable.forEach { if (it.isVisible && it.alpha == 0f) it.visibility = View.INVISIBLE }
    }
}
