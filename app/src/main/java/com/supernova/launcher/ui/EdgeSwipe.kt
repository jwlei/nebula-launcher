package com.supernova.launcher.ui

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.recyclerview.widget.RecyclerView

// Nebula: tells a swipe past a folder's first or last page from one that
// turned it, by the list's own scroll states. The list takes the drag there
// too, but has nowhere to scroll (Supernova #687).
//
// TalkBack's two-finger swipe comes in as such a drag: Android hands the app
// one of the fingers. Its scroll actions never get this far, as it doesn't
// send one the list has stopped offering.
//
// A Folder widget's list never sees such a drag: FolderWidgetScroll leaves it
// to the home pages, which say the page they turn to or stay on.
internal class EdgeSwipe {
    private var state = RecyclerView.SCROLL_STATE_IDLE
    private var dragged = false
    private var moved = false

    fun scrolled(dx: Int) {
        if (dx != 0) moved = true
    }

    // Whether the list came to rest from a drag that moved nothing.
    fun endedAt(next: Int): Boolean {
        if (state == RecyclerView.SCROLL_STATE_IDLE) {
            dragged = false
            moved = false
        }
        state = next
        if (next == RecyclerView.SCROLL_STATE_DRAGGING) dragged = true
        return next == RecyclerView.SCROLL_STATE_IDLE && dragged && !moved
    }

    companion object {
        // Whether such a swipe has the page said again: only to a screen
        // reader, and not in a folder of one page, whose opening names no
        // page either (folderOpenedPaneTitle).
        fun repeats(page: Int, pages: Int, exploring: Boolean): Boolean =
            exploring && pages > 1 && (page == 0 || page == pages - 1)

        fun exploring(context: Context): Boolean =
            context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
}
