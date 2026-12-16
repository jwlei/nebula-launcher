package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.textSizeOf

// Nebula (C2): the pieces of the Wallpaper section's family rows
// (PaletteSwatches): a family's name over its row, and the hairline between
// its colours and its gradients, so the two read apart.
internal object WallpaperRows {

    // Its colour's name, or Mixed.
    fun familyLabel(context: Context, color: Int?, topDp: Int) = TextView(context).apply {
        text = color?.let { ColorNames.name(context, it) } ?: context.getString(R.string.color_family_mixed)
        setTextColor(context.getColor(R.color.textSecondary))
        textSizeOf(R.dimen.text_caption)
        setPadding(0, context.dp(topDp), 0, 0)
    }

    fun divider(context: Context, heightDp: Int, gapDp: Int) = View(context).apply {
        setBackgroundColor(context.getColor(R.color.settingsDivider))
        layoutParams = LinearLayout.LayoutParams(context.dp(1), context.dp(heightDp)).apply {
            marginEnd = context.dp(gapDp)
        }
    }
}
