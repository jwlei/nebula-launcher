package com.supernova.launcher.widget

// Nebula: which of the Clock's layouts a style draws, which of its date
// views shows, and its text sizes for the widget's box. Kept apart from the
// views so it can be tested: ClockWidgetProvider maps these to the layouts.
internal object ClockLayouts {

    // STACKED: the date above or below the time (widget_clock). LINE: one
    // line, the time at one end and the date at the other
    // (widget_clock_line). LINE_CENTERED: the two side by side in the middle
    // (widget_clock_line_center).
    enum class Kind { STACKED, LINE, LINE_CENTERED }

    // The date view before the time (above it, or left of it in a line) or
    // after it (below it, or right of it).
    enum class DateSlot { BEFORE, AFTER }

    // Text sizes in dp.
    data class Sizes(val timeDp: Float, val dateDp: Float)

    fun kind(style: ClockStyle): Kind = when {
        style.date != ClockStyle.DatePlace.BESIDE -> Kind.STACKED
        style.align == ClockStyle.Align.CENTER -> Kind.LINE_CENTERED
        else -> Kind.LINE
    }

    // The launcher keeps its left-to-right layout in every language, so in
    // a line Left puts the time at the left and the date at the right, and
    // Right the other way round, as Align does in the stacked Clock.
    fun shownDate(style: ClockStyle): DateSlot? = when (style.date) {
        ClockStyle.DatePlace.HIDDEN -> null
        ClockStyle.DatePlace.ABOVE -> DateSlot.BEFORE
        ClockStyle.DatePlace.BELOW -> DateSlot.AFTER
        ClockStyle.DatePlace.BESIDE ->
            if (style.align == ClockStyle.Align.END) DateSlot.BEFORE else DateSlot.AFTER
    }

    fun sizes(kind: Kind, widthDp: Int, heightDp: Int, sizePercent: Int): Sizes =
        if (kind == Kind.STACKED) stacked(widthDp, heightDp, sizePercent) else line(widthDp, heightDp, sizePercent)

    // The time fills about half the height and four digits fit the width.
    // In dp, not sp: worked out from the widget's box, it must fit that box
    // at any font size.
    private fun stacked(widthDp: Int, heightDp: Int, sizePercent: Int): Sizes {
        val fit = minOf(heightDp * TIME_OF_HEIGHT, widthDp * TIME_OF_WIDTH)
        val time = (fit * sizePercent / ClockStyle.FIT_SIZE).coerceIn(TIME_MIN_DP, TIME_MAX_DP)
        return Sizes(time, (fit * DATE_OF_TIME).coerceAtLeast(DATE_MIN_DP))
    }

    // One line: the time a little under half the height, small enough that
    // it and a long date share the width, and never taller than the box
    // inside its padding, whatever the Size, so a line one row tall never
    // clips. The date is half the time.
    private fun line(widthDp: Int, heightDp: Int, sizePercent: Int): Sizes {
        val fit = minOf(heightDp * LINE_TIME_OF_HEIGHT, widthDp * LINE_TIME_OF_WIDTH)
        val room = (heightDp - LINE_PADDING_DP) / LINE_HEIGHT
        val time = (fit * sizePercent / ClockStyle.FIT_SIZE).coerceAtMost(room).coerceAtLeast(LINE_MIN_DP)
        return Sizes(time, (time * LINE_DATE_OF_TIME).coerceAtLeast(LINE_MIN_DP))
    }

    // The line's time a step bolder than the font, so it reads first: 400
    // (regular) to 700 (bold), light to semi-bold.
    fun lineTimeWeight(font: ClockStyle.Font): Int = (font.weight + BOLDER).coerceAtMost(ClockStyle.BLACK_WEIGHT)

    private const val TIME_OF_HEIGHT = 0.5f
    private const val TIME_OF_WIDTH = 0.28f
    private const val TIME_MIN_DP = 28f
    private const val TIME_MAX_DP = 200f
    private const val DATE_OF_TIME = 0.28f
    private const val DATE_MIN_DP = 12f

    private const val LINE_TIME_OF_HEIGHT = 0.45f
    private const val LINE_TIME_OF_WIDTH = 0.14f
    private const val LINE_DATE_OF_TIME = 0.5f
    private const val LINE_MIN_DP = 11f
    // widget_clock_line's padding, top and bottom together.
    private const val LINE_PADDING_DP = 8
    // A line's height for its text size, with room for fonts taller than
    // Roboto (its own is about 1.17).
    private const val LINE_HEIGHT = 1.3f
    private const val BOLDER = 300
}
