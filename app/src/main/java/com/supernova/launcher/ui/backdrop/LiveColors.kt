package com.supernova.launcher.ui.backdrop

// Nebula: which of the wallpaper's colour reports are a live wallpaper only
// playing on, a sky going from dusk to night. The home screen wears another
// wallpaper's colours at once, but these wait until it is out of sight: worn
// as they came, each one restarted it, and an open folder, a menu or a typed
// query was gone. Android holds its own palette back for them the same way,
// until the screen is off.
//
// worn: the live wallpaper whose colours the home screen has, by the name of
// what plays it (LiveWallpaper.name); null for a still picture.
internal class LiveColors(private var worn: String? = null) {

    // live: what plays the wallpaper as this report comes. colored: the
    // report has colours. One just set may first report none: the ones that
    // follow are its first, and don't wait either.
    fun playsOn(colored: Boolean, live: String?): Boolean {
        val same = live != null && live == worn
        if (!same) worn = live.takeIf { colored }
        return same
    }
}
