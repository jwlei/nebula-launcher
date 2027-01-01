package com.jwlei.nebula.ui.settings

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toDrawable
import com.google.android.material.color.MaterialColors
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.dp

// Nebula: the sign on a lock button (LockButtons): a padlock, shut or open, with
// a small round arrow in the accent at its top while the lock goes on again by
// itself. It is as wide without the arrow, so the name beside it stays put.
internal object LockSign {

    fun of(button: View, locked: Boolean, relocks: Boolean): Drawable {
        fun tinted(@DrawableRes icon: Int, color: Int) =
            checkNotNull(AppCompatResources.getDrawable(button.context, icon)).mutate().apply { setTint(color) }
        val ink = button.context.getColor(R.color.settingsText)
        val padlock = tinted(if (locked) R.drawable.ic_menu_lock else R.drawable.ic_lock_open, ink)
        val accent = MaterialColors.getColor(button, androidx.appcompat.R.attr.colorAccent)
        val arrow = if (relocks) tinted(R.drawable.ic_relock, accent) else Color.TRANSPARENT.toDrawable()
        return LayerDrawable(arrayOf(padlock, arrow)).apply {
            val (size, small) = button.context.dp(PADLOCK_DP) to button.context.dp(ARROW_DP)
            setLayerSize(0, size, size)
            setLayerGravity(0, Gravity.START or Gravity.CENTER_VERTICAL)
            // What is left of the sign's width, past the padlock.
            setLayerInsetEnd(0, button.context.dp(PAST_DP))
            setLayerSize(1, small, small)
            setLayerGravity(1, Gravity.END or Gravity.TOP)
        }
    }

    private const val PADLOCK_DP = 24
    private const val ARROW_DP = 12
    private const val PAST_DP = 8
}
