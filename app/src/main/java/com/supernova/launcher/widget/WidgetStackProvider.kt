package com.supernova.launcher.widget

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import com.supernova.launcher.R

// Nebula: the Widget stack in the widget picker. Nebula never places this
// widget itself: picked, it asks for the stack's first widget and places a
// stack of that one (WidgetController.bind). Another launcher that places it
// gets a line saying the stack is Nebula's.
class WidgetStackProvider : ElsewhereProvider(R.layout.widget_stack_elsewhere) {

    companion object {
        fun isStack(context: Context, info: AppWidgetProviderInfo?): Boolean =
            info?.provider == ComponentName(context, WidgetStackProvider::class.java)
    }
}
