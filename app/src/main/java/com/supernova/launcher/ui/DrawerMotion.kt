package com.supernova.launcher.ui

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

    val home = DrawerHomeLook()

    fun rest() {
        x = 0f
        y = 0f
        alpha = 1f
        scale = 1f
        content = 1f
        home.rest()
    }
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
}

// Nebula: each App drawer opening as arithmetic: how open the drawer is, 0
// to 1, gives the picture. Times and curves are the caller's.
internal object DrawerMotion {

    fun opening(transition: DrawerTransition, p: Float, room: DrawerRoom, out: DrawerPose) {
        out.rest()
        home(p, room, out.home)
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
        }
    }

    fun home(p: Float, room: DrawerRoom, out: DrawerHomeLook) {
        out.rest()
        out.alpha = DrawerOpenCurve.homeAlpha(p)
        out.y = -DrawerOpenCurve.homeShift(p) * room.height
    }

    fun mix(from: Float, to: Float, at: Float): Float = from + (to - from) * at
}
