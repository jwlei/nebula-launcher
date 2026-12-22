package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.borderOf
import com.supernova.launcher.ui.theme.shownAs

// Nebula: where a surface's look comes from, as its row on the Theme page
// says it (ThemeCards): what a change to its kind's style does to it, and so
// which row of its own page a tap lands on.
internal enum class SurfaceStanding {
    // Its kind's style, whole.
    FOLLOWS,

    // Its kind's style with a border of its own over it (OwnBorder).
    OWN_BORDER,

    // A style of its own.
    OWN,

    // Another surface's look (Same look as).
    SAME_LOOK,

    // The dock without its background: no color to follow or to set.
    NO_BACKGROUND;

    // colors: the page's own Colors row.
    @StringRes
    fun landing(surface: SurfaceId, @StringRes colors: Int): Int = when (this) {
        FOLLOWS, OWN_BORDER -> SurfaceRows.ownTitle(surface)
        OWN -> colors
        SAME_LOOK -> SameAsTitles.of(surface)
        NO_BACKGROUND -> R.string.dock_bg_style
    }

    companion object {
        fun of(prefs: LauncherPrefs, surface: SurfaceId): SurfaceStanding {
            val config = StyleConfig.decode(prefs.styleConfig)
            return when {
                surface == SurfaceId.DOCK && prefs.dockBgStyle == DockBgStyle.NONE -> NO_BACKGROUND
                config.shownAs(surface) != null -> SAME_LOOK
                config.isOwn(surface) -> OWN
                config.borderOf(surface) != null -> OWN_BORDER
                else -> FOLLOWS
            }
        }

        // kind: the general style it follows, named.
        fun text(context: Context, prefs: LauncherPrefs, surface: SurfaceId, @StringRes kind: Int): String? =
            when (of(prefs, surface)) {
                FOLLOWS -> context.getString(R.string.general_follows, context.getString(kind))
                OWN_BORDER -> context.getString(R.string.theme_follows_own_border, context.getString(kind))
                OWN -> context.getString(R.string.theme_own_style)
                SAME_LOOK -> SameLook.text(context, prefs, surface)
                NO_BACKGROUND ->
                    context.getString(R.string.theme_dock_no_background, context.getString(R.string.dock_bg_style))
            }
    }
}
