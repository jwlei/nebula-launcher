package com.supernova.launcher.ui.settings.preview

import android.util.DisplayMetrics
import android.view.View.MeasureSpec
import com.supernova.launcher.ui.settings.PreviewKind
import kotlin.math.roundToInt

// Nebula: how tall the preview over a settings page may be, its card's
// padding included, so the rows under it keep most of the screen: a maximum,
// a preview that needs less stays small. In px of a dp size, whatever the
// font size. A preview on a colour sheet has no such limit.
//
// PreviewPane holds every preview to it. It tells the preview its room in the
// height it measures it with, which a view inside reads with inSpec in its
// own onMeasure, to fill it as suits it (fewer rows, one card). One that
// takes more all the same is drawn smaller, whole.
internal object PreviewRoom {

    const val NO_LIMIT = Int.MAX_VALUE

    // The most the preview's card takes on a page, in px.
    fun rest(screen: DisplayMetrics): Int = rest(screen.heightPixels, screen.density)

    fun rest(screenHeight: Int, density: Float): Int =
        minOf(REST_DP * density, screenHeight * REST_SHARE).coerceAtLeast(LEAST_DP * density).roundToInt()

    // The most it takes enlarged by a tap (PreviewSize), for what can't be
    // judged at rest. The Settings look's window keeps its tap to itself.
    fun large(kind: PreviewKind, screen: DisplayMetrics): Int = when (kind) {
        PreviewKind.SETTINGS -> rest(screen)
        else -> large(screen.heightPixels, screen.density)
    }

    fun large(screenHeight: Int, density: Float): Int =
        maxOf((screenHeight * LARGE_SHARE).roundToInt(), rest(screenHeight, density))

    // Whether enlarging shows any more of a preview now tall high, which
    // takes whole where nothing limits it.
    fun grows(tall: Int, whole: Int, large: Int, density: Float): Boolean =
        minOf(whole, large) - tall >= LEAST_GAIN_DP * density

    // How far a preview taller than its card moves up from the card's top to
    // have middle, a height in the card, in the card's middle: never past its
    // own foot. spare: the card's height less the preview's.
    fun stripShift(card: Int, middle: Int, spare: Int): Int = (card / 2 - middle).coerceIn(minOf(spare, 0), 0)

    // In a view's onMeasure: the height left for it in a pinned preview, in
    // px; null where there is no limit.
    fun inSpec(heightMeasureSpec: Int): Int? = MeasureSpec.getSize(heightMeasureSpec)
        .takeIf { it > 0 && MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED }

    // The scale at which a preview fits room. tallAt: its height, unscaled,
    // laid out as wide as its card is at that scale: the smaller it is drawn,
    // the wider, which can make it taller in turn (the dock).
    fun scale(room: Int, tallAt: (Float) -> Int): Float {
        var scale = 1f
        repeat(TRIES) {
            val tall = tallAt(scale)
            if ((tall * scale).roundToInt() <= room) return scale
            scale = room / tall.toFloat()
        }
        tallAt(scale)
        return scale
    }

    private const val REST_DP = 200f
    private const val REST_SHARE = 0.3f
    private const val LARGE_SHARE = 0.42f
    private const val LEAST_GAIN_DP = 16f

    // On a phone on its side, where a share of the height is too little for
    // a row of icons with their names and the arrow's corner under them.
    private const val LEAST_DP = 104f
    private const val TRIES = 3
}
