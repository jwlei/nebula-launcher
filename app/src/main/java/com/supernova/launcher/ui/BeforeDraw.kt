package com.supernova.launcher.ui

import android.view.View
import android.view.ViewTreeObserver

// Nebula: runs `change` once, after the layout running now and before its frame
// is drawn. True from it, for a change that needs a new layout, drops that
// frame: the last one stays up until the new layout is drawn. Posted instead,
// the change came a frame or more after the old layout had shown.
internal fun View.beforeDraw(change: () -> Boolean) {
    viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean {
            viewTreeObserver.removeOnPreDrawListener(this)
            return !change()
        }
    })
}
