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

    // The opacity of what is on the sheet: the search field, and all else.
    var content = 1f
    var field = 1f

    // How far below their place the apps are.
    var rise = 0f

    val window = DrawerWindow()
    val home = DrawerHomeLook()

    fun rest() {
        x = 0f
        y = 0f
        alpha = 1f
        scale = 1f
        content = 1f
        field = 1f
        rise = 0f
        window.on = false
        home.rest()
    }

    fun set(other: DrawerPose) {
        x = other.x
        y = other.y
        alpha = other.alpha
        scale = other.scale
        content = other.content
        field = other.field
        rise = other.rise
        window.set(other.window)
        home.set(other.home)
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

    // Part of the way from one to all of the room, whose corners the screen's are.
    fun opened(from: DrawerWindow, room: DrawerRoom, at: Float) = set(
        DrawerMotion.mix(from.left, 0f, at), DrawerMotion.mix(from.top, 0f, at),
        DrawerMotion.mix(from.right, room.width, at), DrawerMotion.mix(from.bottom, room.height, at),
        DrawerMotion.mix(from.radius, room.corner, at)
    )

    fun between(from: DrawerWindow, to: DrawerWindow, at: Float) = set(
        DrawerMotion.mix(from.left, to.left, at), DrawerMotion.mix(from.top, to.top, at),
        DrawerMotion.mix(from.right, to.right, at), DrawerMotion.mix(from.bottom, to.bottom, at),
        DrawerMotion.mix(from.radius, to.radius, at)
    )

    // All of the room, and so off: only what it opens or closes from.
    fun whole(room: DrawerRoom) {
        set(0f, 0f, room.width, room.height, room.corner)
        on = false
    }
}

// The home screen behind it.
internal class DrawerHomeLook {
    var alpha = 1f
    var x = 0f
    var y = 0f
    var scale = 1f

    fun rest() {
        alpha = 1f
        x = 0f
        y = 0f
        scale = 1f
    }

    fun set(other: DrawerHomeLook) {
        alpha = other.alpha
        x = other.x
        y = other.y
        scale = other.scale
    }
}

// What the drawer has to move in. Its height is the sheet's whole travel.
internal class DrawerRoom {
    var width = 0f
    var height = 0f

    var density = 1f

    // Where the end side is: 1 at the right, -1 in a right-to-left language.
    var side = 1

    // The screen's own corners, 0 where it doesn't say.
    var corner = 0f

    // Where a circle grows from.
    var startX = 0f
    var startY = 0f

    // The dock's plate, or the strip at the foot that stands in for one.
    val dock = DrawerWindow()
}

// Nebula: each App drawer opening as arithmetic: how open the drawer is, 0
// to 1, gives the picture. Times and curves are the caller's.
internal object DrawerMotion {
    // The card is there by a sixth of the way.
    private const val CARD_FADE = 6f
    private const val CARD_RISE_DP = 24f
    private const val STRIP_DP = 6f

    // How far the home screen goes aside, of the screen's width.
    private const val GIVES_WAY = 0.25f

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
            DrawerTransition.FROM_SIDE -> out.x = room.side * (1f - p) * room.width
            DrawerTransition.FROM_DOCK -> {
                if (p < 1f) out.window.opened(room.dock, room, p)
                out.alpha = (p * CARD_FADE).coerceIn(0f, 1f)
                out.content = DrawerOpenCurve.contentAlpha(p)
                out.field = out.content
                out.rise = CARD_RISE_DP * room.density * (1f - p)
            }
        }
    }

    // It drifts up behind a sheet that slides, zooms or fades in, and only
    // fades behind the others.
    fun home(transition: DrawerTransition, p: Float, room: DrawerRoom, out: DrawerHomeLook) {
        out.rest()
        if (transition == DrawerTransition.FROM_SIDE) {
            out.alpha = 1f - p
            // Back in its place once it can't be seen: drops land by it.
            if (p < 1f) out.x = -room.side * p * room.width * GIVES_WAY
        } else {
            out.alpha = DrawerOpenCurve.homeAlpha(p)
            if (!transition.cuts) out.y = drift(p, room)
        }
    }

    fun drift(p: Float, room: DrawerRoom): Float = -DrawerOpenCurve.homeShift(p) * room.height

    // From where the circle starts to the corner farthest from it.
    fun reach(room: DrawerRoom): Float =
        hypot(max(room.startX, room.width - room.startX), max(room.startY, room.height - room.startY))

    // With no dock, or one with no plate.
    fun strip(room: DrawerRoom, out: DrawerWindow) {
        val thick = STRIP_DP * room.density
        out.set(0f, room.height - thick, room.width, room.height, thick / 2f)
    }

    fun mix(from: Float, to: Float, at: Float): Float = from + (to - from) * at
}
