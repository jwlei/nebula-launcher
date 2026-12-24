package com.supernova.launcher.widget

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import com.supernova.launcher.R

// Nebula: the List launcher in the widget picker, for a home screen of any
// style. Nebula never binds this widget: picked, it places the List style's
// own piece there (WidgetController.bind). Another launcher that places it
// gets a line saying the List launcher is Nebula's.
class ListLauncherProvider : ElsewhereProvider(R.layout.widget_list_launcher_elsewhere) {

    companion object {
        fun isList(context: Context, info: AppWidgetProviderInfo?): Boolean =
            info?.provider == ComponentName(context, ListLauncherProvider::class.java)
    }
}
