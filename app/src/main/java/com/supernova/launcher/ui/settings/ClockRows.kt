package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.widget.ClockStyle
import com.supernova.launcher.widget.ClockStyles
import com.supernova.launcher.widget.ClockWidgetProvider

// Nebula: a Clock's own rows on its widget page (ClockStyles, by widget
// id): where its date goes and how it reads, its alignment, font, size and
// opacity, and what else it shows. Each change is stored and the Clock drawn
// again at once.
internal class ClockRows(private val held: HeldWidget, private val rows: HeldRows) {

    private fun style(): ClockStyle = ClockStyles.of(held.context, held.id)

    private fun set(next: ClockStyle) {
        ClockStyles.save(held.context, held.id, next)
        ClockWidgetProvider.update(held.context, held.id)
        held.refresh()
    }

    // The style a Reset goes back to: the Clock line's own for a Clock line.
    fun reset() {
        held.clockDefault?.let(::set)
    }

    fun rows(): List<SettingItem> {
        if (held.clockDefault == null) return emptyList()
        // Each date style named by today's date in it, as the widget shows it.
        val today = System.currentTimeMillis()
        return listOf(
            SettingItem.Header(R.string.widget_clock_title),
            rows.choice(R.string.clock_date, DATE_PLACES, { style().date }) { set(style().copy(date = it)) },
            rows.choiceText(
                R.string.clock_date_style, ClockStyle.DateStyle.entries,
                { android.text.format.DateFormat.format(ClockWidgetProvider.datePattern(it), today).toString() },
                { style().dateStyle }
            ) { set(style().copy(dateStyle = it)) }.hiddenWhen { noDate() }.nested(),
            rows.choice(R.string.clock_align, ALIGNS, { style().align }) { set(style().copy(align = it)) },
            rows.choice(R.string.clock_font, FONTS, { style().font }) { set(style().copy(font = it)) },
            rows.slider(R.string.clock_size, SIZES, { style().size }, rows::percent) { set(style().copy(size = it)) },
            rows.slider(R.string.clock_opacity, OPACITIES, { style().opacity }, rows::percent) {
                set(style().copy(opacity = it))
            }
        ) + switches()
    }

    private fun noDate(): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.clock_date, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { style().date == ClockStyle.DatePlace.HIDDEN }

    // The look's Content shadow is drawn in place of the Clock's own
    // (ClockDecor).
    private fun shadowed(): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.widget_look_content_shadow, SettingItem.HiddenBy.Needs.OFF)
            .takeIf { held.look().contentShadow.shown }

    private fun switches(): List<SettingItem> = listOf(
        rows.toggle(R.string.clock_tight, { style().tight }) { set(style().copy(tight = it)) },
        rows.toggle(R.string.clock_gradient, { style().gradient }) { set(style().copy(gradient = it)) },
        rows.toggle(R.string.clock_shadow, { style().shadow }, R.string.clock_shadow_summary) {
            set(style().copy(shadow = it))
        }.hiddenWhen { shadowed() },
        rows.toggle(R.string.clock_alarm, { style().showAlarm }) { set(style().copy(showAlarm = it)) }
    )

    private companion object {
        val SIZES = ClockStyle.MIN_SIZE..ClockStyle.MAX_SIZE step ClockStyle.STEP
        val OPACITIES = ClockStyle.MIN_OPACITY..ClockStyle.MAX_OPACITY step ClockStyle.STEP
        val DATE_PLACES = listOf(
            ClockStyle.DatePlace.BELOW to R.string.clock_date_below,
            ClockStyle.DatePlace.ABOVE to R.string.clock_date_above,
            ClockStyle.DatePlace.BESIDE to R.string.clock_date_beside,
            ClockStyle.DatePlace.HIDDEN to R.string.clock_date_hidden
        )
        val ALIGNS = listOf(
            ClockStyle.Align.START to R.string.clock_align_start,
            ClockStyle.Align.CENTER to R.string.clock_align_center,
            ClockStyle.Align.END to R.string.clock_align_end
        )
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
