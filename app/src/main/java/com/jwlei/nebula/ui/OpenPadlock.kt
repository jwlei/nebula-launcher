package com.jwlei.nebula.ui

import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.TooltipCompat
import androidx.core.view.isVisible

// Nebula: a small open padlock (view_open_padlock.xml) while a lock is off for
// a change made now: a tap puts the lock on again at once. It goes as the lock
// goes on or Nebula is left. Not for a layout unlocked for good, in Settings.
internal class OpenPadlock(private val view: View, onLock: () -> Unit) {

    init {
        TooltipCompat.setTooltipText(view, view.contentDescription)
        view.setOnClickListener { onLock() }
    }

    fun show(on: Boolean, topPx: Int? = null) {
        if (view.isVisible != on) view.isVisible = on
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (topPx == null || params.topMargin == topPx) return
        params.topMargin = topPx
        view.layoutParams = params
    }
}
