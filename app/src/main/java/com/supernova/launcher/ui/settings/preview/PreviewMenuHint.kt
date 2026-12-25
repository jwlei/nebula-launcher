package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.MenuHintLook

// Nebula: whether the long-press menu's preview has less room than its rows
// take. All of them show, until its Scroll hint or the hint's style is
// changed: a menu with nothing past its edge has no hint to show. The next
// other change brings the rest of the rows back.
internal class PreviewMenuHint {

    private var last: LauncherPrefs? = null

    var shown = false
        private set

    // prefs: what the preview is to draw now, null for another page's.
    fun follow(prefs: LauncherPrefs?) {
        val before = last
        last = prefs
        when {
            before == null || prefs == null -> shown = false
            before != prefs -> shown = MenuHintLook.of(before) != MenuHintLook.of(prefs)
        }
    }
}
