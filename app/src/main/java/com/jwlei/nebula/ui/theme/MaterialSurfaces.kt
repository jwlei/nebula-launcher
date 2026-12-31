package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPrefs
import kotlinx.serialization.Serializable

// Nebula: Material You on the launcher (StyleConfig.material), on with any
// Color palette but Nebula's own (PaletteRow): Material 3's tones of it for
// each kind of surface, light or dark as the launcher is, for the accent, and
// for the Clock and Calendar widgets. Colours picked before it stay stored,
// unread, and are back once it is off; one picked while it is on wins over it
// (MaterialOverrides). Opacity, blur and borders are no colours, and stay.
// Settings has a switch of its own (SettingsColors.SYSTEM), which wins over
// the Settings style the same way.
object MaterialSurfaces {

    // Each kind's plate by day and by night: the dock and drawer lowest,
    // menus a step up from them, and the bars tinted to stand out on both.
    private class Plate(val role: PaletteRole, val day: Int, val night: Int)

    private val PLATES = mapOf(
        SurfaceGroup.PANELS to Plate(PaletteRole.NEUTRAL_VARIANT, day = 95, night = 10),
        SurfaceGroup.WINDOWS to Plate(PaletteRole.NEUTRAL_VARIANT, day = 90, night = 20),
        SurfaceGroup.BARS to Plate(PaletteRole.SECONDARY, day = 90, night = 30)
    )

    private const val DAY_INK = 10
    private const val NIGHT_INK = 90
    // The palette's accent tone by day and by night: what the surfaces'
    // accents are dressed in, the launcher's accent under Material You
    // (AccentTheme), and the phone's own (accentSystem: system_accent1_600
    // by day, _200 by night).
    const val DAY_ACCENT = 40
    const val NIGHT_ACCENT = 80

    // Under this opacity the text is read on the wallpaper as much as on
    // the plate, so it is left to the surface's own default (PickedPlate too).
    const val INK_MIN_ALPHA = 0.5f
    private const val MID_TONE = 50.0

    fun on(prefs: LauncherPrefs): Boolean = StyleConfig.decode(prefs.colors.styleConfig).material

    fun inSettings(prefs: LauncherPrefs): Boolean = prefs.colors.settingsColors == SettingsColors.SYSTEM

    // What each surface is drawn with: its own style or the one it follows,
    // in Material's tones while that is on, but for the colours picked over
    // them.
    fun drawn(config: StyleConfig, prefs: LauncherPrefs, night: Boolean): Map<SurfaceId, SurfaceStyle> =
        SurfaceId.entries.associateWith { id ->
            val style = MaterialOverrides.worn(config, id).inMode(night)
            // Search by index is no kind's own: it dresses as the drawer it
            // follows.
            val group = SurfaceGroup.of(id.follows ?: id)
            when {
                id == SurfaceId.SETTINGS -> settingsStyle(config, prefs, night)
                !config.material || group == null -> style
                else -> dress(style, group, night, style.alpha ?: pageAlpha(id, config, prefs))
            }
        }

    // The Settings style, none while Settings is in Material You.
    fun settingsStyle(config: StyleConfig, prefs: LauncherPrefs, night: Boolean): SurfaceStyle =
        if (inSettings(prefs)) SurfaceStyle() else config.styleFor(SurfaceId.SETTINGS).inMode(night)

    // The opacity of a surface whose style sets none: its page's, and for
    // Search by index the drawer's as drawn.
    private fun pageAlpha(id: SurfaceId, config: StyleConfig, prefs: LauncherPrefs): Float = when (id) {
        SurfaceId.DOCK -> prefs.dock.dockBgOpacity
        SurfaceId.DRAWER -> prefs.drawer.drawerBgOpacity
        SurfaceId.INDEX,
        SurfaceId.DRAWER_DOCK -> config.effective(SurfaceId.DRAWER).alpha ?: prefs.drawer.drawerBgOpacity
        else -> 1f
    }

    // style with Material's tones for the colours it doesn't pick. alpha: how
    // solid it is drawn. A picked background may be light at night, or dark by
    // day: what is read on it takes the tones for it, not for the mode.
    fun dress(style: SurfaceStyle, group: SurfaceGroup, night: Boolean, alpha: Float): SurfaceStyle {
        val plate = PLATES.getValue(group)
        val onDark = toneOf(style.surface)?.let { it < MID_TONE } ?: night
        val ink = ColorSpec(PaletteRole.NEUTRAL, if (onDark) NIGHT_INK else DAY_INK)
        return style.copy(
            surface = style.surface.or(ColorSpec(plate.role, if (night) plate.night else plate.day)),
            text = style.text.or(if (alpha < INK_MIN_ALPHA) ColorSpec() else ink),
            accent = style.accent.or(ColorSpec(PaletteRole.PRIMARY, if (onDark) NIGHT_ACCENT else DAY_ACCENT))
        )
    }

    // The accent the launcher wears: the one picked, or while Material You is
    // on the palette's own. custom is the colour for AccentColor.CUSTOM.
    // fromPalette: the palette's accent tone, which takes a context to read
    // (AccentTheme fills it in as a Custom colour).
    data class Accent(val accent: AccentColor, val custom: String, val fromPalette: Boolean = false) {
        // The Custom colour, opaque; null for the others, and for a Custom
        // with none stored, which reads as its default.
        val color: Int? get() = if (accent == AccentColor.CUSTOM) HexColor.parse(custom)?.or(OPAQUE) else null
    }

    private const val OPAQUE = 0xFF000000.toInt()

    // Nebula: under Material You the accent is the palette's, one colour for
    // the controls and the surfaces alike. The phone's System palette has it
    // as a resource; Wallpaper, One colour and System before Android 12 are
    // read from the palette itself. The accent picked stays stored, unread.
    fun accent(prefs: LauncherPrefs, systemOffered: Boolean = AccentColor.SYSTEM in AccentColor.offered()): Accent =
        when {
            !on(prefs) -> Accent(prefs.colors.accentColor, prefs.colors.accentCustom)
            prefs.colors.paletteSource == PaletteSourceMode.SYSTEM && systemOffered -> Accent(AccentColor.SYSTEM, "")
            else -> Accent(AccentColor.CUSTOM, "", fromPalette = true)
        }

    // Whether a folder's icon takes the folder window's colour: as set, and
    // in place of a colour picked for it before Material You was on.
    fun folderIconMatches(prefs: LauncherPrefs): Boolean =
        prefs.folders.folderMatchWindowColor ||
            (on(prefs) && prefs.folders.folderPlateColor.isNotEmpty() && MaterialOverrides.folderIcon(prefs).isEmpty())

    // Nebula's widgets: a panel as the menus', and light text for what
    // stands straight on the wallpaper, in either mode.
    @Serializable
    data class WidgetColors(
        val panel: Int,
        val ink: Int,
        val muted: Int,
        val onWallpaper: Int,
        val onWallpaperMuted: Int
    )

    // Null while Material You is off.
    fun widgetFor(config: StyleConfig, palette: TonalPalette, night: Boolean): WidgetColors? =
        if (config.material) widget(palette, night) else null

    fun widget(palette: TonalPalette, night: Boolean): WidgetColors {
        val plate = PLATES.getValue(SurfaceGroup.WINDOWS)
        return WidgetColors(
            panel = palette.tone(plate.role, if (night) plate.night else plate.day),
            ink = palette.tone(PaletteRole.NEUTRAL, if (night) NIGHT_INK else DAY_INK),
            muted = palette.tone(PaletteRole.NEUTRAL_VARIANT, if (night) NIGHT_MUTED else DAY_MUTED),
            onWallpaper = palette.tone(PaletteRole.PRIMARY, WALLPAPER_INK),
            onWallpaperMuted = palette.tone(PaletteRole.PRIMARY, WALLPAPER_MUTED)
        )
    }

    private const val DAY_MUTED = 30
    private const val NIGHT_MUTED = 80
    private const val WALLPAPER_INK = 90
    private const val WALLPAPER_MUTED = 80
}

private fun ColorSpec.or(other: ColorSpec): ColorSpec = if (isDefault) other else this

// How light a colour is (Contrast's tone), null for none.
private fun toneOf(color: ColorSpec): Double? =
    if (color.fixed != null) HexColor.parse(color.fixed)?.let(Contrast::tone) else color.tone?.toDouble()
