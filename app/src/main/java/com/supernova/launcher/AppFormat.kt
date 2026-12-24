package com.supernova.launcher

import android.content.Context
import android.icu.text.RelativeDateTimeFormatter
import android.icu.util.ULocale
import android.text.format.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

// Dates and numbers Super Launcher shows itself, in its own language
// (AppLanguage.locale) rather than the process default. On Android 12 and
// older that default stays the phone's when a language is picked in
// Settings, for other apps' widgets (#485, AppLanguage.keepPhoneDefault).
object AppFormat {

    // The skeletons DateUtils builds for the flags the call sites used.
    // FORMAT_SHOW_DATE | FORMAT_ABBREV_MONTH | FORMAT_NO_YEAR: "Dec 6".
    const val MONTH_DAY = "LLLd"

    // FORMAT_SHOW_WEEKDAY | FORMAT_ABBREV_WEEKDAY: "Sat".
    const val WEEKDAY = "EEE"

    fun date(context: Context, millis: Long, skeleton: String): String =
        format(millis, skeleton, AppLanguage.locale(context), TimeZone.getDefault(), DateFormat::getBestDateTimePattern)

    // A time of day in the phone's 12- or 24-hour style, as
    // DateUtils.FORMAT_SHOW_TIME and DateFormat.getTimeFormat give it.
    fun time(context: Context, millis: Long): String =
        date(context, millis, timeSkeleton(DateFormat.is24HourFormat(context)))

    // Nebula: a span of time, "09:00 – 10:30", as
    // DateUtils.formatDateRange with FORMAT_SHOW_TIME gives it.
    fun timeRange(context: Context, beginMs: Long, endMs: Long): String =
        "${time(context, beginMs)} \u2013 ${time(context, endMs)}"

    // Date and time in full, as java.text.DateFormat.getDateTimeInstance().
    fun dateTime(context: Context, millis: Long): String =
        java.text.DateFormat.getDateTimeInstance(
            java.text.DateFormat.DEFAULT, java.text.DateFormat.DEFAULT, AppLanguage.locale(context)
        ).format(Date(millis))

    // Nebula: how long ago, "2 hours ago", in the app's language, which
    // DateUtils.getRelativeTimeSpanString is not always in. Null for a time
    // still to come: the clock was set back.
    fun ago(context: Context, millis: Long, now: Long): String? {
        val (count, unit) = agoIn(now - millis) ?: return null
        val format = RelativeDateTimeFormatter.getInstance(ULocale.forLocale(AppLanguage.locale(context)))
        val relative = when (unit) {
            TimeUnit.DAYS -> RelativeDateTimeFormatter.RelativeUnit.DAYS
            TimeUnit.HOURS -> RelativeDateTimeFormatter.RelativeUnit.HOURS
            else -> RelativeDateTimeFormatter.RelativeUnit.MINUTES
        }
        return if (count == 0L) {
            format.format(RelativeDateTimeFormatter.Direction.PLAIN, RelativeDateTimeFormatter.AbsoluteUnit.NOW)
        } else {
            format.format(count.toDouble(), RelativeDateTimeFormatter.Direction.LAST, relative)
        }
    }

    // The largest of days, hours and minutes there is a whole one of; none
    // under a minute.
    internal fun agoIn(span: Long): Pair<Long, TimeUnit>? =
        if (span < 0) {
            null
        } else {
            listOf(TimeUnit.DAYS, TimeUnit.HOURS, TimeUnit.MINUTES)
                .map { it.convert(span, TimeUnit.MILLISECONDS) to it }
                .let { spans -> spans.firstOrNull { it.first > 0 } ?: spans.last() }
        }

    fun number(context: Context, value: Int): String =
        NumberFormat.getIntegerInstance(AppLanguage.locale(context)).format(value)

    internal fun timeSkeleton(is24Hour: Boolean): String = if (is24Hour) "Hm" else "hm"

    // `skeleton` in `locale`'s own pattern and names; `patternFor` is
    // DateFormat.getBestDateTimePattern outside tests.
    internal fun format(
        millis: Long,
        skeleton: String,
        locale: Locale,
        zone: TimeZone,
        patternFor: (Locale, String) -> String
    ): String = SimpleDateFormat(patternFor(locale, skeleton), locale).apply { timeZone = zone }.format(Date(millis))
}
