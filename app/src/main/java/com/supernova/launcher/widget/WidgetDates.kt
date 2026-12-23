package com.supernova.launcher.widget

import android.content.Context
import android.text.format.DateFormat
import android.widget.RemoteViews
import java.util.Locale

// Nebula: the dates its widgets show, each from a skeleton of its fields, in
// the phone's language and not the app's own (AppFormat).
internal object WidgetDates {

    fun pattern(skeleton: String): String = DateFormat.getBestDateTimePattern(Locale.getDefault(), skeleton)

    fun text(skeleton: String, atMs: Long): String = DateFormat.format(pattern(skeleton), atMs).toString()

    // "Wed 07:30", in the phone's 12 or 24 hour clock.
    fun alarm(context: Context, atMs: Long): String =
        text(if (DateFormat.is24HourFormat(context)) "EEEHHmm" else "EEEhmma", atMs)

    // A TextClock that shows a date, the same in either clock.
    fun show(views: RemoteViews, viewId: Int, skeleton: String) {
        val pattern = pattern(skeleton)
        views.setCharSequence(viewId, "setFormat12Hour", pattern)
        views.setCharSequence(viewId, "setFormat24Hour", pattern)
    }
}
