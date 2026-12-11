package com.supernova.launcher.ui.settings

import android.app.TimePickerDialog
import android.content.Context
import android.view.LayoutInflater
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetThemeScheduleBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.Sheets

// Nebula: the dark mode schedule as one sheet (D1), in place of two clocks
// one after the other, which never showed both times together. Each time
// opens its own clock, on the phone's 12- or 24-hour format, and is saved
// when it is set.
object ThemeScheduleSheet {

    fun show(context: Context, viewModel: LauncherViewModel) {
        val binding = SheetThemeScheduleBinding.inflate(LayoutInflater.from(context))
        val dialog = Sheets.open(context)
        val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
        var start = viewModel.state.value.prefs.themeScheduleStart
        var end = viewModel.state.value.prefs.themeScheduleEnd

        fun render() {
            val from = label(context, start)
            val until = label(context, end)
            binding.scheduleFromValue.text = from
            binding.scheduleUntilValue.text = until
            binding.scheduleSummary.text = context.getString(R.string.schedule_summary, from, until)
        }

        fun pick(minute: Int, title: Int, onSet: (Int) -> Unit) {
            TimePickerDialog(
                context,
                { _, hour, min ->
                    onSet(hour * MINUTES_PER_HOUR + min)
                    viewModel.setThemeSchedule(start, end)
                    render()
                },
                minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR, is24Hour
            ).apply { setTitle(context.getString(title)) }.show()
        }

        binding.scheduleFrom.setOnClickListener { pick(start, R.string.theme_schedule_from) { start = it } }
        binding.scheduleUntil.setOnClickListener { pick(end, R.string.theme_schedule_until) { end = it } }
        render()
        dialog.setContentView(binding.root)
        StyleStage.paintSheet(context, dialog, viewModel.state.value.prefs)
        dialog.show()
    }

    private fun label(context: Context, minute: Int): String {
        val time = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, minute / MINUTES_PER_HOUR)
            set(java.util.Calendar.MINUTE, minute % MINUTES_PER_HOUR)
        }
        return AppFormat.time(context, time.timeInMillis)
    }

    private const val MINUTES_PER_HOUR = 60
}
