package com.jwlei.nebula.ui

import kotlin.math.pow

// The drawer's open choreography as functions of open progress: 0 is the
// sheet parked off screen, 1 is open. Fractions are of the sheet's full
// travel (its height), so a finger pull and the animated slide read the
// same curve.
//
// Tuned frame by frame (2026-09-19, a swipe-up flick and a 1.2 s drag
// on the Galaxy): the desktop drifts up at about a
// quarter of the finger's pace and is gone after roughly 700 px of the
// 1870 px travel, dropping fastest at the start; a scrim over the
// wallpaper darkens linearly to about half; and the sheet's content is
// invisible until the sheet is nearly half way up, then fades in over the
// next 40% - until then the sheet is a bare panel with the search row on
// its top edge. The fling settles in about 240 ms, decelerating.
//
// Nebula: upstream has the desktop gone and the apps coming in at 20%, and
// a search bar by the dock grow into the drawer's own (e45a6093). Left out.
object DrawerOpenCurve {
    // Progress at which the desktop has fully faded.
    const val HOME_FADE_END = 0.3f
    // Desktop drift per unit of sheet travel while it can still be seen.
    const val HOME_DRIFT = 0.25f
    // Progress by which the drift has returned to rest, unseen.
    private const val HOME_DRIFT_REST = 0.5f
    const val CONTENT_FADE_START = 0.35f
    private const val KEYBOARD_START = 0.25f
    const val CONTENT_FADE_END = 0.7f
    const val DIM_MAX = 100
    const val DIM_DEFAULT = 50

    // The animated opens and closes, before the Animation speed pref: the
    // slide, and Zoom and Fade, which play in place. All of them ease out
    // (Motion.OUT), the closes too: a close that starts slowly reads as lag.
    const val SLIDE_MS = 240L
    const val SLIDE_CLOSE_MS = 180L
    const val IN_PLACE_MS = 200L

    // Nebula: Circle, Card from dock and Slide from side.
    const val CIRCLE_MS = 260L
    const val CIRCLE_CLOSE_MS = 180L
    const val DOCK_MS = 260L
    const val DOCK_CLOSE_MS = 200L
    const val SIDE_MS = 220L
    const val SIDE_CLOSE_MS = 180L

    // Nebula: the closings of their own (DrawerClosing).
    const val DROP_MS = 160L
    const val INTO_DOCK_MS = 200L
    const val FADE_OUT_MS = 120L

    // Zoom comes in from twice its size, as if from in front of the
    // screen, and leaves the same way, on every open and close.
    const val ZOOM_FROM = 2f

    fun homeAlpha(progress: Float): Float {
        val t = (progress / HOME_FADE_END).coerceIn(0f, 1f)
        // Convex: a quarter of the desktop goes in the first 5% of travel.
        return 1f - t.pow(0.7f)
    }

    // How far above its rest position the desktop sits, as a fraction of the
    // sheet's height. It rises with the finger while it can be seen, then
    // eases back to rest while invisible, so an open drawer leaves the pager
    // exactly where drops and taps expect it.
    fun homeShift(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        val peak = HOME_DRIFT * HOME_FADE_END
        return when {
            p <= HOME_FADE_END -> HOME_DRIFT * p
            p < HOME_DRIFT_REST -> peak * (HOME_DRIFT_REST - p) / (HOME_DRIFT_REST - HOME_FADE_END)
            else -> 0f
        }
    }

    fun contentAlpha(progress: Float): Float =
        ((progress - CONTENT_FADE_START) / (CONTENT_FADE_END - CONTENT_FADE_START)).coerceIn(0f, 1f)

    // Use the same curve in both directions so reversing a swipe stays smooth.
    fun keyboardProgress(progress: Float): Float =
        ((progress - KEYBOARD_START) / (1f - KEYBOARD_START)).coerceIn(0f, 1f)

    // Nebula: dim is Wallpaper dim, 0-100 (LauncherPrefs.drawer.drawerBgDim): how
    // dark the wallpaper is behind the open drawer, or behind a search window
    // (searchHold) while the drawer closes. Its default, 50, is the dim the
    // drawer always had. Upstream dims during the transition alone.
    fun scrimAlpha(progress: Float, dim: Int = DIM_DEFAULT, searchHold: Float = 0f): Float =
        maxOf(progress.coerceIn(0f, 1f), searchHold.coerceIn(0f, 1f)) * dim.coerceIn(0, DIM_MAX) / DIM_MAX
}
