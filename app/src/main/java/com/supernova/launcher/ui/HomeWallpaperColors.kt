package com.supernova.launcher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context

// Nebula: the colours Android gives for the home wallpaper; null when it
// gives none or refuses the read. Whether text reads on the wallpaper is
// WallpaperStatusIcons', which has the announced colours to fall back on.
object HomeWallpaperColors {

    fun read(context: Context): WallpaperColors? = runCatching {
        WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
    }.getOrNull()
}
