package com.supernova.launcher.ui

import android.widget.EditText

// Nebula: the widget picker's tray: the apps that have widgets. A tap lists
// that app's alone, open; another on it, every app again.
class WidgetAppTray(
    private val tray: IconTray,
    private val adapter: WidgetPickerAdapter,
    private val search: EditText,
    private val onPicked: () -> Unit = {}
) {
    init {
        adapter.onApps = ::show
        tray.onTap = { index ->
            val key = adapter.apps.getOrNull(index)?.key
            // A search looks in every app.
            search.setText("")
            adapter.only = key.takeIf { it != adapter.only }
            if (adapter.only != null) onPicked()
        }
    }

    fun wear(look: PickerLook) {
        tray.look = look
        adapter.look = look
        show()
    }

    private fun show() = tray.show(
        adapter.apps.map { app -> IconTray.Item(app.label, app::icon, chosen = app.key == adapter.only) }
    )
}
