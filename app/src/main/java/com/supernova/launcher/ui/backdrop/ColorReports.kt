package com.supernova.launcher.ui.backdrop

// Nebula: which of the wallpaper's colour reports tell of another
// wallpaper. A live wallpaper can report its colours over and over
// unchanged (Supernova #500), and BackdropCapture took each report for a
// new wallpaper: the home screen posted New wallpaper for the one it had,
// or, where it may not post, hid itself for a new picture at every report.
//
// The first colours known are what the wallpaper has, and count for
// nothing: a read as the home screen comes up, or the first report where
// that read came back empty (#502). A report with none says nothing. A
// wallpaper set anew in the same colours is told by its id
// (BackdropAge.outdated).
//
// A live wallpaper's colours are its own to change as it plays, a sky going
// from dusk to night, and it is the same wallpaper in each: one that did
// had the home screen hide itself at every change (ShiftingTestWallpaper,
// in a debug build). Another wallpaper is then told by what plays it: a
// live one set after a still one, a still one after it, or another live one.
//
// T is WallpaperColors on a phone; a test gives anything with equals.
internal class ColorReports<T : Any>(private var last: T? = null, private var live: String? = null) {

    // live: what plays the wallpaper as this report comes
    // (LiveWallpaper.name); null for a still picture.
    fun changed(colors: T?, live: String? = null): Boolean {
        val other = live != this.live
        val before = last
        this.live = live
        if (colors != null) last = colors
        return when {
            other -> true
            live != null -> false
            else -> colors != null && before != null && colors != before
        }
    }
}
