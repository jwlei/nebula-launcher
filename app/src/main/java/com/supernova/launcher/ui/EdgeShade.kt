package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: which edges of the home screen are darkened, Home screen's Darken
// screen edges (#36): one choice over Supernova's switch (showScrims), whose
// layouts and backups read as both, and the edges it darkens while it is on
// (DrawerExtras.edgeShade).
@kotlinx.serialization.Serializable(with = EdgeShade.Names::class)
enum class EdgeShade(val top: Boolean, val bottom: Boolean) {
    NONE(top = false, bottom = false),
    TOP(top = true, bottom = false),
    BOTTOM(top = false, bottom = true),
    BOTH(top = true, bottom = true);

    object Names : SettingEnumSerializer<EdgeShade>("EdgeShade", entries, BOTH)

    companion object {
        fun of(prefs: LauncherPrefs): EdgeShade = if (prefs.showScrims) DrawerExtras.of(prefs).edgeShade else NONE

        // A wallpaper's colour as the top shade leaves it behind the status
        // bar's icons. The shade (scrim_top) is half black at the screen's top
        // edge and gone 96dp below the status bar; 12dp down, the middle of a
        // 24dp bar, 45% of the black is left, and less in a taller bar. White
        // is still light there (0.26, past WallpaperStatusIcons.EVEN), a mid
        // grey is not.
        fun underTop(argb: Int): Int =
            CHANNELS.fold(argb) { color, shift ->
                val channel = argb shr shift and CHANNEL
                color and (CHANNEL shl shift).inv() or ((channel * LEFT_UNDER_TOP).toInt() shl shift)
            }

        private const val LEFT_UNDER_TOP = 0.55f
        private const val CHANNEL = 0xFF
        private val CHANNELS = listOf(16, 8, 0)
    }
}
