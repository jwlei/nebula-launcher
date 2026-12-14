package com.supernova.launcher.ui.theme

import android.content.Context
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: the settings pages' colours: Nebula's own (DEFAULT), or the phone's
// Material You tones (SYSTEM). A page colour picked when there was one
// (CUSTOM) reads as Nebula's own: the Settings style's background is for that.
// AccentTheme lays them over the settings colour resources when Settings
// opens, so the page, cards, tab bar, sheets and text all take them.
@kotlinx.serialization.Serializable(with = SettingsColors.Names::class)
enum class SettingsColors {
    DEFAULT,
    SYSTEM;

    object Names : SettingEnumSerializer<SettingsColors>("SettingsColors", entries, DEFAULT)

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
        private const val BLACK = 0
        private const val DARK_BASE = 10
        private const val DARK_RAISED = 20
        private const val DARK_PAGE = 0.6f
        private const val DARK_CARD = 0.35f
        private const val OPAQUE = 0xFF shl 24
        private const val HALF = 0.5
        private const val CARD_LIFT_LIGHT = 0.7f
        private const val CARD_LIFT_DARK = 0.06f

        fun scheme(context: Context, prefs: LauncherPrefs): Scheme {
            if (prefs.settingsColors == DEFAULT) return base(context)
            val palette = PaletteFactory.resolve(
                context, PaletteSourceMode.SYSTEM, "", AccentTheme.color(context, prefs)
            )
            return fromPalette(palette, ThemedColors.isNight(context))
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
                    page = ColorUtils.blendARGB(neutral(BLACK), neutral(DARK_BASE), DARK_PAGE),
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
            R.color.raised to raisedOn(scheme.card)
        )
    }
}
