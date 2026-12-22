package com.supernova.launcher.ui

import android.view.View
import com.google.android.material.bottomsheet.BottomSheetBehavior

// Nebula: keeps a sheet of the home screen's own (the drawer, edit mode's
// widgets) out of every touch while it is hidden. Off screen, it is still
// asked about each one, and takes a move it has no press for as its own: a
// widget stack that turns sideways keeps the press to itself and gives a
// swipe up back (WidgetStackView.decide). The sheet then flew open as the
// finger let go, and a list in the stack never got to scroll.
internal fun BottomSheetBehavior<*>.keepOutWhileHidden() {
    isDraggable = state != BottomSheetBehavior.STATE_HIDDEN
    addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
        override fun onStateChanged(bottomSheet: View, newState: Int) {
            isDraggable = newState != BottomSheetBehavior.STATE_HIDDEN
        }

        override fun onSlide(bottomSheet: View, slideOffset: Float) = Unit
    })
}
