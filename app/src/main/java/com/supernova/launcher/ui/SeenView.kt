package com.supernova.launcher.ui

import android.graphics.Rect
import android.view.View

// Nebula: whether any of the view can be seen where it stands in its window:
// not on a home page beside the one in view, which is laid out off the screen,
// nor under the drawer, the feed or search, which fade the home screen out and
// leave it there.
internal fun View.isSeen(): Boolean =
    isShown && getGlobalVisibleRect(Rect()) &&
        generateSequence(this) { it.parent as? View }.none { it.alpha < FADED_OUT }

private const val FADED_OUT = 0.01f
