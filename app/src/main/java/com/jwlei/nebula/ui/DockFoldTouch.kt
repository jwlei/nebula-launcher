package com.jwlei.nebula.ui

import kotlin.math.abs

// Nebula: the touches that fold and expand the home screen's dock
// (DockFold), decided from where the finger is alone, pure for tests. The
// activity tells it of each press and move and does what it says: keeps the
// home screen's own swipe out of a swipe the dock will take, and takes the
// stream from the views under the finger when it has taken one.
//
// A swipe up or down that starts on the dock, on an icon, an empty slot or
// the bar's padding, is the dock's when it would change it: up on the folded
// dock, down on the expanded one. Never where the pressed icon or widget has
// that swipe itself. The other way it is the home screen's as ever: up on
// the expanded dock opens the drawer. A press anywhere else folds the
// expanded dock and is used up by that.
class DockFoldTouch(private val fold: DockFold) {

    enum class Way(val event: DockFold.Event) {
        UP(DockFold.Event.SWIPE_UP),
        DOWN(DockFold.Event.SWIPE_DOWN);

        companion object {
            // The way of a finger gone (dx, dy): at least `min` up or down
            // and more than sideways, else null.
            fun of(dx: Float, dy: Float, min: Float): Way? = when {
                abs(dy) <= abs(dx) -> null
                dy <= -min -> UP
                dy >= min -> DOWN
                else -> null
            }
        }
    }

    // Swipe up to expand (dockSwipeExpands): off, a swipe up on the folded
    // dock goes to the home screen, as one on the expanded dock does.
    var swipeExpands = true

    // Whether a swipe up on the dock expands it as things are.
    val expandsOnSwipe: Boolean get() = Way.UP in taken

    private val taken: Set<Way>
        get() = Way.entries.filterTo(mutableSetOf()) { (it != Way.UP || swipeExpands) && fold.takes(it.event) }

    // The ways the dock takes a swipe of this press, until it has taken one.
    private var armed: Set<Way> = emptySet()
    // Those of them it takes only at the lift (pressOnDock).
    private var atLift: Set<Way> = emptySet()
    private var startX = 0f
    private var startY = 0f
    private var outside = false

    // A press off the dock, before anything else reads it. True when it
    // folded the dock: the press and all that follows it to the lift are
    // dropped (swallows), so it opens nothing under the finger.
    fun pressOutside(): Boolean {
        armed = emptySet()
        outside = fold.on(DockFold.Event.TAP_OUTSIDE)
        return outside
    }

    // A press off the expanded dock that something else on the dock took for
    // its own, as the resize frame's that takes it down: dropped to the lift
    // too, and the dock stays as it is. True where it is dropped; with a
    // folded dock the home screen isn't behind anything and has the press.
    fun usedOutside(): Boolean {
        armed = emptySet()
        outside = fold.expanded
        return outside
    }

    // The rest of a stream whose press was used up: true to drop the
    // event. `ends` for the lift or a cancel.
    fun swallows(ends: Boolean): Boolean {
        val swallowed = outside
        if (ends) outside = false
        return swallowed
    }

    // A press on the dock. The ways returned are the dock's from here: the
    // caller keeps the home screen's swipe and the drawer's pull out of
    // them. `free` is false while something else holds the press (a drag
    // armed, a menu up); `claimed` are the ways a widget under it scrolls,
    // or a double tap's own swipe goes.
    // `systems` are the ways the system may take a swipe from there itself,
    // for Home or the one-handed mode: it does so mid-move, so the dock waits
    // for the lift (lifted), which never comes then, or both would run.
    fun pressOnDock(
        x: Float,
        y: Float,
        free: Boolean,
        claimed: Set<Way> = emptySet(),
        systems: Set<Way> = emptySet()
    ): Set<Way> {
        outside = false
        startX = x
        startY = y
        atLift = systems
        armed = if (free) taken - claimed else emptySet()
        return armed
    }

    // Any other press: nothing of this stream is the dock's.
    fun pressElsewhere() {
        outside = false
        armed = emptySet()
    }

    // The pressed icon has swipes of its own these ways, which win. The
    // home screen's swipe stays out of them all the same: the icon sees to
    // that itself.
    fun iconClaims(ways: Set<Way>) {
        armed = armed - ways
    }

    // A second finger landed: it is a two-finger gesture from there, the
    // home screen's.
    fun secondFinger() {
        armed = emptySet()
    }

    // The finger moved. True when it has gone `min` up or down, more than
    // sideways, a way that is the dock's, and the dock changed: the caller
    // cancels what is under the finger and holds the rest of the stream.
    // `free` as at the press.
    fun moved(x: Float, y: Float, min: Float, free: Boolean = true): Boolean {
        val dx = x - startX
        val dy = y - startY
        // Gone sideways that far, it is a page turn or an icon's swipe.
        if (!free || (abs(dx) >= min && abs(dx) >= abs(dy))) armed = emptySet()
        val way = Way.of(dx, dy, min)
        return way !in atLift && take(way)
    }

    // The finger was lifted: a swipe left to the lift is taken now. True as
    // for moved.
    fun lifted(x: Float, y: Float, min: Float, free: Boolean = true): Boolean {
        val taken = free && take(Way.of(x - startX, y - startY, min))
        armed = emptySet()
        return taken
    }

    private fun take(way: Way?): Boolean {
        if (way == null || way !in armed) return false
        armed = emptySet()
        return fold.on(way.event)
    }
}
