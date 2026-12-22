package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the one icon a drop would make a folder with, marked (MergeMark)
// until the drag moves on: in the dock (LiveDragController) and on a page
// (WorkspaceDrops).
class MergeHover {

    private var marked: View? = null

    // icon: null for none. prefs: as MergeMark takes them.
    fun show(icon: View?, prefs: LauncherPrefs?) {
        if (icon === marked) return
        marked?.let { MergeMark.show(it, on = false, prefs) }
        marked = icon
        icon?.let { MergeMark.show(it, on = true, prefs) }
    }
}
