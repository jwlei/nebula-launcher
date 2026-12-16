package com.supernova.launcher.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.OwnFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: picks the labels' own font file (OwnFont). Made with its activity,
// as a file picker has to be.
class OwnFontPicker(
    private val activity: ComponentActivity,
    private val viewModel: () -> LauncherViewModel,
    private val onChanged: () -> Unit
) {
    private val picker = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::use)
    }

    // What to do once the picked file reads as a font (C3: set Custom).
    private var then: () -> Unit = {}

    // Any file: few file apps know a font's type, and would grey it out. One
    // that isn't a font is turned down when it is read.
    fun pick(then: () -> Unit = {}) {
        this.then = then
        picker.launch(arrayOf("*/*"))
    }

    // Every place that had Custom goes back to the default font (C3).
    fun remove() {
        OwnFont.remove()
        val model = viewModel()
        model.setAll(CustomFont.resetWrites(model.state.value.prefs))
        changed()
    }

    private fun use(uri: Uri) {
        activity.lifecycleScope.launch {
            if (withContext(Dispatchers.IO) { OwnFont.save(activity, uri) }) {
                changed()
                then().also { then = {} }
                Toast.makeText(activity, R.string.font_custom_set, Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(activity, R.string.font_file_unusable, Toast.LENGTH_LONG).show()
            }
        }
    }

    // No setting changed for a label already in the old file's font, so every
    // screen is told to draw again the way a cleared icon cache tells them.
    private fun changed() {
        viewModel().clearIconCache()
        onChanged()
    }
}
