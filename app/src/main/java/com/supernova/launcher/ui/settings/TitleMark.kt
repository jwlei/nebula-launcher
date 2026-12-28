package com.supernova.launcher.ui.settings

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils

// Nebula: what marks the title of the tab showing (SettingsTabTitles), in the
// room round the title's letters, so none takes any of its own.
internal enum class TitleMark {
    // A dot under the title's middle.
    DOT,

    // A short bar under its middle, which reaches over to the other title and
    // then lets go of the first.
    LINE,

    // A bar under the whole title, as the drawer's Classic tabs have
    // (tab_indicator_drawer).
    UNDERLINE,

    // A pill behind it, as the drawer's Bubble tabs (TabPill) and the selected
    // button in a settings row have (segment_background).
    PILL;

    // A title's letters: their middle and half their width, and the top and
    // the foot of the title with the room round them.
    class Spot(val middle: Float, val half: Float, val top: Float, val foot: Float)

    // at: how far the mark is from the first title to the second.
    fun draw(canvas: Canvas, first: Spot, second: Spot, at: Float, look: Look) {
        fun between(at: Float, of: (Spot) -> Float) = of(first) + (of(second) - of(first)) * at
        val middle = between(at, Spot::middle)
        val half = between(at, Spot::half)
        val under = between(at, Spot::foot) - look.room / 2f
        val dp = look.density
        when (this) {
            DOT -> canvas.drawCircle(middle, under, DOT_DP * dp / 2, look.solid)
            LINE -> {
                val ends = listOf(2 * at - 1, 2 * at).map { between(it.coerceIn(0f, 1f), Spot::middle) }
                look.bar(canvas, ends.min() - LINE_DP * dp / 2, ends.max() + LINE_DP * dp / 2, under)
            }
            UNDERLINE -> look.bar(canvas, middle - half, middle + half, under)
            PILL -> look.pill(
                canvas, middle - half - PILL_SIDE_DP * dp, between(at, Spot::top) + PILL_INSET_DP * dp,
                middle + half + PILL_SIDE_DP * dp, between(at, Spot::foot) - PILL_INSET_DP * dp
            )
        }
    }

    // room: under a title's letters, to its foot.
    class Look(val density: Float, val room: Int) {
        val solid = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val box = RectF()

        fun wear(@ColorInt accent: Int) {
            solid.color = accent
            tint.color = ColorUtils.setAlphaComponent(accent, PILL_ALPHA)
        }

        fun bar(canvas: Canvas, left: Float, right: Float, middle: Float) {
            val half = BAR_DP * density / 2
            box.set(left, middle - half, right, middle + half)
            canvas.drawRoundRect(box, half, half, solid)
        }

        fun pill(canvas: Canvas, left: Float, top: Float, right: Float, foot: Float) {
            box.set(left, top, right, foot)
            canvas.drawRoundRect(box, box.height() / 2, box.height() / 2, tint)
        }
    }

    private companion object {
        const val DOT_DP = 6f
        const val LINE_DP = 24f

        // tab_indicator_drawer's height.
        const val BAR_DP = 3f
        const val PILL_SIDE_DP = 14f
        const val PILL_INSET_DP = 4f

        // The accent's 22% of the selected button in a row (segment_background).
        const val PILL_ALPHA = 0x38
    }
}
