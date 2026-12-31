package com.jwlei.nebula.ui

// Nebula: a drag over the home screen's foldable dock (DockFold). Held over
// the dock for a moment it expands it, so the upper rows can be dropped on,
// and keeps it so while it is there. Leaving the dock folds it again: the
// expanded rows lie over the page, which a drag carried out of the dock is
// for. Let go over the dock, the dock stays as the drop left it. Pure for
// tests: `later` runs its block after the hover's delay and returns what
// calls that off.
class DockFoldHover(private val fold: DockFold, private val later: (() -> Unit) -> (() -> Unit)) {

    private var over = false
    private var callOff: (() -> Unit)? = null

    // Each move of a drag: whether it is aimed at the dock.
    fun onDrag(overDock: Boolean) {
        if (overDock == over) return
        over = overDock
        callOff?.invoke()
        callOff = null
        if (overDock) {
            callOff = later {
                callOff = null
                fold.hold(DockFold.Hold.DRAG, up = true)
            }
        } else {
            fold.hold(DockFold.Hold.DRAG, up = false)
            fold.on(DockFold.Event.DRAG_LEFT)
        }
    }

    // The drag is over, dropped or called off.
    fun onDragEnded() {
        over = false
        callOff?.invoke()
        callOff = null
        fold.hold(DockFold.Hold.DRAG, up = false)
    }
}
