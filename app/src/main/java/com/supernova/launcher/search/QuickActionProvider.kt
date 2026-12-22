package com.supernova.launcher.search

import android.content.Context
import android.content.Intent
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.core.net.toUri
import com.supernova.launcher.R
import java.util.Calendar

// Nebula: the row for what a query asks to have done (QuickActions), while an
// app on the phone can do it.
class QuickActionProvider(private val context: Context) : SearchProvider {

    override val id: String = ID

    private val actions by lazy {
        QuickActions(
            QuickActions.Words(
                timer = words(R.string.quick_words_timer),
                alarm = words(R.string.quick_words_alarm),
                event = words(R.string.quick_words_event),
                hours = words(R.string.quick_words_hours),
                minutes = words(R.string.quick_words_minutes),
                seconds = words(R.string.quick_words_seconds)
            )
        )
    }

    override fun search(query: String): List<SearchResult> =
        actions.parse(query)?.let(::rows).orEmpty().filter { OpenPages.opens(context, it.intent) }

    private fun words(res: Int): List<String> = context.getString(res).split(',').map(String::trim)

    // One each, but a phone number can be called and written to.
    private fun rows(action: QuickAction): List<SearchResult.Action> =
        listOfNotNull(row(action), (action as? QuickAction.Phone)?.let(::messageRow))

    private fun messageRow(phone: QuickAction.Phone): SearchResult.Action = row(
        phone, R.drawable.ic_search_message, context.getString(R.string.quick_message, phone.typed),
        PhoneIntents.message(phone.number)
    ).copy(id = "$ID/message")

    private fun row(action: QuickAction): SearchResult.Action = when (action) {
        is QuickAction.Timer -> row(
            action, R.drawable.ic_search_timer, context.getString(R.string.quick_timer, duration(action.seconds)),
            Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, action.seconds)
        )
        is QuickAction.Alarm -> row(
            action, R.drawable.ic_search_alarm, context.getString(R.string.quick_alarm, time(action)),
            Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, action.hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, action.minute)
        )
        is QuickAction.Event -> row(
            action, R.drawable.ic_search_event, context.getString(R.string.quick_event, action.title),
            Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, action.title)
        )
        is QuickAction.Site -> row(
            action, R.drawable.ic_search_site,
            context.getString(R.string.quick_site, action.url.substringAfter("://")),
            Intent(Intent.ACTION_VIEW, action.url.toUri())
        )
        is QuickAction.Phone -> row(
            action, R.drawable.ic_search_call, context.getString(R.string.quick_call, action.typed),
            PhoneIntents.dial(action.number)
        )
    }

    private fun row(action: QuickAction, icon: Int, label: String, intent: Intent) =
        SearchResult.Action(ID, label, icon, intent, quick = true, onEnter = action.onEnter, overApps = action.overApps)

    private fun time(alarm: QuickAction.Alarm): String {
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
        }
        return com.supernova.launcher.AppFormat.time(context, at.timeInMillis)
    }

    // "1 hr 30 min", in the app's language.
    private fun duration(seconds: Int): String {
        val parts = listOf(
            seconds / HOUR to MeasureUnit.HOUR,
            seconds % HOUR / MINUTE to MeasureUnit.MINUTE,
            seconds % MINUTE to MeasureUnit.SECOND
        ).filter { it.first > 0 }.map { (amount, unit) -> Measure(amount, unit) }
        val format = MeasureFormat.getInstance(
            context.resources.configuration.locales[0], MeasureFormat.FormatWidth.SHORT
        )
        return parts.joinToString(" ") { format.formatMeasures(it) }
    }

    companion object {
        const val ID = "quick_actions"
        private const val MINUTE = 60
        private const val HOUR = 3600
    }
}
