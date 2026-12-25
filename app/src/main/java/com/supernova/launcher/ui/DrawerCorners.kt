package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable

// Nebula: the drawer's top corners. bg_drawer's own, open or not, as they
// always were; or, with App drawer's Corners follow the screen on
// (DrawerExtras.drawerScreenCorners), as round as the screen's while the
// drawer moves and square once it is open, when only the display rounds them.
internal class DrawerCorners(private val sheet: GradientDrawable, private val context: Context) {

    var follow = false
        set(value) {
            field = value
            draw()
        }

    var screen = ScreenCorners.NONE
        set(value) {
            field = value
            draw()
        }

    // The bottom ones, which the sheet itself leaves square: 0 unknown.
    val screenBottom: Float get() = minOf(screen.bottomLeft, screen.bottomRight).toFloat()

    // Set for every frame of a pull, so only a change draws.
    var open = false
        set(value) {
            if (field == value) return
            field = value
            draw()
        }

    private fun draw() {
        sheet.cornerRadii = radii(screen.takeIf { follow }, open, context.dp(OWN_DP), context.dp(UNKNOWN_DP))
    }

    companion object {
        // bg_drawer's.
        private const val OWN_DP = 24f

        // The screen's, where the system doesn't say.
        private const val UNKNOWN_DP = 32f

        // screen: null when the drawer keeps its own corners.
        fun radii(screen: ScreenCorners?, open: Boolean, ownPx: Float, unknownPx: Float): FloatArray? = when {
            screen == null -> ScreenCorners.NONE.drawerRadii(ownPx)
            open -> null
            else -> screen.drawerRadii(unknownPx)
        }
    }
}
