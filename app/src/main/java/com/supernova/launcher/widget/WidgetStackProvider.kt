package com.supernova.launcher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.widget.RemoteViews
import com.supernova.launcher.R

// Nebula: the Widget stack in the widget picker. Nebula never places this
// widget itself: picked, it asks for the stack's first widget and places a
// stack of that one (WidgetController.bind). Another launcher that places it
// gets a line saying the stack is Nebula's.
class WidgetStackProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.widget_stack_elsewhere)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun isStack(context: Context, info: AppWidgetProviderInfo?): Boolean =
            info?.provider?.packageName == context.packageName &&
                info.provider.className == WidgetStackProvider::class.java.name
    }
}
