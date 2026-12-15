package com.supernova.launcher.ui

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.widget.ClockStyle
import com.supernova.launcher.widget.ClockStyles
import com.supernova.launcher.widget.ClockWidgetProvider

// Nebula: a Clock widget's style, from its hold menu. Each change is stored
// and the widget drawn again at once, so the widget is its own preview;
// Cancel stores the style it had back.
class ClockStyleDialog(private val activity: AppCompatActivity, private val widgets: WidgetController) {

    fun show(widgetId: Int, widgetView: View) {
        val original = ClockStyles.of(activity, widgetId)
        var style = original
        fun apply(next: ClockStyle) {
            style = next
            ClockStyles.save(activity, widgetId, next)
            ClockWidgetProvider.update(activity, widgetId)
        }

        val rows = DialogRows(activity)
        rows.addChoice(
            R.string.clock_date,
            listOf(
                ClockStyle.DatePlace.BELOW to R.string.clock_date_below,
                ClockStyle.DatePlace.ABOVE to R.string.clock_date_above,
                ClockStyle.DatePlace.HIDDEN to R.string.clock_date_hidden
            ),
            style.date
        ) { apply(style.copy(date = it)) }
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

        var committed = false
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.clock_style)
            .setView(rows.view)
            .setPositiveButton(R.string.save) { _, _ -> committed = true }
            .setNeutralButton(R.string.option_default) { _, _ ->
                committed = true
                apply(ClockStyle())
            }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener { if (!committed) apply(original) }
            .showTracked()
            .window?.let { widgets.placeBeside(it, widgetView) }
    }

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
