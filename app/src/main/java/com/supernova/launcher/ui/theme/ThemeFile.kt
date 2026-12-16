package com.supernova.launcher.ui.theme

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.supernova.launcher.data.ChoicePref
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.data.StoredPref
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.SearchBarConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull

// Nebula: a look saved under a name, as a file that can be handed to someone
// else: every colour, opacity, blur, glass and border, the palette and the
// accent. What ColorReset resets and a preset writes, and no more: the
// layout, grid, sizes, spacing, light or dark and everything that names an
// app stay the phone's own, so a theme from anyone is safe to wear.
@Serializable
data class ThemeFile(
    // The format's number, and what tells a theme from any other JSON file:
    // 0 is not a theme.
    val nebulaTheme: Int = 0,
    val name: String = "",
    // The surfaces' styles, without their spacing.
    val style: StyleConfig = StyleConfig.EMPTY,
    val homeBar: BarGlass = BarGlass(),
    val homeBarAlpha: Float = 1f,
    val drawerBar: BarGlass = BarGlass(),
    val list: ListColors = ListColors(),
    // The plain settings, by LauncherPrefs field (ThemeFiles.specs).
    val prefs: Map<String, JsonPrimitive> = emptyMap()
)

// A search bar's glass (PaneGlass.Stored).
@Serializable
data class BarGlass(val style: String = IconGlass.OFF.name, val frost: Int = 0, val tint: String = "") {

    // As the bar keeps it, each part held to what a bar can have.
    fun stored() = PaneGlass.Stored(
        IconGlass.fromName(style.take(ThemeFiles.TEXT_MAX)),
        frost.coerceIn(0, PaneGlass.FROST_MAX),
        tint.takeIf { it.length <= ThemeFiles.TEXT_MAX }.orEmpty()
    )

    companion object {
        fun of(stored: PaneGlass.Stored) = BarGlass(stored.style.name, stored.frost, stored.tint)
    }
}

// The A-Z list's own colours (HomeList), "" for the labels'.
@Serializable
data class ListColors(
    val favoriteTiles: String = "",
    val favoriteRows: String = "",
    val appRows: String = "",
    val tiles: String = "",
    val letters: String = ""
)

object ThemeFiles {

    const val FORMAT = 1
    const val NAME_MAX = 40

    // A theme file is a few kilobytes; anything far past that is not one.
    internal const val FILE_MAX_CHARS = 512 * 1024

    // A colour, a seed or a choice's name: nothing longer is a setting.
    internal const val TEXT_MAX = 64

    // Nebula: the most themes one restore adds. A backup holds someone's few
    // looks; thousands would only make the Themes sheet crawl.
    internal const val RESTORE_MAX = 100

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        prettyPrint = true
    }

    // The settings held in a document of their own, which a theme takes
    // only its part of.
    private val documents = setOf<PrefSpec<*>>(Pref.styleConfig, Pref.searchBarConfig, Pref.homeScreens)

    // The plain settings a theme carries: the ones Reset all colors resets
    // and a preset writes. A new one of those kinds is then in a theme too.
    internal val specs: List<PrefSpec<*>> by lazy {
        val plain = LauncherPrefs()
        val glass = PaneGlass.Stored(IconGlass.OFF, 0, "")
        val named = ColorReset.writes(plain) + ColorPresets.writes(plain, ColorPreset.entries.first()) +
            GlassPrefs.folderWrites(glass) + GlassPrefs.iconWrites(glass)
        named.map { it.spec }.distinct() - documents
    }

    fun clean(name: String): String = name.trim().take(NAME_MAX)

    // The look those settings draw, under that name.
    fun of(prefs: LauncherPrefs, name: String): ThemeFile {
        val stored = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, prefs) }
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        val list = HomeScreens.list(prefs)
        return ThemeFile(
            nebulaTheme = FORMAT,
            name = clean(name),
            style = StyleConfig.decode(prefs.styleConfig).copy(spacing = emptyMap()),
            homeBar = BarGlass.of(bars.desktop.glassStored),
            homeBarAlpha = bars.desktop.alpha,
            drawerBar = BarGlass.of(bars.drawer.glassStored),
            list = ListColors(
                list.favoriteTiles.color, list.favoriteRows.color, list.appRows.color, list.tiles.color,
                list.letters.color
            ),
            prefs = specs.mapNotNull { spec -> primitive(spec.stored(stored))?.let { spec.field to it } }.toMap()
        )
    }

    // Wearing the theme over those settings: its look, and nothing else of
    // theirs changed. A value the file has wrong, or not at all, is left as
    // it is.
    fun writes(prefs: LauncherPrefs, theme: ThemeFile): List<PrefWrite<*>> {
        val stored = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, prefs) }
        val spacing = StyleConfig.decode(prefs.styleConfig).spacing
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        val worn = bars.copy(
            desktop = bars.desktop.withGlass(theme.homeBar.stored()).copy(alpha = theme.homeBarAlpha.coerceIn(0f, 1f)),
            drawer = bars.drawer.withGlass(theme.drawerBar.stored())
        )
        val colors = theme.list
        val listed = HomeScreens.withList(prefs) {
            copy(
                favoriteTiles = favoriteTiles.copy(color = text(colors.favoriteTiles)),
                favoriteRows = favoriteRows.copy(color = text(colors.favoriteRows)),
                appRows = appRows.copy(color = text(colors.appRows)),
                tiles = tiles.copy(color = text(colors.tiles)),
                letters = letters.copy(color = text(colors.letters))
            )
        }
        return listOf(
            PrefWrite(Pref.styleConfig, theme.style.copy(spacing = spacing).encode()),
            PrefWrite(Pref.searchBarConfig, worn.encode()),
            PrefWrite(Pref.homeScreens, listed.homeScreens)
        ) + specs.mapNotNull { spec -> theme.prefs[spec.field]?.let { write(spec, it, spec.stored(stored)) } }
    }

    // Whether two themes are one look, whatever they are called.
    fun sameLook(a: ThemeFile, b: ThemeFile): Boolean = a.copy(name = "") == b.copy(name = "")

    fun encode(theme: ThemeFile): String = json.encodeToString(ThemeFile.serializer(), theme)

    // Null for anything that is not a theme: another file, a backup, or a
    // theme this build can't read.
    fun decode(raw: String): ThemeFile? = raw.takeIf { it.length <= FILE_MAX_CHARS }
        ?.let { runCatching { json.decodeFromString(ThemeFile.serializer(), it) }.getOrNull() }
        ?.takeIf { it.nebulaTheme in 1..FORMAT }
        ?.let { it.copy(name = clean(it.name)) }

    // Nebula: a backup's themes put through a theme file's checks (decode):
    // a format this build reads, none bigger than a file may be, each name
    // cleaned, and no more than RESTORE_MAX.
    fun restorable(themes: List<ThemeFile>): List<ThemeFile> = themes.asSequence()
        .filter { it.nebulaTheme in 1..FORMAT && encode(it).length <= FILE_MAX_CHARS }
        .map { it.copy(name = clean(it.name)) }
        .take(RESTORE_MAX)
        .toList()

    private fun text(value: String): String = value.takeIf { it.length <= TEXT_MAX }.orEmpty()

    private fun primitive(stored: Any?): JsonPrimitive? = when (stored) {
        is Boolean -> JsonPrimitive(stored)
        is Number -> JsonPrimitive(stored)
        is String -> JsonPrimitive(stored)
        else -> null
    }

    // The file's value as the setting's own type, told by what the setting
    // holds now; null for one of another type, or a choice it doesn't have.
    // The casts hold: sample is what this very spec stored.
    @Suppress("UNCHECKED_CAST")
    private fun write(spec: PrefSpec<*>, raw: JsonPrimitive, sample: Any?): PrefWrite<*>? = when (spec) {
        is ChoicePref<*> -> spec.choices.firstOrNull { it.name == raw.content }
            ?.let { PrefWrite(spec as PrefSpec<Any>, it) }
        is StoredPref<*> -> when {
            raw.isString -> raw.content.takeIf { sample is String && it.length <= TEXT_MAX }
                ?.let { PrefWrite(spec as PrefSpec<String>, it) }
            sample is Boolean -> raw.booleanOrNull?.let { PrefWrite(spec as PrefSpec<Boolean>, it) }
            sample is Int -> raw.intOrNull?.let { PrefWrite(spec as PrefSpec<Int>, it) }
            sample is Float -> raw.floatOrNull?.let { PrefWrite(spec as PrefSpec<Float>, it) }
            else -> null
        }
    }
}
