package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a window or menu set to blur (a folder's card, the long-press
// menu, a feed card, Search by index's buttons, the A-Z list's apps) opens
// over icons and text, and can be read only with the blur under it. Where
// that can't be drawn - before Android 11, or with no picture of the
// wallpaper taken (the accessibility service never on) - its opacity is
// raised to FLOOR, and its text worked out on that (Styles.resolve).
// Panels, bars and the home screen lie on the wallpaper alone and keep theirs.
object BlurFallback {

    const val FLOOR = 0.9f

    // Whether surfaces can draw the wallpaper's blur now: Android 11 and up,
    // and a picture of it is kept, or not known yet to be missing.
    fun canBlur(): Boolean = Backdrop.supported() && !Backdrop.knownMissing

    // The surfaces drawn at FLOOR at least: those of the windows and menus
    // kind that ask for a blur that can't be drawn.
    fun floored(prefs: LauncherPrefs, canBlur: Boolean): Set<SurfaceId> =
        if (canBlur) {
            emptySet()
        } else {
            SurfaceGroup.WINDOWS.surfaces.filter { BackdropStrength.of(prefs, it) > 0 }.toSet()
        }

    // Nebula: the search window wears the drawer's colour and blur
    // (SearchController), but opens over the home screen's icons as a window
    // does: floored too without that blur. The drawer keeps its opacity.
    fun searchFloored(prefs: LauncherPrefs, canBlur: Boolean): Boolean =
        !canBlur && BackdropStrength.of(prefs, SurfaceId.DRAWER) > 0

    // A surface's opacity, 0 to 1, as drawn: alpha as its style sets it, or
    // null for its colour's own (base's alpha channel), raised to FLOOR if it
    // is floored. Null, as given, when nothing changes.
    fun alpha(alpha: Float?, base: Int, floored: Boolean): Float? {
        if (!floored) return alpha
        val own = alpha ?: ((base ushr ALPHA_SHIFT) / OPAQUE)
        return if (own >= FLOOR) alpha else FLOOR
    }

    private const val ALPHA_SHIFT = 24
    private const val OPAQUE = 255f
}
