package com.supernova.launcher.ui.backdrop

// Nebula: how many pictures of the wallpaper in a row may come to nothing. Each
// one blinks the home screen, and where none can be kept, on a phone that lays
// something of its own over one of the marks (ScreenMark) say, the picture stays
// due: on every return home, and at each report of a live wallpaper's colours.
// So after a few none is taken until something is different: the screen turned,
// another wallpaper, by its id, or one asked for by hand. Pure, for tests.
internal class DropLimit {

    private var dropped = 0
    private var wallpaper = BackdropStore.NO_ID

    // One came to nothing, of the wallpaper with that id.
    fun drop(of: Int) {
        dropped = if (of == wallpaper) dropped + 1 else 1
        wallpaper = of
    }

    fun reached(now: Int): Boolean = dropped >= MOST && now == wallpaper

    // The screen turned, a picture was kept, or one is asked for by hand.
    fun renew() {
        dropped = 0
    }

    companion object {
        const val MOST = 3
    }
}
