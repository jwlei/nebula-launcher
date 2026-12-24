package com.supernova.launcher.widget

import android.appwidget.AppWidgetManager
import android.content.Context

// Nebula: the Clock widget offered at four cells by one, the time at the left
// and the date at the right (ClockStyle.LINE). Only the size it is added at
// (xml/clock_line_widget_info) and the style it starts with differ, so it has
// the Clock's every option.
class ClockLineWidgetProvider : ClockWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { ClockStyles.adopt(context, it, ClockStyle.LINE) }
        super.onUpdate(context, manager, appWidgetIds)
    }
}
