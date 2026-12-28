package com.supernova.launcher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import com.supernova.launcher.R
import com.supernova.launcher.WallpaperCropActivity
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PageRemoval
import com.supernova.launcher.runLogged

// Where a new wallpaper comes from: the installed wallpaper apps, a photo
// from the gallery's albums, or an image from any folder. Edit mode's Wallpapers button and the Home screen
// page's Wallpaper row both open it. A field of the activity, so the
// pickers are registered before it starts.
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

    private val photoLauncher = activity.registerForActivityResult(WallpaperPhotoPicker) { uri ->
        if (uri != null) openCrop(uri)
    }

    fun show() {
        val sources = choices(
            apps = { activity.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) },
            photos = { photoLauncher.launch(WallpaperPhotoPicker.ALBUMS) },
            files = { fileLauncher.launch(arrayOf("image/*")) }
        )
        val look = PickerLook.of(activity, viewModel().state.value.prefs)
        val labels = sources.map { (label, _) -> activity.getString(label) }
        PickSheet(look, activity.getString(R.string.home_action_wallpaper), labels).one { which ->
            runLogged("open wallpaper picker") { sources[which].second() }.onFailure { tellFailed() }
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
        // The choices as listed, each with what it opens.
        internal fun choices(apps: () -> Unit, photos: () -> Unit, files: () -> Unit): List<Pair<Int, () -> Unit>> =
            listOf(
                R.string.wallpaper_apps to apps,
                R.string.photo_from_gallery to photos,
                R.string.wallpaper_from_files to files
            )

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

// The system's photo picker. Without one AndroidX falls back to the file
// picker, which is a choice of its own here: an installed gallery app goes
// first, so the two don't open the same screen.
internal object WallpaperPhotoPicker : PickVisualMedia() {

    val ALBUMS = PickVisualMediaRequest(mediaType = ImageOnly, defaultTab = DefaultTab.AlbumsTab)

    override fun createIntent(context: Context, input: PickVisualMediaRequest): Intent {
        val picker = super.createIntent(context, input)
        val gallery = Intent(Intent.ACTION_PICK).setType("image/*")
        val useGallery = prefersGallery(picker.action) { gallery.resolveActivity(context.packageManager) != null }
        return if (useGallery) gallery else picker
    }

    fun prefersGallery(pickerAction: String?, hasGallery: () -> Boolean): Boolean =
        pickerAction == Intent.ACTION_OPEN_DOCUMENT && hasGallery()
}
