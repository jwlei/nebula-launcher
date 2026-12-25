package com.supernova.launcher.ui

import kotlin.math.hypot
import kotlin.math.max

// Nebula: one picture of the drawer and of the home screen behind it, at one
// moment of an opening or a closing. DrawerMotion fills it in; the drawer
// and its settings preview draw it. In px, but for alpha and scale.
internal class DrawerPose {
    var x = 0f
    var y = 0f
    var alpha = 1f
    var scale = 1f

    // The opacity of what is on the sheet: all but the search field.
    var content = 1f

    val window = DrawerWindow()
    val home = DrawerHomeLook()

    fun rest() {
        x = 0f
        y = 0f
        alpha = 1f
        scale = 1f
        content = 1f
        window.on = false
        home.rest()
    }
}

// The part of the sheet that shows, in the sheet, with round corners. Off,
// all of it does.
internal class DrawerWindow {
    var on = false
    var left = 0f
        private set
    var top = 0f
        private set
    var right = 0f
        private set
    var bottom = 0f
        private set
    var radius = 0f
        private set

    fun set(left: Float, top: Float, right: Float, bottom: Float, radius: Float) {
        on = true
        this.left = left
        this.top = top
        this.right = right
        this.bottom = bottom
        this.radius = radius
    }

    fun set(from: DrawerWindow) {
        set(from.left, from.top, from.right, from.bottom, from.radius)
        on = from.on
    }

    fun circle(x: Float, y: Float, radius: Float) = set(x - radius, y - radius, x + radius, y + radius, radius)
}

// The home screen behind it.
internal class DrawerHomeLook {
    var alpha = 1f
    var y = 0f

    fun rest() {
        alpha = 1f
        y = 0f
    }
}

// What the drawer has to move in. Its height is the sheet's whole travel.
internal class DrawerRoom {
    var width = 0f
    var height = 0f

    // Where a circle grows from.
    var startX = 0f
    var startY = 0f
}

// Nebula: each App drawer opening as arithmetic: how open the drawer is, 0
// to 1, gives the picture. Times and curves are the caller's.
internal object DrawerMotion {

    fun opening(transition: DrawerTransition, p: Float, room: DrawerRoom, out: DrawerPose) {
        out.rest()
        home(transition, p, room, out.home)
        when (transition) {
            DrawerTransition.SLIDE_UP, DrawerTransition.ROWS_RISE -> {
                out.y = (1f - p) * room.height
                out.content = DrawerOpenCurve.contentAlpha(p)
            }
            DrawerTransition.ZOOM -> {
                out.alpha = p
                out.scale = mix(DrawerOpenCurve.ZOOM_FROM, 1f, p)
            }
            DrawerTransition.FADE, DrawerTransition.NONE -> out.alpha = p
            DrawerTransition.CIRCLE ->
                if (p < 1f) out.window.circle(room.startX, room.startY, reach(room) * p)
        }
    }

    // It drifts up behind a sheet that slides, zooms or fades in, and only
    // fades behind the others.
    fun home(transition: DrawerTransition, p: Float, room: DrawerRoom, out: DrawerHomeLook) {
        out.rest()
        out.alpha = DrawerOpenCurve.homeAlpha(p)
        if (!transition.cuts) out.y = drift(p, room)
    }

    fun drift(p: Float, room: DrawerRoom): Float = -DrawerOpenCurve.homeShift(p) * room.height

    // From where the circle starts to the corner farthest from it.
    fun reach(room: DrawerRoom): Float =
        hypot(max(room.startX, room.width - room.startX), max(room.startY, room.height - room.startY))

    fun mix(from: Float, to: Float, at: Float): Float = from + (to - from) * at
}
