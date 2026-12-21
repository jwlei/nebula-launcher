package com.supernova.launcher.data

import com.supernova.launcher.ui.theme.PaletteSourceMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: how themed icons are coloured and whether they sit on a plate, as
// one JSON (Pref.themedIconLook). New themed icon settings go here.
@Serializable
data class ThemedIconLook(
    val source: Source = Source.THEME,
    // OWN's colour as hex; "" until one is picked.
    val seed: String = "",
    // Off: the glyph alone, larger, with no plate and no icon shape, as an
    // icon pack of bare glyphs draws its own.
    val plate: Boolean = true
) {
    // Where the plate and glyph colours come from. THEME is the launcher's
    // palette, whatever that is made from; SYSTEM and WALLPAPER are Android's
    // tones of those whatever the theme uses; OWN is a picked colour's tones.
    // WHITE and BLACK are fixed pairs (a white glyph on black, a black one on
    // white) that stay as they are in dark and light: no tone of a palette is
    // pure white or black, and a glyph with no plate has to suit the
    // wallpaper, which doesn't turn with the theme.
    @Serializable
    enum class Source { THEME, SYSTEM, WALLPAPER, OWN, WHITE, BLACK }

    // The palette the colours are tones of, given the theme's own; null for
    // the fixed pairs, which are tones of none.
    fun palette(themeMode: PaletteSourceMode, themeSeed: String): Pair<PaletteSourceMode, String>? = when (source) {
        Source.THEME -> themeMode to themeSeed
        Source.SYSTEM -> PaletteSourceMode.SYSTEM to ""
        Source.WALLPAPER -> PaletteSourceMode.WALLPAPER to ""
        Source.OWN -> PaletteSourceMode.CUSTOM to seed
        Source.WHITE, Source.BLACK -> null
    }

    // The fixed pair as plate to glyph; null for a source with a palette.
    fun fixed(): Pair<Int, Int>? = when (source) {
        Source.WHITE -> BLACK_ARGB to WHITE_ARGB
        Source.BLACK -> WHITE_ARGB to BLACK_ARGB
        else -> null
    }

    fun encode(): String = if (this == ThemedIconLook()) "" else json.encodeToString(serializer(), this)

    companion object {
        private const val WHITE_ARGB = 0xFFFFFFFF.toInt()
        private const val BLACK_ARGB = 0xFF000000.toInt()

        private val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        fun decode(stored: String): ThemedIconLook =
            if (stored.isBlank()) {
                ThemedIconLook()
            } else {
                runCatching { json.decodeFromString(serializer(), stored) }.getOrDefault(ThemedIconLook())
            }

        fun of(prefs: LauncherPrefs): ThemedIconLook = decode(prefs.themedIconLook)
    }
}
