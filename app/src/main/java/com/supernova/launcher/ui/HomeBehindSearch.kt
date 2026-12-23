package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.databinding.ActivityLauncherBinding

// Nebula: the search overlay is a view over the home screen in the same
// window, and in Window mode the home screen stays in sight around it, so a
// screen reader walked on from the results to the icons behind the card.
// While search is open the home screen is left out of what it reads, and
// likewise under Desktop previews, which lie over it the same way.
object HomeBehindSearch {

    fun hide(binding: ActivityLauncherBinding, hidden: Boolean) {
        val mode = if (hidden) {
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        } else {
            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        }
        listOf(binding.workspacePager, binding.dockBar, binding.desktopSearchBar, binding.desktopSearchWidget)
            .forEach { it.importantForAccessibility = mode }
    }
}
