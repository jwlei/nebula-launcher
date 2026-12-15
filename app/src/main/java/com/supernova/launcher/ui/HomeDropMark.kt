package com.supernova.launcher.ui

import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R

// Nebula: while an item is held in the drawer (DrawerReorderDrag,
// DrawerDockDrag), a small home mark at the top of the list says that
// holding it up there takes it to the home screen. It brightens while the
// finger is there.
class HomeDropMark(private val host: ViewGroup, private val list: View) {

    private val context get() = host.context

    private val plate = GradientDrawable().apply {
        cornerRadius = context.dp(SIZE_DP).toFloat()
        setColor(PLATE_COLOR)
    }

    private val mark: LayerDrawable? = AppCompatResources.getDrawable(context, R.drawable.ic_settings_home)
        ?.mutate()?.let { icon ->
            icon.setTint(ICON_COLOR)
            LayerDrawable(arrayOf(plate, icon)).apply {
                val inset = context.dp(ICON_INSET_DP)
                setLayerInset(1, inset, inset, inset, inset)
            }
        }

    private var shown = false

    fun show() {
        val drawable = mark ?: return
        val size = context.dp(SIZE_DP)
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        val listAt = IntArray(2).also(list::getLocationOnScreen)
        val left = listAt[0] - hostAt[0] + (list.width - size) / 2
        val top = listAt[1].coerceAtLeast(0) - hostAt[1] + context.dp(TOP_DP)
        drawable.bounds = Rect(left, top, left + size, top + size)
        armed(false)
        if (!shown) host.overlay.add(drawable)
        shown = true
    }

    // The finger is where a hold takes it home.
    fun armed(on: Boolean) {
        mark?.alpha = if (on) ARMED_ALPHA else RESTING_ALPHA
        host.invalidate()
    }

    fun hide() {
        mark?.let(host.overlay::remove)
        shown = false
    }

    private companion object {
        const val SIZE_DP = 36
        const val ICON_INSET_DP = 8
        const val TOP_DP = 20
        const val PLATE_COLOR = 0x33000000
        const val ICON_COLOR = 0xFFFFFFFF.toInt()
        const val RESTING_ALPHA = 110
        const val ARMED_ALPHA = 255
    }
}
