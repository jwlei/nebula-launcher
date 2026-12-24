package com.supernova.launcher.ui.backdrop

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

// Nebula: tells a screenshot of the hidden home screen from one of a turn.
// Android covers a turn with a frozen copy of the screen as it was, icons and
// all, for as long as its own bars take to draw themselves anew, and moves the
// wallpaper only then. An app is told of none of it, and waiting is a guess on
// a phone that is slow just then. So all the window draws is wiped but for five
// marks of a few pixels, black and white in an order drawn for this one picture.
// Only the window as it is now, in its place on the turned screen and with
// nothing over it, shows them: a screenshot without every one is dropped, and in
// one with them the wallpaper beside each takes its place. Five, as the copy may
// cover a part of the screen alone: a foldable's narrow screen lies over the
// left half of the wide one.
internal class ScreenMark(private val orders: List<Int>) {

    // Where the marks are, on the window and on the screen.
    private var drawn = emptyList<Rect>()
    private var spots = emptyList<Rect>()

    // Over all else the window draws, its background, the shades under the
    // bars and what other overlays lie on it.
    private val cover = object : Drawable() {
        private val paint = Paint()

        override fun draw(canvas: Canvas) {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            drawn.forEachIndexed { i, at ->
                for (cell in 0 until CELLS) {
                    val left = at.left + cell % 2 * HALF.toFloat()
                    val top = at.top + cell / 2 * HALF.toFloat()
                    paint.color = if (isWhite(orders[i], cell)) Color.WHITE else Color.BLACK
                    canvas.drawRect(left, top, left + HALF, top + HALF, paint)
                }
            }
        }

        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    fun hide(decor: View) {
        drawn = places(decor.width, decor.height)
        cover.setBounds(0, 0, decor.width, decor.height)
        decor.overlay.add(cover)
        val at = IntArray(2).also(decor::getLocationOnScreen)
        spots = drawn.map { Rect(it).apply { offset(at[0], at[1]) } }
    }

    fun show(decor: View) = decor.overlay.remove(cover)

    // Takes the marks off the screenshot; false when one of them isn't there.
    fun takeOff(shot: Bitmap): Boolean {
        val screen = Rect(0, 0, shot.width, shot.height)
        val there = spots.isNotEmpty() && spots.indices.all { i ->
            screen.contains(spots[i]) && screen.contains(spots[i].beside()) && isMark(shot.pixels(spots[i]), orders[i])
        }
        if (there) {
            spots.forEach { shot.setPixels(shot.pixels(it.beside()), 0, SIZE, it.left, it.top, SIZE, SIZE) }
        }
        return there
    }

    private fun Rect.beside() = Rect(this).apply { offset(-SIZE, 0) }

    private fun Bitmap.pixels(at: Rect): IntArray =
        IntArray(SIZE * SIZE).also { getPixels(it, 0, SIZE, at.left, at.top, SIZE, SIZE) }

    companion object {
        const val SIZE = 8
        private const val HALF = SIZE / 2
        private const val CELLS = 4
        private const val QUARTER = 4
        private const val LAST = QUARTER - 1
        const val MARKS = 5
        // Neither all black nor all white, which a screen has plenty of.
        private const val FIRST_ORDER = 1
        private const val LAST_ORDER = 14
        // How far a pixel may be off, of 255. Black and white come through a
        // screen's own colours as they are, where a colour is rounded on the
        // way. A copy of the screen on its way out shows in one of the two by
        // half its strength or more: up to a fortieth of it passes for none.
        private const val SHADE = 3
        private const val CHANNEL = 0xFF
        private val CHANNELS = intArrayOf(0, 8, 16)

        fun random() = ScreenMark(List(MARKS) { Random.nextInt(FIRST_ORDER, LAST_ORDER + 1) })

        // The middle of each quarter of the screen, and of the whole. Away from
        // its edges, where a taskbar's rounded corners or a solid bar can lie.
        private fun places(width: Int, height: Int): List<Rect> {
            val across = width / QUARTER
            val down = height / QUARTER
            return listOf(1 to 1, LAST to 1, 2 to 2, 1 to LAST, LAST to LAST).map { (x, y) ->
                Rect(x * across, y * down, x * across + SIZE, y * down + SIZE)
            }
        }

        fun isWhite(order: Int, cell: Int): Boolean = order shr cell and 1 == 1

        // The mark in that order, whole but for its outermost pixels.
        fun isMark(pixels: IntArray, order: Int): Boolean = pixels.indices.all { i ->
            val x = i % SIZE
            val y = i / SIZE
            val edge = x == 0 || x == SIZE - 1 || y == 0 || y == SIZE - 1
            edge || isShade(pixels[i], if (isWhite(order, y / HALF * 2 + x / HALF)) CHANNEL else 0)
        }

        private fun isShade(pixel: Int, value: Int): Boolean =
            CHANNELS.all { abs((pixel ushr it and CHANNEL) - value) <= SHADE }
    }
}
