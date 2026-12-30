package com.jwlei.nebula.ui

import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.LastRead
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PaneGlass
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.search.CustomSearchChip
import com.jwlei.nebula.search.ReadableChips
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Where the desktop search bar sits. PERSISTENT is the bottom bar that stays
// when the dock is off; TOP is pinned under the status bar on every page.
// Nebula: WIDGET is the bar on a home screen page as a piece, moved and
// resized as a widget is (BarPiece, BarPieceSync). There is one search bar:
// placed freely it is on that page alone, never beside a fixed one or a
// second piece. DOCK_BELOW, which was Bottom but for leaving with the dock,
// is still read and drawn as it was; Settings no longer lists it (OFFERED)
// and shows it as Bottom, PERSISTENT (offered).
enum class SearchBarPlacement {
    NONE, DOCK_ABOVE, DOCK_BELOW, PERSISTENT, TOP, WIDGET;

    // Under a shown dock, between it and the screen's foot: the dock can't
    // then run behind the navigation bar or edge to edge (LauncherActivity).
    val underDock: Boolean get() = this == DOCK_BELOW || this == PERSISTENT

    // The choice Settings shows for it.
    val offered: SearchBarPlacement get() = if (this == DOCK_BELOW) PERSISTENT else this

    companion object {
        val OFFERED = listOf(TOP, DOCK_ABOVE, PERSISTENT, WIDGET)

        fun fromName(name: String): SearchBarPlacement =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE

        // Nebula: where the home screen puts the bar: a launcher mode has
        // its own search, or room for a widget (LauncherActivity, and the
        // previews of a look, PresetSampleView).
        fun onHome(prefs: LauncherPrefs, bar: DesktopSearchBarConfig): SearchBarPlacement =
            if (HomeScreens.mode(prefs) == LauncherMode.GRID) {
                fromName(bar.placement)
            } else {
                NONE
            }
    }
}

// The buttons at a search bar's right end (SearchBarButtons), on the home
// bar in the order its config's chips list names them and in the drawer
// field in drawerActionButtons order. An App drawer chip was removed; a
// config still naming it decodes without it.
enum class SearchBarChip {
    VOICE, ASSISTANT, DATE, PLAY_STORE, SETTINGS, LENS;

    companion object {
        fun fromName(name: String): SearchBarChip? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

@Serializable
data class DesktopSearchBarConfig(
    // SearchBarPlacement name; tolerated free-form, unknown decodes as NONE.
    val placement: String = "NONE",
    // Nebula: where it stood before it was turned off (SearchBarSwitch).
    val lastPlacement: String = "",
    // Nebula: the fixed place it had before it was placed freely (WIDGET),
    // for the way back (SearchBarSwitch.fixedPlace).
    val fixedPlacement: String = "",
    // Pill corner radius in dp (0..28; 28 on the 56dp bar = full pill).
    val radius: Int = 28,
    // Background opacity 0..1.
    val alpha: Float = 1f,
    // Outline-only rendering: transparent fill, text-colored stroke.
    val wireframe: Boolean = false,
    val shadow: Boolean = false,
    // SearchBarChip names; unknown entries are ignored.
    val chips: List<String> = emptyList(),
    // The left icon used to be a choice; it is always the magnifier now.
    // This and logoMonochrome stay so older configs and backups decode.
    val logo: String = "SEARCH",
    val logoMonochrome: Boolean = true,
    // The "Search" text beside the magnifier. The fresh bar has none.
    val hint: Boolean = true,
    // IconGlass name: the pill as glass, OFF or CLEAR with glassFrost and
    // glassTint beside it (an old FROSTED or SMOKED reads as those two). It
    // takes the place of wireframe and shadow.
    val glass: String = "OFF",
    // How frosted, 0 (clear) to 100 (frosted).
    val glassFrost: Int = 0,
    // The colour over the glass as ARGB hex, its opacity in it; "" = none.
    val glassTint: String = "",
    // Nebula: its distance in dp from the dock under it and from the status
    // bar (TOP); null is where it always stood (SearchBarGap).
    val dockGap: Int? = null,
    val topGap: Int? = null,
    // Nebula: how tall it is in dp; null is the 56 it always was (SearchBarHeight).
    val height: Int? = null,
    // Nebula: its distance in dp from the navigation bar while it is the
    // lowest thing on the home screen; null is where it always stood.
    val bottomGap: Int? = null,
    // Nebula: its distance in dp from the dock over it, apart from dockGap:
    // a gap picked with the bar on top is not brought under the dock.
    val dockGapUnder: Int? = null
) {
    // Its Glass setting, as PaneGlass reads and edits it.
    val glassStored: PaneGlass.Stored get() = PaneGlass.Stored(IconGlass.fromName(glass), glassFrost, glassTint)

    // The pill's glass, or null while it is off.
    val pane: PaneGlass? get() = PaneGlass.of(glassStored)

    fun withGlass(stored: PaneGlass.Stored) =
        copy(glass = stored.style.name, glassFrost = stored.frost, glassTint = stored.tint)

    // These field defaults are what a config that leaves a field out has
    // always meant, so a bar set up before a field existed keeps its look. A
    // fresh install starts on FRESH instead.
    companion object {
        // Half the bar's height: rounder than this is the same pill.
        const val MAX_RADIUS = 28

        // The bar as a fresh install shows it: at the bottom, under the
        // dock, with a shadow, Voice search on the right and no text.
        val FRESH = DesktopSearchBarConfig(
            placement = SearchBarPlacement.PERSISTENT.name,
            shadow = true,
            chips = listOf(SearchBarChip.VOICE.name),
            hint = false
        )
    }
}

@Serializable
data class DrawerSearchBarConfig(
    // Whether the drawer's search field is shown at all. Kept alongside
    // placement for compat; HIDDEN placement and enabled=false mean the same.
    val enabled: Boolean = true,
    // DrawerBarPlacement name; "" derives from enabled (TOP or HIDDEN).
    val placement: String = "",
    // Nebula: as the home bar's.
    val lastPlacement: String = "",
    // Box corner radius in dp; null keeps the stock outlined-box radius.
    // 28 on the 56dp field is a full pill, which is the default look.
    val radius: Int? = 28,
    // Solid filled box instead of the stock outline.
    val filled: Boolean = true,
    // Formerly the start icon's choice and tint; the field always shows the
    // magnifier now. Kept so older configs and backups decode.
    val logo: String = "SEARCH",
    val logoMonochrome: Boolean = true,
    // The "Search" text in the empty field, as the home bar's hint.
    val hint: Boolean = true,
    // IconGlass name: the field as glass, as the home bar's, with its own
    // Frost and Tint. It takes the place of the filled box and the outline.
    val glass: String = "OFF",
    val glassFrost: Int = 0,
    val glassTint: String = "",
    // Nebula: the side of the field the Search by index button sits on
    // (DrawerIndexButton), or OFF for beside the tabs (DrawerSearchRow).
    val indexButton: DrawerIndexButton = DrawerIndexButton.OFF,
    // Nebula (H3): the button's one place, beside the tabs or this bar; null
    // until set, read from indexButton and drawerIndexButton (DrawerSearchRow).
    val indexPlace: IndexButtonPlace? = null,
    // Nebula: with the bar at the bottom, its results are laid out from it
    // up, the best one nearest (SearchGrowUp.inDrawer).
    val resultsUp: Boolean = false,
    // Nebula: as the home bar's.
    val height: Int? = null,
    // Nebula: its distance from the end it is at, one for each, and its side
    // margin, in dp; null keeps the room it has always had (DrawerBarRoom).
    val topGap: Int? = null,
    val bottomGap: Int? = null,
    val sideMargin: Int? = null
) {
    val glassStored: PaneGlass.Stored get() = PaneGlass.Stored(IconGlass.fromName(glass), glassFrost, glassTint)

    val pane: PaneGlass? get() = PaneGlass.of(glassStored)

    fun withGlass(stored: PaneGlass.Stored) =
        copy(glass = stored.style.name, glassFrost = stored.frost, glassTint = stored.tint)

    companion object {
        // Half the field's height: rounder than this is the same pill.
        const val MAX_RADIUS = 28
    }
}

// Where the drawer's search field sits (C7).
enum class DrawerBarPlacement {
    TOP, BOTTOM, HIDDEN,

    // Nebula: at the bottom, over the drawer's dock and a tab bar there
    // (DrawerBarOverDock); BOTTOM is under both.
    ABOVE_DOCK;

    val atBottom: Boolean get() = this == BOTTOM || this == ABOVE_DOCK

    companion object {
        fun fromConfig(config: DrawerSearchBarConfig): DrawerBarPlacement {
            entries.firstOrNull { it.name.equals(config.placement, ignoreCase = true) }?.let { return it }
            return if (config.enabled) TOP else HIDDEN
        }

        // Nebula: where the field goes, shown or not: with no dock to be
        // over, Above dock is Bottom, and is there again with the dock.
        fun of(prefs: com.jwlei.nebula.data.LauncherPrefs): DrawerBarPlacement {
            val stored = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer.place
            val noDock = stored == ABOVE_DOCK && !com.jwlei.nebula.data.DrawerExtras.of(prefs).dock.enabled
            return if (noDock) BOTTOM else stored
        }
    }
}

// Nebula: what search offers besides what upstream's switches are for.
@Serializable
data class SearchFinds(
    // QuickActionProvider.
    val actions: Boolean = true,
    // PhoneSettingsProvider.
    val phoneSettings: Boolean = true,
    // The top result's own shortcuts on its card (SearchTopHit.showsShortcuts).
    val topShortcuts: Boolean = true,
    // The top result as a card at all; off, it is a tile like the others
    // (SearchTopHit.showsCard).
    val topCard: Boolean = true
)

// The whole search-bar document behind the searchBarConfig pref. "" decodes to
// the defaults: no desktop bar, and a drawer field that is visible and drawn
// as a filled pill. Nebula: only how each bar looks and where it sits: every
// search behaves the same, by the Search page's settings, whichever bar or
// gesture starts it (SearchUnify carried the per-bar switches over).
@Serializable
data class SearchBarConfig(
    val desktop: DesktopSearchBarConfig = DesktopSearchBarConfig(),
    val drawer: DrawerSearchBarConfig = DrawerSearchBarConfig(),
    // Nebula: here as LauncherPrefs takes no more fields.
    val finds: SearchFinds = SearchFinds(),
    // Nebula: how a floating search window comes.
    val windowAnimation: SearchWindowAnimation = SearchWindowAnimation.FADE,
    // Nebula: the user's own "Search with" providers, unticked ones too, in
    // their order. Supernova keeps them in a setting of their own, which a
    // backup of its brings here (OwnProviders).
    @Serializable(with = ReadableChips::class)
    val providers: List<CustomSearchChip> = emptyList()
) {

    fun encode(): String = if (this == DEFAULT) "" else json.encodeToString(serializer(), this)

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = false
        }

        val DEFAULT = SearchBarConfig()

        // Nebula: the last one read, as StyleConfig keeps its own: the style
        // resolver, the search switches and the previews each ask per draw.
        private val last = LastRead(DEFAULT) { raw ->
            runLogged("read search bar settings") { json.decodeFromString(serializer(), raw) }.getOrDefault(DEFAULT)
        }

        fun decode(raw: String): SearchBarConfig = last.of(raw)
    }
}
