package com.supernova.launcher.ui

import android.os.Build
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children

// Nebula: a card's short animation at the screen's full rate (FolderReveal).
// Its window is new, so it has none of the boost a touched one gets, and from
// Android 15 a small moving view in it asks for an ordinary rate alone. What
// is in the card only fades, so it is kept as pictures meanwhile, not drawn
// again tile by tile for each frame.
object FullRate {

    // pictures: false where what is in it moves, and is drawn as it is.
    fun begin(card: ViewGroup, pictures: Boolean = true) {
        rate(card, high = true)
        if (pictures) card.children.forEach { it.setLayerType(View.LAYER_TYPE_HARDWARE, null) }
    }

    fun end(card: ViewGroup, pictures: Boolean = true) {
        rate(card, high = false)
        if (pictures) card.children.forEach { it.setLayerType(View.LAYER_TYPE_NONE, null) }
    }

    private fun rate(view: View, high: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        view.requestedFrameRate =
            if (high) View.REQUESTED_FRAME_RATE_CATEGORY_HIGH else View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
    }
}
