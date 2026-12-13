package com.supernova.launcher.ui.theme

import android.app.Activity
import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the accent as the prefs have it, a Custom colour included
// (AccentColor.CUSTOM, LauncherPrefs.accentCustom), and the settings
// screens' own. ThemeEngine keeps the fixed accents' overlays.
object AccentTheme {

    // The accent the prefs ask for, a Custom one included. Call before
    // setContentView.
    fun apply(activity: Activity, prefs: LauncherPrefs) {
        val worn = MaterialSurfaces.accent(prefs)
        val custom = worn.color
        if (custom == null) {
            ThemeEngine.applyAccent(activity, worn.accent)
        } else {
            applyCustom(activity, custom, emptyMap())
        }
    }

    // Nebula: Material You's while that is on (MaterialSurfaces.accent).
    fun color(context: Context, prefs: LauncherPrefs): Int = colorOf(context, MaterialSurfaces.accent(prefs))

    private fun colorOf(context: Context, worn: MaterialSurfaces.Accent): Int =
        worn.color ?: ThemeEngine.accentColor(context, worn.accent)

    // The Custom accent's colour as picked, opaque; null for the others (and
    // for a Custom with no colour stored, which reads as its default).
    fun customAccent(prefs: LauncherPrefs): Int? =
        MaterialSurfaces.Accent(prefs.accentColor, prefs.accentCustom).color

    // What a screen compares to know its accent changed.
    fun accentKey(prefs: LauncherPrefs): String =
        MaterialSurfaces.accent(prefs).let { worn -> worn.accent.name + (worn.color?.let { ":$it" } ?: "") }

    // Nebula: what the settings screens wear: the phone's while Settings is
    // in Material You, else the Settings style's own, else the launcher's.
    private fun inSettings(context: Context, prefs: LauncherPrefs): MaterialSurfaces.Accent {
        val own = CustomAccent.settingsAccent(context, prefs)
        return when {
            MaterialSurfaces.inSettings(prefs) && AccentColor.SYSTEM in AccentColor.offered() ->
                MaterialSurfaces.Accent(AccentColor.SYSTEM, "")
            own != null -> MaterialSurfaces.Accent(AccentColor.CUSTOM, HexColor.format(own, withAlpha = false))
            else -> MaterialSurfaces.accent(prefs)
        }
    }

    fun settingsColor(context: Context, prefs: LauncherPrefs): Int = colorOf(context, inSettings(context, prefs))

    // The settings screens' accent: the Settings style's own Accent when one
    // is picked (any colour, #233), else the curated Accent color. Returns the
    // colour applied, which the activity compares to know when to recreate.
    // Call before setContentView.
    fun applySettingsAccent(activity: Activity, prefs: LauncherPrefs): Int {
        val worn = inSettings(activity, prefs)
        val custom = worn.color
        // The Settings style's Text rides the same override (#281), as do
        // Nebula's Settings colors (SettingsColors).
        val scheme = SettingsColors.scheme(activity, prefs)
        val text = CustomAccent.textColors(activity, CustomAccent.settingsText(activity, prefs), scheme) +
            SettingsColors.resources(scheme)
        if (custom == null) {
            overrideColors(activity, text)
            ThemeEngine.applyAccent(activity, worn.accent)
            return ThemeEngine.accentColor(activity, worn.accent)
        }
        applyCustom(activity, custom, text)
        return custom
    }

    // Any accent colour, with any other colours to rewrite in the same go
    // (one override replaces the last).
    private fun applyCustom(activity: Activity, accent: Int, also: Map<Int, Int>) {
        val overlay = if (overrideColors(activity, also + CustomAccent.accentColors(activity, accent))) {
            R.style.ThemeOverlay_Supernova_Custom
        } else {
            CustomAccent.nearest(activity, accent).overlayRes
        }
        activity.theme.applyStyle(overlay, true)
    }

    // A successful override also lays Material's PersonalizedColors overlay
    // on the theme, pointing ~50 colours (the cursor, stock bars, ripples,
    // text highlight, colorSurface...) at wallpaper-colour placeholders
    // that are all white here. The app theme goes back over it; the
    // overridden colour resources stay.
    private fun overrideColors(activity: Activity, colors: Map<Int, Int>): Boolean {
        val applied = CustomAccent.override(activity, colors)
        if (applied) activity.theme.applyStyle(R.style.Theme_Supernova, true)
        return applied
    }
}
