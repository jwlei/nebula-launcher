package com.supernova.launcher.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.supernova.launcher.R
import com.supernova.launcher.WallpaperCropActivity
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PageRemoval
import com.supernova.launcher.runLogged

// Where a new wallpaper comes from: the installed wallpaper apps, or an
// image from any folder. Edit mode's Wallpapers button and the Home screen
// page's Wallpaper row both open it. A field of the activity, so the file
// picker is registered before it starts.
class WallpaperSources(
    private val activity: ComponentActivity,
    private val viewModel: () -> LauncherViewModel
) {
    // The system file picker reaches every storage provider and file
    // manager, where the photo picker shows only the media library.
    private val fileLauncher =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) openCrop(uri)
        }

    fun show() {
        val sources = listOf(R.string.wallpaper_apps, R.string.wallpaper_from_files).map(activity::getString)
        val look = PickerLook.of(activity, viewModel().state.value.prefs)
        PickSheet(look, activity.getString(R.string.home_action_wallpaper), sources).one { which ->
            if (which == 0) {
                runLogged("open wallpaper picker") { activity.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
            } else {
                runLogged("open wallpaper file picker") { fileLauncher.launch(arrayOf("image/*")) }
                    .onFailure { tellFailed() }
            }
        }
    }

    // The picked image opens in the launcher's own crop screen, which asks
    // whether it goes on the home screen, the lock screen or both.
    private fun openCrop(uri: Uri) {
        val state = viewModel().state.value
        val intent = Intent(activity, WallpaperCropActivity::class.java)
            .setData(uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        homeOffset(state.prefs, state.model)?.let { intent.putExtra(WallpaperCropActivity.EXTRA_HOME_OFFSET, it) }
        runLogged("open wallpaper crop") { activity.startActivity(intent) }.onFailure { tellFailed() }
    }

    private fun tellFailed() = Toast.makeText(activity, R.string.launch_failed, Toast.LENGTH_SHORT).show()

    companion object {
        // Where the home page sits across a wallpaper that scrolls with the
        // pages, so the home page shows what is framed; null for one that
        // holds still.
        fun homeOffset(prefs: LauncherPrefs, model: LauncherModel): Float? {
            val mode = WallpaperScrollMode.fromPrefs(prefs)
            if (mode == WallpaperScrollMode.OFF) return null
            val pages = PageRemoval.shownPages(model)
            val homePage = model.defaultPage.coerceIn(0, (pages - 1).coerceAtLeast(0))
            return mode.offset(homePage.toFloat(), pages)
        }
    }
}
