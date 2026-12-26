package com.supernova.launcher.ui.theme

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.supernova.launcher.data.ChoicePref
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.data.StoredPref
import com.supernova.launcher.data.ThemedIconLook
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DockPill
import com.supernova.launcher.ui.DrawerSearchBarConfig
import com.supernova.launcher.ui.FolderBehind
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.settings.DrawerDockSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull

// Nebula: a look saved under a name, as a file that can be handed to someone
// else: every colour, opacity, blur, glass, border and corner, the palette
// and the accent. The presets are such files too (PresetFiles). The layout,
// grid, sizes, spacing, light or dark and everything that names an app stay
// the phone's own, so a theme from anyone is safe to wear. A surface's
// shadow (SurfaceShadow) goes with the theme where it has one.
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
    val themedIcons: IconColors = IconColors(),
    // The plain settings, by LauncherPrefs field (ThemeFiles.specs).
    val prefs: Map<String, JsonPrimitive> = emptyMap(),
    // The blur behind a folder in the drawer, where it isn't the home
    // screen's (folderBehindBlur, among prefs).
    val folderBlurDrawer: Int? = null,
    // The corners kept outside the style; null in a file from before they
    // were a theme's, which leaves the phone's.
    val corners: Corners? = null
)

// The docks' and the search bars' corners, which their own settings hold
// rather than the style (a surface's corners are in style), and whether
// the drawer's dock has a background: their shape, which is the look's.
@Serializable
data class Corners(
    // DockPill.cornerDp: 0, square, to DockPill.FULL_DP, fully round.
    val dock: Int = 0,
    val homeBar: Int = DesktopSearchBarConfig.MAX_RADIUS,
    // Null for the stock outlined box's.
    val drawerBar: Int? = null,
    val drawerDock: Int = DrawerDock.RADIUS_DEFAULT,
    val drawerDockPill: Boolean = false,
    val drawerDockPanel: Boolean = true,
    // Whether the dock's bottom corners take its radius at the bottom edge
    // (DockPill). A file from before that was a setting has none, and reads
    // as it did: Full was the pill, round all the way, anything less square
    // there. A look that keeps to that writes none either.
    val dockRoundBottom: Boolean = dock >= DockPill.FULL_DP
) {
    private val dockDp: Int get() = dock.coerceIn(0, DockPill.FULL_DP)

    // The pill's own radius, which is the dock's while its bottom corners
    // are round, and none without: kept with the spacing (ThemeFiles.writes).
    fun dockOwnRadius(): Int = if (dockRoundBottom) dockDp else DockPill.FULL_DP

    // The bars with these corners.
    fun on(bars: SearchBarConfig) = bars.copy(
        desktop = bars.desktop.copy(radius = homeBar.coerceIn(0, DesktopSearchBarConfig.MAX_RADIUS)),
        drawer = bars.drawer.copy(radius = drawerBar?.coerceIn(0, DrawerSearchBarConfig.MAX_RADIUS))
    )

    // The docks' corners and the drawer dock's background. Whether the
    // home dock has a background is the file's dockBgStyle; its pill's own
    // radius goes with the spacing (dockOwnRadius).
    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val set = DockPill.writes(prefs, dockDp, dockRoundBottom)
            .filter { it.spec == Pref.dockBgPill || it.spec == Pref.dockBgRadius }
        // Round bottom corners leave the rounded dock's radius unread, and
        // unwritten: back to the launcher's own, so a file gives the same
        // settings whatever was worn before it.
        val home = if (set.any { it.spec == Pref.dockBgRadius }) {
            set
        } else {
            set + PrefWrite(Pref.dockBgRadius, LauncherPrefs().dockBgRadius)
        }
        return home + PartWrite.extras(prefs) {
            copy(
                dock = dock.copy(
                    radiusDp = drawerDock.coerceIn(0, DrawerDockSettings.RADIUS_MAX),
                    pill = drawerDockPill,
                    background = drawerDockPanel
                )
            )
        }
    }

    companion object {
        fun of(prefs: LauncherPrefs): Corners {
            val bars = SearchBarConfig.decode(prefs.searchBarConfig)
            val dock = DrawerExtras.of(prefs).dock
            val corner = DockPill.cornerDp(prefs)
            return Corners(
                corner, bars.desktop.radius, bars.drawer.radius,
                dock.radiusDp, dock.pill, dock.background,
                // A square dock has no radius for them to take.
                dockRoundBottom = corner > 0 && prefs.dockBgPill
            )
        }
    }
}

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

// The A-Z list's own colours (HomeList): "" is the labels' colour for names
// and letters, and the LETTERS surface's for the marked letter and the search
// button. Every colour the list has is here and nowhere else, so a theme, a
// colour reset and "is this look untouched" always agree on them.
@Serializable
data class ListColors(
    val favoriteTiles: String = "",
    val favoriteRows: String = "",
    val appRows: String = "",
    val tiles: String = "",
    val letters: String = "",
    val mark: String = "",
    val search: String = "",
    val searchIcon: String = ""
) {

    // That list in these colours, the rest of it as it is. A text too long
    // to be a colour is none.
    fun on(list: HomeList): HomeList = list.copy(
        favoriteTiles = list.favoriteTiles.copy(color = text(favoriteTiles)),
        favoriteRows = list.favoriteRows.copy(color = text(favoriteRows)),
        appRows = list.appRows.copy(color = text(appRows)),
        tiles = list.tiles.copy(color = text(tiles)),
        letters = list.letters.copy(color = text(letters), markColor = text(mark)),
        search = list.search.copy(color = text(search), iconColor = text(searchIcon))
    )

    private fun text(value: String): String = value.takeIf { it.length <= ThemeFiles.TEXT_MAX }.orEmpty()

    companion object {
        fun of(list: HomeList) = ListColors(
            list.favoriteTiles.color, list.favoriteRows.color, list.appRows.color, list.tiles.color,
            list.letters.color, list.letters.markColor, list.search.color, list.search.iconColor
        )
    }
}

// Where the themed icons' colours come from, and One color's own while that is
// it (ThemedIconLook). Whether the icons sit on a plate stays the phone's.
@Serializable
data class IconColors(val source: String = ThemedIconLook.Source.THEME.name, val seed: String = "") {

    // Those icons in these colours. A source this build doesn't have is the
    // theme's, and a text too long to be a colour is none.
    fun on(look: ThemedIconLook): ThemedIconLook = look.copy(
        source = ThemedIconLook.Source.entries.firstOrNull { it.name == source } ?: ThemedIconLook.Source.THEME,
        seed = seed.takeIf { it.length <= ThemeFiles.TEXT_MAX }.orEmpty()
    )

    companion object {
        fun of(look: ThemedIconLook) =
            IconColors(look.source.name, look.seed.takeIf { look.source == ThemedIconLook.Source.OWN }.orEmpty())
    }
}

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
    private val documents =
        setOf<PrefSpec<*>>(Pref.styleConfig, Pref.searchBarConfig, Pref.homeScreens, Pref.themedIconLook)

    // The plain settings a theme carries: the ones Reset all colors resets
    // and a preset writes. A new one of those kinds is then in a theme too.
    internal val specs: List<PrefSpec<*>> by lazy {
        val plain = LauncherPrefs()
        val glass = PaneGlass.Stored(IconGlass.OFF, 0, "")
        // Named here rather than taken from a preset's writes, which are a
        // theme's themselves (Nebula's too, PlainLook.writes) and read this.
        val glazed = GlassPrefs.iconWrites(glass) + GlassPrefs.folderWrites(glass)
        (ColorReset.toPlain(plain).map { it.spec } + PlainLook.specs + glazed.map { it.spec }).distinct() - documents
    }

    fun clean(name: String): String = name.trim().take(NAME_MAX)

    // The look those settings draw, under that name.
    fun of(prefs: LauncherPrefs, name: String): ThemeFile {
        val stored = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, prefs) }
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        return ThemeFile(
            nebulaTheme = FORMAT,
            name = clean(name),
            style = StyleConfig.decode(prefs.styleConfig).copy(spacing = emptyMap()),
            homeBar = BarGlass.of(bars.desktop.glassStored),
            homeBarAlpha = bars.desktop.alpha,
            drawerBar = BarGlass.of(bars.drawer.glassStored),
            list = ListColors.of(HomeScreens.list(prefs)),
            themedIcons = IconColors.of(ThemedIconLook.of(prefs)),
            prefs = specs.mapNotNull { spec -> primitive(spec.stored(stored))?.let { spec.field to it } }.toMap(),
            folderBlurDrawer = DrawerFolderBlur.of(prefs),
            corners = Corners.of(prefs)
        )
    }

    // Wearing the theme over those settings: its look, and nothing else of
    // theirs changed. A value the file has wrong, or not at all, is left as
    // it is.
    fun writes(prefs: LauncherPrefs, theme: ThemeFile): List<PrefWrite<*>> {
        val stored = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, prefs) }
        val corners = theme.corners
        // The pill's own radius is the dock's corner, kept with the spacing.
        val spacing = StyleConfig.decode(
            (if (corners == null) prefs else DockPill.withRadius(prefs, corners.dockOwnRadius())).styleConfig
        ).spacing
        // Nebula: a shadow the theme has none for stays the phone's (SurfaceShadow).
        val shadows = StyleConfig.decode(prefs.styleConfig).shadows + theme.style.shadows
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        val glazed = bars.copy(
            desktop = bars.desktop.withGlass(theme.homeBar.stored()).copy(alpha = theme.homeBarAlpha.coerceIn(0f, 1f)),
            drawer = bars.drawer.withGlass(theme.drawerBar.stored())
        )
        val worn = corners?.on(glazed) ?: glazed
        val listed = HomeScreens.withList(prefs) { theme.list.on(this) }
        // One that says no blur behind a folder leaves the drawer's as well.
        val blurred = if (Pref.folderBehindBlur.field in theme.prefs) {
            DrawerFolderBlur.with(prefs, theme.folderBlurDrawer?.coerceIn(0, FolderBehind.BLUR_MAX))
        } else {
            prefs
        }
        return listOf(
            PrefWrite(Pref.styleConfig, theme.style.copy(spacing = spacing, shadows = shadows).encode()),
            PrefWrite(Pref.searchBarConfig, worn.encode()),
            PrefWrite(Pref.homeScreens, listed.homeScreens),
            PrefWrite(Pref.themedIconLook, theme.themedIcons.on(ThemedIconLook.of(prefs)).encode())
        ) + specs.mapNotNull { spec -> theme.prefs[spec.field]?.let { write(spec, it, spec.stored(stored)) } } +
            DrawerFolderBlur.writes(prefs, blurred) + corners?.writes(prefs).orEmpty()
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
