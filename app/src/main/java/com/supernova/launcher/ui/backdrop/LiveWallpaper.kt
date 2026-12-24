package com.supernova.launcher.ui.backdrop

import android.app.WallpaperManager
import android.content.Context

// Nebula: the home screen's wallpaper when it is a live one, by the name of
// what plays it; null for a still picture, and where Android won't say.
// A live wallpaper changes its colours as it plays and is the same
// wallpaper all along (ColorReports).
internal object LiveWallpaper {

    fun name(context: Context): String? = runCatching {
        WallpaperManager.getInstance(context).wallpaperInfo?.component?.flattenToShortString()
    }.getOrNull()
}
