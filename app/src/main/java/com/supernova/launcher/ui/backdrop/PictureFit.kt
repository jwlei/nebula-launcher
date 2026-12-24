package com.supernova.launcher.ui.backdrop

// Nebula: where the wallpaper's picture lies on the screen. It is taken of
// the whole screen, so it lies on it as it was taken; one of another screen
// (the phone turned since, a foldable's other side) fills this one from its
// middle, as a wallpaper does, until a new one is taken (BackdropCapture).
// Pure, for tests.
internal object PictureFit {

    // The picture's edges, as fill writes them.
    const val LEFT = 0
    const val TOP = 1
    const val RIGHT = 2
    const val BOTTOM = 3
    const val EDGES = 4

    // A picture of a screen so wide and high, on one of screenWidth by
    // screenHeight: written into a kept array, as every frame asks.
    fun fill(width: Int, height: Int, screenWidth: Int, screenHeight: Int, into: FloatArray) {
        val wide = width.coerceAtLeast(1)
        val high = height.coerceAtLeast(1)
        val scale = maxOf(screenWidth / wide.toFloat(), screenHeight / high.toFloat())
        into[LEFT] = (screenWidth - wide * scale) / 2
        into[TOP] = (screenHeight - high * scale) / 2
        into[RIGHT] = into[LEFT] + wide * scale
        into[BOTTOM] = into[TOP] + high * scale
    }
}
