package com.supernova.launcher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.widget.RemoteViews
import com.supernova.launcher.R

// Nebula: the List launcher in the widget picker, for a home screen of any
// style. Nebula never binds this widget: picked, it places the List style's
// own piece there (WidgetController.bind). Another launcher that places it
// gets a line saying the List launcher is Nebula's.
class ListLauncherProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.widget_list_launcher_elsewhere)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun isList(context: Context, info: AppWidgetProviderInfo?): Boolean =
            info?.provider?.packageName == context.packageName &&
                info.provider.className == ListLauncherProvider::class.java.name
    }
}
