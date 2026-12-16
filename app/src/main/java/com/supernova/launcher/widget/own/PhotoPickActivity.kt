package com.supernova.launcher.widget.own

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: picks a Photo frame's pictures, from the widget's tap or its Style
// screen: the system's photo picker, which hands over only what is picked.
// No window of its own beyond the picker.
class PhotoPickActivity : ComponentActivity() {

    private val picker =
        registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(PhotoStore.MAX_PHOTOS)) { picked ->
            val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, NO_WIDGET)
            if (picked.isEmpty() || widgetId == NO_WIDGET) {
                finish()
                return@registerForActivityResult
            }
            val app = applicationContext
            lifecycleScope.launch {
                val kept = withContext(Dispatchers.IO) { PhotoStore.replace(app, widgetId, picked) }
                if (kept == 0) Toast.makeText(app, R.string.widget_photo_failed, Toast.LENGTH_LONG).show()
                OwnWidget.PHOTO.redraw(app, widgetId)
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    companion object {
        private const val NO_WIDGET = AppWidgetManager.INVALID_APPWIDGET_ID

        // Its own data per widget, so two frames' taps stay two.
        fun intent(context: Context, widgetId: Int): Intent = Intent(context, PhotoPickActivity::class.java)
            .setData("nebula-photo://$widgetId".toUri())
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    }
}
