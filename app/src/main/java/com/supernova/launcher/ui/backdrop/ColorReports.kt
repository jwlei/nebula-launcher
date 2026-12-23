package com.supernova.launcher.ui.backdrop

// Nebula: which of the wallpaper's colour reports tell of another look. A
// live wallpaper can report its colours over and over unchanged (Supernova
// #500), and BackdropCapture took each report for a new wallpaper: the home
// screen posted New wallpaper for the one it had, or, where it may not
// post, hid itself for a new picture at every report.
//
// The first colours known are what the wallpaper has, and count for
// nothing: a read as the home screen comes up, or the first report where
// that read came back empty (#502). A report with none says nothing. A
// wallpaper set anew in the same colours is told by its id
// (BackdropAge.outdated).
//
// T is WallpaperColors on a phone; a test gives anything with equals.
internal class ColorReports<T : Any>(private var last: T? = null) {

    fun changed(colors: T?): Boolean {
        val before = last
        if (colors == null || colors == before) return false
        last = colors
        return before != null
    }
}
