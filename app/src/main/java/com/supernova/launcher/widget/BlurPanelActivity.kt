package com.supernova.launcher.widget

import android.app.Activity
import com.supernova.launcher.ui.theme.AccentTheme
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.supernova.launcher.appGraph
import com.supernova.launcher.ui.theme.PaletteFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

// Nebula: the Blur panel's settings screen, opened by the widget's
// "Widget settings" (and on placing it before Android 12, which has no
// optional setup). Just the sheet, over the home screen, so each change
// shows on the panel itself.
class BlurPanelActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = runBlocking { appGraph.preferences.flow.first() }
        AccentTheme.apply(this, prefs)
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        // Whatever is set, the panel stays: the look has a default.
        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (savedInstanceState != null) {
            // Recreated (a rotation): the sheet went with the old window.
            finish()
            return
        }
        val palette = PaletteFactory.resolve(
            this, prefs.paletteSource, prefs.paletteSeed, AccentTheme.color(this, prefs)
        )
        BlurPanelSheet(this, id, palette, prefs).show { finish() }
    }
}
