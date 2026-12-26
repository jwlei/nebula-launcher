package com.supernova.launcher.ui

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.children
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.BlankIcon
import com.supernova.launcher.data.DominantColor

// Nebula: the icon in whatever was tapped or picked up, and its colour: what an
// app's opening grows out of (LauncherActivity.launchWithAnimation) and what a
// drag lifts (LiveDragController).
internal object LaunchIcon {

    private val IDS = listOf(R.id.appIcon, R.id.icon, R.id.resultIcon, R.id.topHitIcon)

    // A drawer tile or row, a recent-row cell (appIcon); a home tile, a folder
    // member (icon); a search row (resultIcon); the top hit; an icon by
    // itself; the List launcher's row and a shortcut pill, whose icons have
    // no id.
    fun viewIn(item: View): ImageView? =
        IDS.firstNotNullOfOrNull { item.findViewById<View>(it) as? ImageView }
            ?: item as? ImageView
            ?: (item as? ViewGroup)?.children?.firstNotNullOfOrNull { it as? ImageView }

    // The same, if it shows: a list can have its icons off.
    fun shownIn(item: View): ImageView? =
        viewIn(item)?.takeIf { it.isVisible && it.width > 0 && it.height > 0 }

    // The icon's main colour, without the marks on it: a red count made a grey
    // icon's card red. picture: the icon as it shows, for one with no mark.
    // underBadge: the colour of a work app's icon, whose badge is in its
    // bitmap (ProfileBadge.colorUnder).
    fun color(icon: View, picture: Bitmap, underBadge: (Drawable) -> Int?): Int? {
        val shown = (icon as? ImageView)?.drawable
        val bare = unmarked(shown)
        return when {
            bare == null -> DominantColor.of(picture)
            bare === shown -> underBadge(bare) ?: DominantColor.of(picture)
            else -> underBadge(bare) ?: DominantColor.of(bare.toBitmap(SAMPLE_PX, SAMPLE_PX))
        }
    }

    // Under a notification badge, a padlock, a paused app's grey. A folder's
    // icon is its own, whatever apps are in it.
    private tailrec fun unmarked(icon: Drawable?): Drawable? = when (icon) {
        is FolderIconDrawable -> icon
        is BlankIcon.IconHolder -> unmarked(icon.held.firstOrNull())
        is DrawableWrapper -> unmarked(icon.drawable)
        else -> icon
    }

    private const val SAMPLE_PX = 96
}
