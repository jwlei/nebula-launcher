package com.supernova.launcher.ui.settings.preview

import android.view.Gravity
import android.widget.FrameLayout
import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: a motion picker's preview whose animation may play at another speed
// than normal on this phone.
internal interface SpeedPreview {
    // Only when the speed here is not normal.
    val offersNormal: Boolean

    // At normal speed, not this phone's. Set, it plays again at once.
    var atNormal: Boolean

    val spoken: SpeedPill.Spoken get() = SpeedPill.Spoken(R.string.preview_at_yours, R.string.preview_at_normal)
}

// Nebula: Your speed | Normal speed, in the corner of a motion picker's
// preview. It lies in the preview's box and not in the preview, so nothing
// the preview draws or opens covers it or moves it.
internal object SpeedPill {

    private const val EDGE_DP = 8
    private const val WRAP = FrameLayout.LayoutParams.WRAP_CONTENT

    // What a screen reader says of the pill, at each speed.
    class Spoken(@param:StringRes val yours: Int, @param:StringRes val normal: Int)

    // Over what `box` holds so far; nothing when there is no other speed.
    fun addTo(box: FrameLayout, preview: SpeedPreview) {
        if (!preview.offersNormal) return
        val context = box.context
        val pill = ChoicePill(context)
        pill.labels(
            context.getString(R.string.launch_preview_your_speed),
            context.getString(R.string.launch_preview_normal_speed)
        )
        pill.describe = { normal -> context.getString(if (normal) preview.spoken.normal else preview.spoken.yours) }
        pill.showsSecond = preview.atNormal
        pill.onToggle = { normal -> preview.atNormal = normal }
        // Clear of the box's round corner.
        val edge = (EDGE_DP * context.resources.displayMetrics.density).toInt()
        box.addView(
            pill, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply { marginEnd = edge }
        )
    }
}
