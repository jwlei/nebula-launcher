package com.supernova.launcher.ui

import androidx.appcompat.app.AppCompatActivity
import com.supernova.launcher.R
import com.supernova.launcher.widget.ClockStyle
import com.supernova.launcher.widget.ClockStyles
import com.supernova.launcher.widget.ClockWidgetProvider

// Nebula: a Clock widget's own section of its Style screen. Each change is
// stored and the widget drawn again at once, which the screen's preview
// shows; Back stores the style it had back.
// Nebula: fresh is the style Default goes back to: the Clock line's own for
// a Clock line.
class ClockSection(
    private val activity: AppCompatActivity,
    private val widgetId: Int,
    private val fresh: ClockStyle
) : StyleSection {

    private val original = ClockStyles.of(activity, widgetId)
    private var style = original

    override val title: CharSequence = activity.getString(R.string.widget_clock_title)

    private fun apply(next: ClockStyle) {
        style = next
        ClockStyles.save(activity, widgetId, next)
        ClockWidgetProvider.update(activity, widgetId)
    }

    override fun addRows(rows: DialogRows) {
        rows.addChoice(
            R.string.clock_date,
            listOf(
                ClockStyle.DatePlace.BELOW to R.string.clock_date_below,
                ClockStyle.DatePlace.ABOVE to R.string.clock_date_above,
                ClockStyle.DatePlace.BESIDE to R.string.clock_date_beside,
                ClockStyle.DatePlace.HIDDEN to R.string.clock_date_hidden
            ),
            style.date
        ) { apply(style.copy(date = it)) }
        // Each style named by today's date in it, as the widget will show it.
        val today = System.currentTimeMillis()
        rows.addChoice(
            R.string.clock_date_style,
            ClockStyle.DateStyle.entries.map { it to it.ordinal },
            style.dateStyle,
            label = { ordinal ->
                val pattern = ClockWidgetProvider.datePattern(ClockStyle.DateStyle.entries[ordinal])
                android.text.format.DateFormat.format(pattern, today).toString()
            }
        ) { apply(style.copy(dateStyle = it)) }
        rows.addChoice(
            R.string.clock_align,
            listOf(
                ClockStyle.Align.START to R.string.clock_align_start,
                ClockStyle.Align.CENTER to R.string.clock_align_center,
                ClockStyle.Align.END to R.string.clock_align_end
            ),
            style.align
        ) { apply(style.copy(align = it)) }
        rows.addChoice(R.string.clock_font, FONTS, style.font) { apply(style.copy(font = it)) }
        val percent = { value: Int -> activity.getString(R.string.opacity_percent, value) }
        rows.addSlider(
            SliderSpec(R.string.clock_size, ClockStyle.MIN_SIZE..ClockStyle.MAX_SIZE, ClockStyle.STEP, percent),
            style.size
        ) { apply(style.copy(size = it)) }
        rows.addSlider(
            SliderSpec(
                R.string.clock_opacity, ClockStyle.MIN_OPACITY..ClockStyle.MAX_OPACITY, ClockStyle.STEP, percent
            ),
            style.opacity
        ) { apply(style.copy(opacity = it)) }
        rows.addSwitch(R.string.clock_tight, style.tight) { apply(style.copy(tight = it)) }
        rows.addSwitch(R.string.clock_gradient, style.gradient) { apply(style.copy(gradient = it)) }
        rows.addSwitch(R.string.clock_shadow, style.shadow) { apply(style.copy(shadow = it)) }
        rows.addSwitch(R.string.clock_alarm, style.showAlarm) { apply(style.copy(showAlarm = it)) }
    }

    override fun reset() = apply(fresh)

    override fun cancel() = apply(original)

    private companion object {
        val FONTS = listOf(
            ClockStyle.Font.REGULAR to R.string.clock_font_regular,
            ClockStyle.Font.LIGHT to R.string.clock_font_light,
            ClockStyle.Font.THIN to R.string.clock_font_thin,
            ClockStyle.Font.MEDIUM to R.string.clock_font_medium,
            ClockStyle.Font.BLACK to R.string.clock_font_black,
            ClockStyle.Font.CONDENSED to R.string.clock_font_condensed,
            ClockStyle.Font.SERIF to R.string.clock_font_serif,
            ClockStyle.Font.MONO to R.string.clock_font_mono
        )
    }
}
