package com.supernova.launcher.ui

import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.GalleryIconCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// A drawer tab's icon, from its page in Drawer groups: Default (its glyph or
// letter), an app's icon, a pack icon or a photo. Stored as picked, at once;
// a tab draws its picture as it is, never reshaped.
object TabIconPicker {

    // tab: the group's id, or All's (AllTab.ID).
    fun show(
        context: Context,
        scope: CoroutineScope,
        viewModel: LauncherViewModel,
        tab: String,
        pickPhoto: PhotoPicker
    ) {
        val onPhoto = { fromFiles: Boolean ->
            pickPhoto(fromFiles) { uri ->
                if (uri != null) {
                    scope.launch {
                        val encoded = withContext(Dispatchers.IO) {
                            GalleryIconCodec.encode(context.applicationContext, uri)
                        }
                        if (encoded == null) {
                            Toast.makeText(context, R.string.photo_load_failed, Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.setTabIcon(tab, photo = encoded)
                        }
                    }
                }
            }
        }
        IconPickerSheet.show(context, scope, viewModel, onPickPhoto = onPhoto, blank = false) { pack, name ->
            viewModel.setTabIcon(tab, pack, name)
        }
    }
}
