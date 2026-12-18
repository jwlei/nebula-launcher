package com.supernova.launcher.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import com.google.android.material.color.utilities.CorePalette
import com.google.android.material.color.utilities.Hct
import com.supernova.launcher.data.SettingEnumSerializer

@kotlinx.serialization.Serializable(with = PaletteSourceMode.Names::class)
enum class PaletteSourceMode {
    SYSTEM,
    WALLPAPER,
    CUSTOM;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<PaletteSourceMode>("PaletteSourceMode", entries, SYSTEM)

    companion object {
        fun fromName(name: String): PaletteSourceMode = Names.parse(name)
    }
}

// Thirteen tones per role, indexed parallel to ToneRamp.TONES.
class TonalPalette(
    val primary: IntArray,
    val secondary: IntArray,
    val neutral: IntArray,
    val neutralVariant: IntArray
) {
    fun tone(role: PaletteRole, tone: Int): Int {
        val ramp = when (role) {
            PaletteRole.PRIMARY -> primary
            PaletteRole.SECONDARY -> secondary
            PaletteRole.NEUTRAL -> neutral
            PaletteRole.NEUTRAL_VARIANT -> neutralVariant
        }
        return ramp[ToneRamp.indexOfTone(tone)]
    }
}

object PaletteFactory {

    // system_accent1_<shade> shades parallel to ToneRamp.TONES: tone 0 is
    // shade 1000, tone 100 is shade 0.
    private val accentShadeIds = intArrayOf(
        android.R.color.system_accent1_1000, android.R.color.system_accent1_900,
        android.R.color.system_accent1_800, android.R.color.system_accent1_700,
        android.R.color.system_accent1_600, android.R.color.system_accent1_500,
        android.R.color.system_accent1_400, android.R.color.system_accent1_300,
        android.R.color.system_accent1_200, android.R.color.system_accent1_100,
        android.R.color.system_accent1_50, android.R.color.system_accent1_10,
        android.R.color.system_accent1_0
    )
    private val neutralShadeIds = intArrayOf(
        android.R.color.system_neutral1_1000, android.R.color.system_neutral1_900,
        android.R.color.system_neutral1_800, android.R.color.system_neutral1_700,
        android.R.color.system_neutral1_600, android.R.color.system_neutral1_500,
        android.R.color.system_neutral1_400, android.R.color.system_neutral1_300,
        android.R.color.system_neutral1_200, android.R.color.system_neutral1_100,
        android.R.color.system_neutral1_50, android.R.color.system_neutral1_10,
        android.R.color.system_neutral1_0
    )
    private val neutralVariantShadeIds = intArrayOf(
        android.R.color.system_neutral2_1000, android.R.color.system_neutral2_900,
        android.R.color.system_neutral2_800, android.R.color.system_neutral2_700,
        android.R.color.system_neutral2_600, android.R.color.system_neutral2_500,
        android.R.color.system_neutral2_400, android.R.color.system_neutral2_300,
        android.R.color.system_neutral2_200, android.R.color.system_neutral2_100,
        android.R.color.system_neutral2_50, android.R.color.system_neutral2_10,
        android.R.color.system_neutral2_0
    )

    // Nebula: one colour for every palette that has none of its own to go
    // by: a wallpaper that reports no colours (some live ones) or only greys,
    // and a One colour palette with none stored. Fixed, so the palette never
    // hangs on the accent, the mode or the context it is read in.
    const val FALLBACK_SEED = 0xFF2E89FF.toInt()

    // Below this chroma a wallpaper's colour has no hue worth building on;
    // Android falls back to a blue for it too.
    private const val GREY_CHROMA = 5.0

    fun resolve(context: Context, mode: PaletteSourceMode, seedHex: String): TonalPalette =
        when (mode) {
            PaletteSourceMode.SYSTEM ->
                if (Build.VERSION.SDK_INT >= 31) fromSystem(context)
                else fromWallpaper(wallpaperSeed(context))
            PaletteSourceMode.WALLPAPER -> fromWallpaper(wallpaperSeed(context))
            PaletteSourceMode.CUSTOM -> fromSeed(parseSeed(seedHex) ?: FALLBACK_SEED)
        }

    // A function, so these Android 12 colors are only read on it.
    @RequiresApi(Build.VERSION_CODES.S)
    private fun secondaryShadeIds() = intArrayOf(
        android.R.color.system_accent2_1000, android.R.color.system_accent2_900,
        android.R.color.system_accent2_800, android.R.color.system_accent2_700,
        android.R.color.system_accent2_600, android.R.color.system_accent2_500,
        android.R.color.system_accent2_400, android.R.color.system_accent2_300,
        android.R.color.system_accent2_200, android.R.color.system_accent2_100,
        android.R.color.system_accent2_50, android.R.color.system_accent2_10,
        android.R.color.system_accent2_0
    )

    @RequiresApi(Build.VERSION_CODES.S)
    private fun fromSystem(context: Context): TonalPalette {
        // Nebula: some phones leave a step at its stock colour (RampMend).
        fun ramp(ids: IntArray) = RampMend.mended(IntArray(ids.size) { context.getColor(ids[it]) })
        return TonalPalette(
            primary = ramp(accentShadeIds),
            secondary = ramp(secondaryShadeIds()),
            neutral = ramp(neutralShadeIds),
            neutralVariant = ramp(neutralVariantShadeIds)
        )
    }

    // Nebula: the palette Android would make of the wallpaper's colour, by
    // Material's own colour science (HCT tones, the fixed chromas of its
    // Tonal spot), so Wallpaper and System agree on the same wallpaper.
    @android.annotation.SuppressLint("RestrictedApi")
    fun fromWallpaper(seed: Int?): TonalPalette {
        val colored = seed?.takeIf { Hct.fromInt(it).chroma >= GREY_CHROMA } ?: FALLBACK_SEED
        return of(CorePalette.of(colored))
    }

    // Nebula: a picked colour's palette, keeping its own colourfulness: a
    // muted pick stays muted (Material's content palette).
    @android.annotation.SuppressLint("RestrictedApi")
    fun fromSeed(seed: Int): TonalPalette = of(CorePalette.contentOf(seed))

    @android.annotation.SuppressLint("RestrictedApi")
    private fun of(core: CorePalette): TonalPalette {
        fun ramp(palette: com.google.android.material.color.utilities.TonalPalette) =
            IntArray(ToneRamp.TONES.size) { palette.tone(ToneRamp.TONES[it]) }
        return TonalPalette(
            primary = ramp(core.a1),
            secondary = ramp(core.a2),
            neutral = ramp(core.n1),
            neutralVariant = ramp(core.n2)
        )
    }

    private fun wallpaperSeed(context: Context): Int? = runCatching {
        WallpaperManager.getInstance(context)
            .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?.primaryColor?.toArgb()
    }.getOrNull()

    private fun parseSeed(hex: String): Int? {
        val digits = hex.removePrefix("#")
        if (digits.length != 6) return null
        val rgb = digits.toLongOrNull(16) ?: return null
        return (0xFF shl 24) or rgb.toInt()
    }
}
