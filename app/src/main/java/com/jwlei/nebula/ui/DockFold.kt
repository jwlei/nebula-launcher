package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs

// Nebula: whether the home screen's foldable dock is expanded (DockRows): the
// rows always showing alone, or the whole dock with the rest above them. No
// views here, pure for tests: the activity sets what the prefs say, forwards
// what happens (on) and what keeps the dock open (hold), reads `expanded`
// and draws again when told it changed (DockFoldTouch, DockFoldHover and
// DockFoldMotion do the forwarding and the drawing). Nothing is stored: a dock starts
// folded.
class DockFold(private val onChanged: (expanded: Boolean) -> Unit = {}) {

    enum class Event {
        // A swipe on the dock itself.
        SWIPE_UP,
        SWIPE_DOWN,
        // A tap on the home screen outside the dock.
        TAP_OUTSIDE,
        BACK,
        // Home pressed, and the home pages left for the drawer, the search
        // or the feed. Not for another app: that is a launch, or the dock is
        // as it was on the way back.
        HOME,
        LEFT_HOME,
        // A drag left the dock: the pages under its upper rows are for
        // dropping on again.
        DRAG_LEFT,
        // An app, shortcut or the like launched from the dock.
        LAUNCHED,
        // The gesture action that expands a folded dock and folds an
        // expanded one.
        TOGGLE
    }

    // What needs the upper rows in reach. While any is up the dock is
    // expanded and nothing folds it.
    enum class Hold {
        // A drag hovering over the dock.
        DRAG,
        // Move item's spots over the dock (MoveItemMode). Not the home
        // screen's edit mode, which puts the dock away and shows a drawing
        // of it (EditHomeChrome).
        EDIT_MODE,
        // The long-press menu of a dock item in the upper rows.
        ITEM_MENU,
        // The resize frame of a dock widget in the upper rows.
        RESIZE
    }

    private var expandable = false
    private var closeOnLaunch = true
    private var open = false
    private val holds = mutableSetOf<Hold>()
    // Home, leaving or a launch came while something held the dock open: it
    // folds as the last hold lets go.
    private var foldsAfterHolds = false

    val expanded: Boolean get() = expandable && open

    // What the prefs say (DockRows.expandable, dockCloseOnLaunch). A dock
    // that no longer expands is folded.
    fun set(expandable: Boolean, closeOnLaunch: Boolean) = change {
        this.expandable = expandable
        this.closeOnLaunch = closeOnLaunch
        if (expandable && holds.isNotEmpty()) open = true
        if (!expandable) fold()
    }

    // Something happened. True when it was the dock's: it changed the dock
    // and goes no further. False lets it on to what it would do without a
    // foldable dock: a swipe up on the expanded dock to the home screen's own
    // (the drawer, usually), Back and a tap to whoever is next. Home, leaving
    // and a launch fold without ever being the dock's alone.
    fun on(event: Event): Boolean {
        val before = expanded
        change {
            if (!expandable) return@change
            when (event) {
                Event.SWIPE_UP -> open()
                Event.SWIPE_DOWN, Event.TAP_OUTSIDE, Event.BACK -> if (holds.isEmpty()) fold()
                Event.HOME, Event.LEFT_HOME, Event.DRAG_LEFT -> foldSoon()
                Event.LAUNCHED -> if (closeOnLaunch) foldSoon()
                Event.TOGGLE -> if (!open) open() else if (holds.isEmpty()) fold()
            }
        }
        return expanded != before && event in OWN
    }

    // Whether the event would be the dock's own as things are (on's true):
    // asked at a press, to keep the home screen's swipe from running too.
    fun takes(event: Event): Boolean = expandable && when (event) {
        Event.SWIPE_UP -> !open
        Event.SWIPE_DOWN, Event.TAP_OUTSIDE, Event.BACK -> open && holds.isEmpty()
        Event.TOGGLE -> !open || holds.isEmpty()
        else -> false
    }

    // `hold` is up or has let go. A dock that was folded stays expanded as
    // the last one lets go, until something folds it.
    fun hold(hold: Hold, up: Boolean) = change {
        if (up) holds += hold else holds -= hold
        if (expandable && holds.isNotEmpty()) open = true
        if (holds.isEmpty() && foldsAfterHolds) fold()
    }

    private fun open() {
        open = true
        foldsAfterHolds = false
    }

    private fun fold() {
        open = false
        foldsAfterHolds = false
    }

    private fun foldSoon() {
        if (holds.isEmpty()) fold() else foldsAfterHolds = open
    }

    private inline fun change(block: () -> Unit) {
        val before = expanded
        block()
        if (expanded != before) onChanged(expanded)
    }

    companion object {
        private val OWN = setOf(Event.SWIPE_UP, Event.SWIPE_DOWN, Event.TAP_OUTSIDE, Event.BACK, Event.TOGGLE)

        // How dark the home screen is behind the expanded dock, in percent:
        // as behind an open folder there. That is the Folders page's Darken
        // on the home screen, and until it is set what a folder that covers
        // the page has (FolderBehind.dimFor), as the expanded dock lies over
        // the page the way such a folder does. No setting of its own.
        fun shadePercent(prefs: LauncherPrefs): Int =
            FolderBehind.dimFor(FolderBehindEffect.DARKEN.read(prefs).at(FolderOver.HOME).now, fullScreen = true)
    }
}
