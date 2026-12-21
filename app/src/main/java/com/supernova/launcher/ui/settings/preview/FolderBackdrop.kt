package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.FolderBehind
import com.supernova.launcher.ui.FolderMode
import com.supernova.launcher.ui.FolderPopup
import com.supernova.launcher.ui.WindowBlur
import com.supernova.launcher.ui.theme.ResolvedSurface
import kotlin.math.ceil

// Nebula: the Folders preview's parts that follow the open folder as
// FolderPopup and FolderBehind draw it: the card's corner, the shade and blur
// behind it, the rows it shows, and its name row's menu button.
internal object FolderBackdrop {

    // The rows the preview shows before the card would scroll: two, the
    // window's top, or the folder's Rows where set, and no more than its
    // apps fill.
    private const val DEFAULT_ROWS = 2

    // The card's corner in dp, as the window reads it: the style's corners,
    // else the stock card's (bg_folder), which a folder drawn as another
    // surface (Same look as) keeps.
    fun cornerDp(folder: ResolvedSurface): Float =
        folder.cornerRadiiDp?.firstOrNull() ?: FolderPopup.DEFAULT_WINDOW_RADIUS_DP.toFloat()

    // The shade behind a folder opening as mode.
    fun shade(prefs: LauncherPrefs, mode: FolderMode): Int = FolderBehind.shade(FolderBehind.dimOf(prefs, mode))

    // The blur behind it, as a backdrop strength: the window blur's radius
    // (WindowBlur.MAX_RADIUS_DP at 100%) on the picture's scale, where the
    // phone blurs windows at all.
    fun blur(context: Context, prefs: LauncherPrefs): Int =
        if (WindowBlur.isSupported(context)) strength(prefs.folderBehindBlur) else 0

    internal fun strength(percent: Int): Int =
        percent.coerceIn(0, FolderBehind.BLUR_MAX) * Pref.BG_BLUR_MAX / FolderBehind.BLUR_MAX

    fun rows(own: Int?, apps: Int, columns: Int): Int {
        val filled = ceil(apps / columns.coerceAtLeast(1).toFloat()).toInt()
        return minOf(own ?: DEFAULT_ROWS, filled).coerceAtLeast(1)
    }

    // The name row's menu button (folderEditButton), inert here.
    fun menuButton(context: Context, tint: Int): View = ImageView(context).apply {
        val pad = context.resources.getDimensionPixelSize(R.dimen.space_sm)
        setPadding(pad, pad, pad, pad)
        setImageResource(R.drawable.ic_more_vert)
        imageTintList = ColorStateList.valueOf(tint)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
}
