package com.supernova.launcher.ui.settings

import android.content.Context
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

    // Any file: few file apps know a font's type, and would grey it out. One
    // that isn't a font is turned down when it is read.
    fun pick() = picker.launch(arrayOf("*/*"))

    fun remove() {
        OwnFont.remove()
        changed()
    }

    private fun use(uri: Uri) {
        activity.lifecycleScope.launch {
            if (withContext(Dispatchers.IO) { OwnFont.save(activity, uri) }) {
                changed()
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

    companion object {
        // The file behind "Your font file" in the font pickers.
        fun row(context: Context, actions: SettingsCatalogue.Actions) = SettingItem.Row(
            R.string.font_file,
            subtitle = { OwnFont.name ?: context.getString(R.string.font_file_summary) },
            onClick = {
                if (OwnFont.isSet) {
                    val labels = listOf(R.string.font_file_replace, R.string.font_file_remove).map(context::getString)
                    actions.pickChoice(
                        Choice(R.string.font_file, labels, selected = -1, { actions.changeFontFile(it == 1) })
                    )
                } else {
                    actions.changeFontFile(false)
                }
            }
        )
    }
}
