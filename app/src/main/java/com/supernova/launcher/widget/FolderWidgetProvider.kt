package com.supernova.launcher.widget

import android.appwidget.AppWidgetProviderInfo
import com.supernova.launcher.R

// Nebula: the Open folder widget, a folder that stays open on the home screen.
// Nebula draws it itself from its settings (FolderWidgetSettings), so nothing
// is sent here for its own home screen, and it has no setup screen, so a
// restored one is bound again without asking. Another launcher that places it
// gets a line saying open folders are Nebula's.
class FolderWidgetProvider : ElsewhereProvider(R.layout.widget_folder_elsewhere) {

    companion object {
        private val CLASS_NAME: String = FolderWidgetProvider::class.java.name

        fun isFolder(info: AppWidgetProviderInfo?): Boolean = info?.provider?.className == CLASS_NAME

        // As a home screen item keeps it, "package/class".
        fun isFolder(provider: String?): Boolean = provider?.substringAfter('/') == CLASS_NAME
    }
}
