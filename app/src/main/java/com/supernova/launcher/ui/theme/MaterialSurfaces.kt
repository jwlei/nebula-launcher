package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import kotlinx.serialization.Serializable

// Nebula: Material You for every surface that follows Theme, as one switch
// (StyleConfig.material): Material 3's tones of the Color palette for each
// kind of surface, light or dark as the launcher is, and for the Clock and
// Calendar widgets. It only fills in what nothing was picked for, so a
// colour picked for a kind, and a surface with a style of its own, stay.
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
    private const val DAY_ACCENT = 40
    private const val NIGHT_ACCENT = 80

    // Under this opacity the text is read on the wallpaper as much as on
    // the plate, so it is left to the surface's own default.
    private const val INK_MIN_ALPHA = 0.5f

    // What each surface is drawn with, Material You's tones filled in
    // for those that follow Theme.
    fun drawn(config: StyleConfig, prefs: LauncherPrefs, night: Boolean): Map<SurfaceId, SurfaceStyle> =
        SurfaceId.entries.associateWith { id ->
            val style = config.effective(id)
            val group = SurfaceGroup.of(id)
            if (!config.material || group == null || config.isOwn(id)) {
                style
            } else {
                val alpha = style.alpha ?: when (id) {
                    SurfaceId.DOCK -> prefs.dockBgOpacity
                    SurfaceId.DRAWER -> prefs.drawerBgOpacity
                    else -> 1f
                }
                fill(style, group, night, alpha)
            }
        }

    // style with Material's tones where it picks none. A picked background
    // keeps the text worked out for it. alpha: how solid it is drawn.
    fun fill(style: SurfaceStyle, group: SurfaceGroup, night: Boolean, alpha: Float): SurfaceStyle {
        val accent = style.accent.or(ColorSpec(PaletteRole.PRIMARY, if (night) NIGHT_ACCENT else DAY_ACCENT))
        if (!style.surface.isDefault) return style.copy(accent = accent)
        val plate = PLATES.getValue(group)
        val ink = ColorSpec(PaletteRole.NEUTRAL, if (night) NIGHT_INK else DAY_INK)
        return style.copy(
            surface = ColorSpec(plate.role, if (night) plate.night else plate.day),
            text = if (alpha < INK_MIN_ALPHA) style.text else style.text.or(ink),
            accent = accent
        )
    }

    private fun ColorSpec.or(other: ColorSpec): ColorSpec = if (isDefault) other else this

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
