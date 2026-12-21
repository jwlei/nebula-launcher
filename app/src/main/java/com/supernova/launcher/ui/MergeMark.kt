package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.data.LauncherPrefs

// Nebula: an item a drag is held over long enough to make a folder with
// grows a little, and goes back when the drag moves on: the same in the
// dock and in the drawer's list (LiveDragController, DrawerReorderDrag).
object MergeMark {

    const val SCALE = 1.15f
    const val MS = 120L

    // on: the drag is over it. With the launcher's animations off (or its
    // settings not read yet: null), it is simply that size.
    fun show(view: View, on: Boolean, prefs: LauncherPrefs?) {
        val scale = if (on) SCALE else 1f
        view.animate().cancel()
        if (prefs != null && Animations.enabled(prefs)) {
            view.animate().scaleX(scale).scaleY(scale)
                .setDuration(Animations.duration(prefs, MS))
                .setInterpolator(Motion.OUT)
                .start()
        } else {
            view.scaleX = scale
            view.scaleY = scale
        }
    }
}
