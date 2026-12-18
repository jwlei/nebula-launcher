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
        val worn = worn(activity, prefs)
        val custom = worn.color
        if (custom == null) {
            ThemeEngine.applyAccent(activity, worn.accent)
        } else {
            applyCustom(activity, custom, emptyMap())
        }
    }

    // Nebula: Material You's while that is on (MaterialSurfaces.accent).
    fun color(context: Context, prefs: LauncherPrefs): Int = colorOf(context, worn(context, prefs))

    // A Custom colour where it can be laid over the theme, else the curated
    // one that stands in for it there (applyCustom), so what is drawn by hand
    // matches the controls.
    private fun colorOf(context: Context, worn: MaterialSurfaces.Accent): Int {
        val custom = worn.color ?: return ThemeEngine.accentColor(context, worn.accent)
        return if (CustomAccent.canOverride()) custom
        else ThemeEngine.accentColor(context, CustomAccent.nearest(context, custom))
    }

    // The Custom accent's colour as picked, opaque; null for the others (and
    // for a Custom with no colour stored, which reads as its default).
    fun customAccent(prefs: LauncherPrefs): Int? =
        MaterialSurfaces.Accent(prefs.accentColor, prefs.accentCustom).color

    // What a screen compares to know its accent changed. One taken from the
    // palette changes with it, which the prefs alone don't say. Nebula: with
    // a context, the colour it comes to now is in the key too, for a screen
    // that has to know when a new wallpaper moved a palette's accent.
    fun accentKey(prefs: LauncherPrefs, context: Context? = null): String {
        val worn = MaterialSurfaces.accent(prefs)
        val key = worn.accent.name + (worn.color?.let { ":$it" } ?: "") +
            if (worn.fromPalette) ":${prefs.paletteSource}:${prefs.paletteSeed}" else ""
        return if (context == null) key else key + "#" + color(context, prefs)
    }

    // Nebula: what the settings screens wear: the phone's while Settings is
    // in Material You, else the Settings style's own, else the launcher's.
    private fun inSettings(context: Context, prefs: LauncherPrefs): MaterialSurfaces.Accent {
        val own = CustomAccent.settingsAccent(context, prefs)
        return when {
            MaterialSurfaces.inSettings(prefs) && AccentColor.SYSTEM in AccentColor.offered() ->
                MaterialSurfaces.Accent(AccentColor.SYSTEM, "")
            own != null -> MaterialSurfaces.Accent(AccentColor.CUSTOM, HexColor.format(own, withAlpha = false))
            else -> worn(context, prefs)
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
        // Nebula: where they can't be laid on (before Android 11), the text takes them by hand.
        SettingsInk.follow(activity, text, CustomAccent.canOverride())
        if (custom == null) {
            overrideColors(activity, text)
            ThemeEngine.applyAccent(activity, worn.accent)
            return ThemeEngine.accentColor(activity, worn.accent)
        }
        applyCustom(activity, custom, text)
        // Nebula: what was laid on, not what was asked for: where a colour
        // can't be laid over the theme (before Android 11) that is the
        // nearest curated accent, which is also what settingsColor answers.
        // Returning the colour as picked never matched it there, and
        // Settings recreated itself without end.
        return colorOf(activity, worn)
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

// Nebula: the accent as the prefs have it, with one taken from the
// palette filled in as its colour: the palette's accent tone in the
// context's mode, as the surfaces have it.
private fun worn(context: Context, prefs: LauncherPrefs): MaterialSurfaces.Accent {
    val worn = MaterialSurfaces.accent(prefs)
    if (!worn.fromPalette) return worn
    val night = ThemedColors.isNight(context)
    val tone = if (night) MaterialSurfaces.NIGHT_ACCENT else MaterialSurfaces.DAY_ACCENT
    val color = Styles.palette(context, prefs).tone(PaletteRole.PRIMARY, tone)
    return MaterialSurfaces.Accent(AccentColor.CUSTOM, HexColor.format(color, withAlpha = false))
}
