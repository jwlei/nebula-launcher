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
    }
}
