package com.supernova.launcher.ui.theme

import android.content.Context
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer
import kotlin.math.roundToInt

// Nebula: the settings pages' colours: the launcher's own look (THEME), Nebula's
// fixed colours (NEBULA, offered as Default), those on black in dark mode
// (BLACK), or the phone's Material You tones (SYSTEM). AccentTheme lays them
// over the settings colour resources when Settings opens, so the page, cards,
// tab bar, sheets and text all take them.
@kotlinx.serialization.Serializable(with = SettingsColors.Names::class)
enum class SettingsColors {
    THEME,
    NEBULA,
    BLACK,
    SYSTEM;

    // "DEFAULT" was Nebula's own before Theme came: those move to Theme once,
    // as a page colour from before (CUSTOM) does. Nebula's own is NEBULA now.
    object Names : SettingEnumSerializer<SettingsColors>(
        "SettingsColors", entries, THEME, aliases = mapOf("DEFAULT" to THEME)
    )

    // What the settings pages are drawn with, in the mode they are in.
    data class Scheme(val page: Int, val card: Int, val ink: Int, val inkSecondary: Int, val divider: Int)

    companion object {
        // Material 3's tones for each role. The dark page sits between
        // black and tone 10 (Material's dark surface is near tone 6), the dark
        // card a little past tone 10.
        private const val LIGHT_PAGE = 95
        private const val LIGHT_CARD = 99
        private const val LIGHT_INK = 10
        private const val LIGHT_MUTED = 30
        private const val LIGHT_LINE = 90
        private const val DARK_INK = 90
        private const val DARK_MUTED = 80
        private const val DARK_LINE = 30
        private const val BLACK_TONE = 0
        private const val DARK_BASE = 10
        private const val DARK_RAISED = 20
        private const val DARK_PAGE = 0.6f
        private const val DARK_CARD = 0.35f
        private const val OPAQUE = 0xFF shl 24
        private const val HALF = 0.5
        private const val CARD_LIFT_LIGHT = 0.7f
        private const val CARD_LIFT_DARK = 0.06f
        // Contrast.tone's middle (0 black to 100 white).
        private const val MID_TONE = 50.0
        private const val LIGHT_PAGE_STEP = 0.04f
        private const val MUTED_STEP = 0.35f
        private const val LINE_STEP = 0.85f
        private const val WHITE = -1
        private const val BLACK_PAGE = 0xFF000000.toInt()
        private const val BLACK_CARD = 0xFF141414.toInt()
        private const val BLACK_LINE = 0xFF2A2A2A.toInt()
        private const val CHANNEL = 0xFF
        private const val RED = 16
        private const val GREEN = 8

        // Nebula: the hairlines between a card's rows, the text this faint
        // (SettingsActivity's cards and their preview, SettingsWindowPreview).
        const val CARD_DIVIDER_ALPHA = 0x1A

        // Theme's comes from the launcher's resolved styles (Styles works it
        // out with them, through `themed`, so it never asks itself).
        fun scheme(
            context: Context,
            prefs: LauncherPrefs,
            themed: () -> Scheme = { Styles.resolve(context, prefs).settings ?: base(context) }
        ): Scheme = when (prefs.settingsColors) {
            THEME -> themed()
            NEBULA -> base(context)
            BLACK -> if (ThemedColors.isNight(context)) onBlack(base(context)) else base(context)
            SYSTEM -> fromPalette(
                PaletteFactory.resolve(context, PaletteSourceMode.SYSTEM, ""),
                ThemedColors.isNight(context)
            )
        }

        // Theme: the launcher's Material tones while those are on, else its
        // Windows and menus colour as drawn, else (nothing styles those)
        // Nebula's own.
        fun themed(context: Context, palette: TonalPalette, config: StyleConfig, window: ResolvedSurface?): Scheme =
            when {
                config.material -> fromPalette(palette, ThemedColors.isNight(context))
                window != null -> fromWindow(window.surface, window.text, window.textPicked)
                else -> base(context)
            }

        // A page in the window's colour, made solid (Settings can't be see-
        // through), with cards lifted from it and its text in two strengths.
        // A light page steps a touch toward the text, so white cards show.
        // A faint window's text is the wallpaper's or the theme's (PickedPlate),
        // white on a pale colour by night: on the solid one it is read off that,
        // unless it was picked or is on the other side of it already.
        fun fromWindow(window: Int, text: Int, textPicked: Boolean): Scheme {
            val surface = window or OPAQUE
            val light = Contrast.tone(surface) > MID_TONE
            val reads = textPicked || (Contrast.tone(text) > MID_TONE) != light
            val ink = if (reads) text or OPAQUE else Contrast.readableOn(surface, Styles.DARK_TEXT, WHITE)
            return Scheme(
                page = if (light) mix(surface, ink, LIGHT_PAGE_STEP) else surface,
                card = mix(surface, WHITE, if (light) CARD_LIFT_LIGHT else CARD_LIFT_DARK),
                ink = ink,
                inkSecondary = mix(ink, surface, MUTED_STEP),
                divider = mix(ink, surface, LINE_STEP)
            )
        }

        // Nebula's own on a black page, its cards a near-black step up.
        fun onBlack(own: Scheme): Scheme = own.copy(page = BLACK_PAGE, card = BLACK_CARD, divider = BLACK_LINE)

        // a toward b by t, channel by channel, opaque.
        private fun mix(a: Int, b: Int, t: Float): Int {
            fun channel(shift: Int): Int {
                val from = a shr shift and CHANNEL
                val to = b shr shift and CHANNEL
                return (from + (to - from) * t).roundToInt() shl shift
            }
            return OPAQUE or channel(RED) or channel(GREEN) or channel(0)
        }

        // Nebula's own, from the base colours, which nothing overrides.
        fun base(context: Context) = Scheme(
            page = context.getColor(R.color.settingsBasePage),
            card = context.getColor(R.color.settingsBaseCard),
            ink = context.getColor(R.color.settingsBaseInk),
            inkSecondary = context.getColor(R.color.settingsBaseInkSecondary),
            divider = context.getColor(R.color.settingsBaseDivider)
        )

        // Material 3's roles: a neutral page with near-white (or lifted dark)
        // cards on it, neutral text and neutral-variant secondary text and
        // hairlines.
        fun fromPalette(palette: TonalPalette, night: Boolean): Scheme {
            fun neutral(tone: Int) = palette.tone(PaletteRole.NEUTRAL, tone)
            fun variant(tone: Int) = palette.tone(PaletteRole.NEUTRAL_VARIANT, tone)
            return if (night) {
                Scheme(
                    page = ColorUtils.blendARGB(neutral(BLACK_TONE), neutral(DARK_BASE), DARK_PAGE),
                    card = ColorUtils.blendARGB(neutral(DARK_BASE), neutral(DARK_RAISED), DARK_CARD),
                    ink = neutral(DARK_INK),
                    inkSecondary = variant(DARK_MUTED),
                    divider = variant(DARK_LINE)
                )
            } else {
                Scheme(
                    page = neutral(LIGHT_PAGE),
                    card = neutral(LIGHT_CARD),
                    ink = neutral(LIGHT_INK),
                    inkSecondary = variant(LIGHT_MUTED),
                    divider = variant(LIGHT_LINE)
                )
            }
        }

        // The cards on a page of this surface: the scheme's own on its own
        // page, else the surface lifted toward white (a lot on a light one, a
        // touch on a dark one). SettingsActivity and its preview share it.
        fun cardOn(surface: Int, scheme: Scheme): Int = when {
            surface == scheme.page -> scheme.card
            ColorUtils.calculateLuminance(surface or OPAQUE) > HALF ->
                ColorUtils.blendARGB(surface, android.graphics.Color.WHITE, CARD_LIFT_LIGHT)
            else -> ColorUtils.blendARGB(surface, android.graphics.Color.WHITE, CARD_LIFT_DARK)
        }

        // Dialogs, over the cards: a touch lighter than a dark card, a light
        // one's own colour (as raised is in colors.xml).
        fun raisedOn(card: Int): Int =
            if (ColorUtils.calculateLuminance(card or OPAQUE) > HALF) {
                card
            } else {
                ColorUtils.blendARGB(card, android.graphics.Color.WHITE, CARD_LIFT_DARK)
            }

        // The settings colour resources the scheme rewrites, and the dialogs'.
        fun resources(scheme: Scheme): Map<Int, Int> = mapOf(
            R.color.settingsPage to scheme.page,
            R.color.settingsCard to scheme.card,
            R.color.settingsNav to scheme.card,
            R.color.settingsInk to scheme.ink,
            R.color.settingsInkSecondary to scheme.inkSecondary,
            R.color.settingsDivider to scheme.divider,
            R.color.raised to raisedOn(scheme.card),
            // Nebula: the dialogs' text, on that plate.
            R.color.dialogText to scheme.ink,
            R.color.dialogTextSecondary to scheme.inkSecondary
        )
    }
}
