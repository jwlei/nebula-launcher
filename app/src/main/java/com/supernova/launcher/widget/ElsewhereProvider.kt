package com.supernova.launcher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.annotation.LayoutRes

// Nebula: a widget only Nebula's own home screen can show. Another launcher
// that places it gets `line`, which says so.
abstract class ElsewhereProvider(@LayoutRes private val line: Int) : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, line)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}
