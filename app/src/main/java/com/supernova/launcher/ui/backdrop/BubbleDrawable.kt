package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the popup menu's plate, with a small arrow on its edge to what the
// menu was opened from (PointedDrawable draws it). The plate gives up the
// arrow's height of its bounds on that side. A clear colour still shows the
// blur (clearToo): a menu at no opacity is the blur alone.
class BubbleDrawable(color: Int, cornerPx: Float) : PointedDrawable(SurfaceId.POPUP, clearToo = true) {

    init {
        setColor(color)
        cornerRadius = cornerPx
    }
}
