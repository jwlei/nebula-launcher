package com.supernova.launcher.ui.theme

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: the ready-made looks, offered on the Theme page and in the first
// run. This file is only what each one looks like; how it is stored, taken
// off and told from the user's own choices is ColorPresets'.
enum class ColorPreset(
    @StringRes val label: Int,
    internal val look: Look?,
    // The home screen's own blur, in tenths of a dp.
    internal val homeBlur: Int = 0
) {
    // Nebula as installed.
    DEFAULT(R.string.option_default, null),
    PURE_BLACK(
        R.string.preset_pure_black,
        Look(Mode("#000000", "#000000", bar = "#1A1A1A", "#FFFFFF", line = "#3A3A3A"), line = 1)
    ),
    BLACK_GRAPHITE(
        R.string.preset_black_graphite, Look(Mode("#000000", "#151515", bar = "#1F1F1F", "#F2F2F2", accent = "#D6D6D6"))
    ),
    // The palette's own tones for each surface (MaterialSurfaces).
    MATERIAL_SOLID(R.string.preset_material_solid, Look(day = null)),
    MATERIAL_TONAL(
        R.string.preset_material_tonal,
        Look(
            day = Mode(
                panel = ColorSpec(PaletteRole.NEUTRAL_VARIANT, tone = 90),
                window = ColorSpec(PaletteRole.PRIMARY, tone = 90),
                bar = ColorSpec(PaletteRole.PRIMARY, tone = 80),
                ink = ColorSpec(PaletteRole.PRIMARY, tone = 10),
                accent = ColorSpec(PaletteRole.PRIMARY, tone = 30)
            ),
            night = Mode(
                panel = ColorSpec(PaletteRole.NEUTRAL_VARIANT, tone = 10),
                window = ColorSpec(PaletteRole.PRIMARY, tone = 30),
                bar = ColorSpec(PaletteRole.PRIMARY, tone = 40),
                ink = ColorSpec(PaletteRole.PRIMARY, tone = 95),
                accent = ColorSpec(PaletteRole.PRIMARY, tone = 90)
            )
        )
    ),
    DEEP_SPACE(
        R.string.preset_deep_space,
        Look(
            day = Mode("#F1ECFF", "#FFFFFF", bar = "#E2D8FF", "#160D38", accent = "#592ACB"),
            night = Mode("#0A081C", "#1D1347", bar = "#2A1C62", "#F1ECFF", accent = "#FF4AA2")
        )
    ),
    MATERIAL_HAZE(
        R.string.preset_material_haze,
        Look(day = null, opacity = Opacity(dock = 0.5f, window = 0.6f, bar = 0.55f, drawer = 0.6f), blur = 96)
    ),
    CLEAR_GLASS(
        R.string.preset_clear_glass,
        Look(
            day = Mode("#FFFFFF", "#FFFFFF", bar = "#FFFFFF", "#11161D", line = "#73FFFFFF"),
            night = Mode("#0C0E16", "#0C0E16", bar = "#FFFFFF", "#FFFFFF", line = "#73FFFFFF"),
            opacity = Opacity(dock = 0.15f, window = 0.7f, bar = 0.2f, drawer = 0.7f),
            line = 1, icons = Glass(frost = 0)
        )
    ),
    SMOKED_GLASS(
        R.string.preset_smoked_glass,
        Look(
            Mode("#0C0E16", "#0C0E16", bar = "#0C0E16", "#FFFFFF"),
            opacity = Opacity(dock = 0.5f, window = 0.75f, bar = 0.55f, drawer = 0.75f),
            blur = 16, icons = Glass(frost = 15, tint = "#800C0E16")
        )
    ),
    WHITE_FROST(
        R.string.preset_white_frost,
        Look(
            day = Mode("#FFFFFF", "#FFFFFF", bar = "#FFFFFF", "#11161D"),
            night = Mode("#2A2E37", "#2A2E37", bar = "#3A3F4A", "#FFFFFF"),
            opacity = Opacity(dock = 0.45f, window = 0.78f, bar = 0.55f, drawer = 0.78f),
            blur = 240, icons = Glass(frost = 75)
        )
    ),
    // The wallpaper itself softened, and light tints of the phone's colour on
    // it. Windows and the drawer are read, so they take a dark tone of it.
    SOFT_BLUR(
        R.string.preset_soft_blur,
        Look(
            day = Mode(
                panel = ColorSpec(PaletteRole.PRIMARY, tone = 70),
                window = ColorSpec(PaletteRole.PRIMARY, tone = 20),
                bar = ColorSpec(PaletteRole.PRIMARY, tone = 70),
                ink = ColorSpec(fixed = "#FFFFFF"),
                accent = ColorSpec(PaletteRole.PRIMARY, tone = 90)
            ),
            opacity = Opacity(dock = 0.38f, window = 0.7f, bar = 0.38f, drawer = 0.7f),
            blur = 96
        ),
        homeBlur = 96
    ),
    // A bar has no border to stand out with, so its plate is a step off.
    HIGH_CONTRAST(
        R.string.preset_high_contrast,
        Look(
            day = Mode("#FFFFFF", "#FFFFFF", bar = "#E6E6E6", "#000000", accent = "#0033CC", line = "#000000"),
            night = Mode("#000000", "#000000", bar = "#262626", "#FFFFFF", accent = "#FFD600", line = "#FFFFFF"),
            line = 2
        )
    );

    // day: null for the palette's own tones, by day and by night
    // (material); night: null for the same as by day. blur in tenths of a dp; line, the border's width in dp.
    internal class Look(
        val day: Mode?,
        val night: Mode? = null,
        val opacity: Opacity = Opacity(1f, 1f, 1f, drawer = 1f),
        val blur: Int = 0,
        val line: Int = 0,
        val icons: Glass? = null
    ) {
        val material: Boolean get() = day == null

        // Coloured from the phone's palette, rather than by itself.
        val fromPalette: Boolean get() = material || day?.panel?.role != null
    }

    // The dock and the drawer (panel), windows and menus, and the search
    // bars, what is read on them, the accent (null: the launcher's own) and
    // the border.
    internal class Mode(
        val panel: ColorSpec,
        val window: ColorSpec,
        val bar: ColorSpec,
        val ink: ColorSpec,
        val accent: ColorSpec = ColorSpec(),
        val line: String? = null
    ) {
        constructor(
            panel: String, window: String, bar: String, ink: String, accent: String? = null, line: String? = null
        ) : this(
            ColorSpec(fixed = panel), ColorSpec(fixed = window), ColorSpec(fixed = bar), ColorSpec(fixed = ink),
            ColorSpec(fixed = accent), line
        )
    }

    // The drawer covers the home screen and holds a page of names: it needs
    // more behind them than the dock.
    internal class Opacity(val dock: Float, val window: Float, val bar: Float, val drawer: Float)

    internal class Glass(val frost: Int, val tint: String = "")
}
