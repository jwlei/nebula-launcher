package com.supernova.launcher.ui.backdrop

import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

// Nebula: tells a screenshot of the hidden home screen from one of a turn.
// Android covers a turn with a frozen copy of the screen as it was, icons and
// all, for as long as its own bars take to draw themselves anew, and moves the
// wallpaper only then. An app is told of none of it, and waiting is a guess on
// a phone that is slow just then. So the window is hidden all but for a mark of
// a few pixels: one half in a colour picked for this one picture, the other in
// its opposite, as nothing else on the screen is. Only the window as it is now,
// in its place on the turned screen and with nothing over it, shows that: a
// screenshot without the mark is dropped, and in one with it the wallpaper
// beside it takes its place.
internal class ScreenMark(private val color: Int) {

    private var spot = Rect()
    private val halves = listOf(ColorDrawable(color), ColorDrawable(opposite(color)))

    // Hides the window. The mark is three quarters across and down: away from
    // the screen's edges, where a taskbar's rounded corners or a solid bar can
    // lie over it, and from its middle, which a turn goes round.
    fun hide(decor: View) {
        val onDecor = Rect(0, 0, SIZE, SIZE).apply {
            offset(decor.width - decor.width / QUARTER, decor.height - decor.height / QUARTER)
        }
        halves.forEachIndexed { i, half ->
            half.setBounds(onDecor.left + i * HALF, onDecor.top, onDecor.left + (i + 1) * HALF, onDecor.bottom)
            decor.overlay.add(half)
        }
        decor.clipBounds = onDecor
        val at = IntArray(2).also(decor::getLocationOnScreen)
        spot = Rect(onDecor).apply { offset(at[0], at[1]) }
    }

    fun show(decor: View) {
        decor.clipBounds = null
        halves.forEach(decor.overlay::remove)
    }

    // Takes the mark off the screenshot; false when it isn't there.
    fun takeOff(shot: Bitmap): Boolean {
        val beside = Rect(spot).apply { offset(-SIZE, 0) }
        val screen = Rect(0, 0, shot.width, shot.height)
        val there = screen.contains(spot) && screen.contains(beside) && isMark(shot.pixels(spot), color)
        if (there) shot.setPixels(shot.pixels(beside), 0, SIZE, spot.left, spot.top, SIZE, SIZE)
        return there
    }

    private fun Bitmap.pixels(at: Rect): IntArray =
        IntArray(SIZE * SIZE).also { getPixels(it, 0, SIZE, at.left, at.top, SIZE, SIZE) }

    companion object {
        const val SIZE = 8
        private const val HALF = SIZE / 2
        private const val QUARTER = 4
        private const val OPAQUE = 0xFF shl 24
        // A screenshot in the phone's own colours comes back a shade off; a
        // copy of the screen faded over the mark does by more.
        private const val SHADE = 12
        private const val CHANNEL = 0xFF
        private val CHANNELS = intArrayOf(0, 8, 16)

        fun random() = ScreenMark(Random.nextInt() or OPAQUE)

        fun opposite(color: Int): Int = color.inv() or OPAQUE

        // The mark in that colour, whole but for its outermost pixels.
        fun isMark(pixels: IntArray, color: Int): Boolean = pixels.indices.all { i ->
            val x = i % SIZE
            val y = i / SIZE
            val edge = x == 0 || x == SIZE - 1 || y == 0 || y == SIZE - 1
            edge || alike(pixels[i], if (x < HALF) color else opposite(color))
        }

        private fun alike(a: Int, b: Int): Boolean =
            CHANNELS.all { abs((a ushr it and CHANNEL) - (b ushr it and CHANNEL)) <= SHADE }
    }
}
