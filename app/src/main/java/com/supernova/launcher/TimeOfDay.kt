package com.supernova.launcher

import android.content.Context
import java.util.Calendar

// Nebula: AppFormat.time for an hour and minute on their own (an alarm, a
// schedule), taken as today's.
internal fun AppFormat.timeOfDay(context: Context, hour: Int, minute: Int): String {
    val at = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    return time(context, at.timeInMillis)
}
