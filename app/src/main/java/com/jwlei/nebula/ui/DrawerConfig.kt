package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import com.jwlei.nebula.data.withSearch

@kotlinx.serialization.Serializable(with = DrawerStyle.Names::class)
enum class DrawerStyle {
    VERTICAL_GRID,
    PAGED_GRID,
    VERTICAL_LIST;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerStyle>("DrawerStyle", entries, VERTICAL_GRID)

    companion object {
        fun fromName(name: String): DrawerStyle = Names.parse(name)
    }
}

@kotlinx.serialization.Serializable(with = DrawerSort.Names::class)
enum class DrawerSort {
    ALPHA,
    ALPHA_REVERSE,
    INSTALL_DATE,

    // Nebula: by the last install or update (#56).
    LAST_UPDATED,
    MOST_USED,
    RECENTLY_USED,

    // Nebula: each tab in the order its apps were dragged into
    // (DrawerExtras.orders), by name until one is.
    CUSTOM;

    // Only the name orders have letters to scroll by.
    val byName: Boolean get() = this == ALPHA || this == ALPHA_REVERSE

    // Nebula: by use or date, where only so many can go first (LetterGroups).
    val ranks: Boolean get() = !byName && this != CUSTOM

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerSort>("DrawerSort", entries, ALPHA)

    companion object {
        fun fromName(name: String): DrawerSort = Names.parse(name)
    }
}

// Where the drawer's group tab bar renders. NONE hides it entirely, which
// makes group tabs unreachable - the drawer then always shows the All list.
@kotlinx.serialization.Serializable(with = DrawerTabBar.Names::class)
enum class DrawerTabBar {
    TOP,
    BOTTOM,
    NONE;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerTabBar>("DrawerTabBar", entries, TOP)

    companion object {
        fun fromName(name: String): DrawerTabBar = Names.parse(name)
    }
}

// What marks the selected one of the drawer's group tabs (Tab indicator).
@kotlinx.serialization.Serializable(with = DrawerTabStyle.Names::class)
enum class DrawerTabStyle {
    // A line under the label, as long as it. Called Line below in the settings;
    // its name in the store is the one it had as Classic.
    CLASSIC,

    // Nebula: the same line at the top of the bar.
    LINE_ABOVE,
    BUBBLE,

    // Nebula: the bubble's edge alone.
    OUTLINE,

    // Nebula: a dot under the label (TabDot).
    DOT,

    // Nebula: nothing round the label, which is itself in the accent.
    TEXT;

    // Its name in the store and in a backup, read back leniently.
    // LINE was a second, short line, which the dot took the place of.
    object Names : SettingEnumSerializer<DrawerTabStyle>(
        "DrawerTabStyle", entries, CLASSIC, aliases = mapOf("LINE" to CLASSIC)
    )

    companion object {
        fun fromName(name: String): DrawerTabStyle = Names.parse(name)
    }
}

// What each drawer tab shows: its name, its icon, or the icon before the name.
@kotlinx.serialization.Serializable(with = DrawerTabContent.Names::class)
enum class DrawerTabContent {
    LABEL,
    ICON,
    LABEL_AND_ICON;

    val showsIcon: Boolean get() = this != LABEL
    val showsLabel: Boolean get() = this != ICON

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerTabContent>("DrawerTabContent", entries, LABEL)
}

// Where the drawer's tabs sit in their row while they don't fill it.
@kotlinx.serialization.Serializable(with = DrawerTabAlign.Names::class)
enum class DrawerTabAlign {
    START,
    CENTER;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerTabAlign>("DrawerTabAlign", entries, START)
}

// Nebula: what the drawer's tab bar does with tabs it has no room for
// (DrawerExtras.tabFit): it scrolls sideways, or goes on in more rows
// (DrawerTabs).
@kotlinx.serialization.Serializable(with = DrawerTabFit.Names::class)
enum class DrawerTabFit {
    SWIPE,
    ROWS;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerTabFit>("DrawerTabFit", entries, SWIPE)
}

// Nebula: which side of the drawer's tab bar the Search by index button sits
// on (it shows while drawerSearchShow has it); OFF, never set, reads as END.
// In the search bar's config, the side of that, OFF for not beside it
// (DrawerSearchRow).
@kotlinx.serialization.Serializable(with = DrawerIndexButton.Names::class)
enum class DrawerIndexButton {
    OFF,
    START,
    END;

    // The side it takes beside the tabs.
    val side: DrawerIndexButton get() = if (this == START) START else END

    object Names : SettingEnumSerializer<DrawerIndexButton>("DrawerIndexButton", entries, OFF)
}

// Nebula (H3): where the Search by index button sits, as one value: beside
// the tab bar or beside the drawer's search bar, on its left or right
// (IndexButtonPlace.of), or inside that at its right end (IndexInBar). A
// bar's place falls back to the tab bar's same side while the search bar is
// off. In the order Button placement lists them, the Sort button's too
// (DrawerSortSide).
@kotlinx.serialization.Serializable(with = IndexButtonPlace.Names::class)
enum class IndexButtonPlace(val bar: Boolean, val side: DrawerIndexButton) {
    TABS_START(bar = false, side = DrawerIndexButton.START),
    TABS_END(bar = false, side = DrawerIndexButton.END),
    BAR_START(bar = true, side = DrawerIndexButton.START),
    BAR_BESIDE_END(bar = true, side = DrawerIndexButton.END),
    BAR_END(bar = true, side = DrawerIndexButton.END);

    object Names : SettingEnumSerializer<IndexButtonPlace>("IndexButtonPlace", entries, TABS_END)

    companion object {
        // Nebula (H3): the button's one place. Until it is set, read from the
        // two values it replaced: the search bar's side (indexButton), else the
        // tab bar's (drawerIndexButton), so a drawer set up before draws as it did.
        fun of(prefs: LauncherPrefs): IndexButtonPlace {
            val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer
            return bar.indexPlace ?: when (bar.indexButton) {
                DrawerIndexButton.START -> BAR_START
                DrawerIndexButton.END -> BAR_END
                DrawerIndexButton.OFF ->
                    if (prefs.drawer.drawerIndexButton == DrawerIndexButton.START) TABS_START
                    else TABS_END
            }
        }

        fun with(prefs: LauncherPrefs, place: IndexButtonPlace): LauncherPrefs {
            val bars = SearchBarConfig.decode(prefs.search.searchBarConfig)
            return prefs.withSearch {
                copy(searchBarConfig = bars.copy(drawer = bars.drawer.copy(indexPlace = place)).encode())
            }
        }
    }
}

// Nebula: which the drawer has: the search field, the Search by index
// button, or both (DrawerSearchRow).
@kotlinx.serialization.Serializable(with = DrawerSearchShow.Names::class)
enum class DrawerSearchShow(val field: Boolean, val index: Boolean) {
    BAR(field = true, index = false),
    INDEX(field = false, index = true),
    BOTH(field = true, index = true);

    object Names : SettingEnumSerializer<DrawerSearchShow>("DrawerSearchShow", entries, BAR)
}

// Nebula: how Search by index draws its letter tiles: a faint fill, an
// outline, or the letter alone.
@kotlinx.serialization.Serializable(with = IndexTileStyle.Names::class)
enum class IndexTileStyle {
    FILLED,
    OUTLINED,
    PLAIN;

    object Names : SettingEnumSerializer<IndexTileStyle>("IndexTileStyle", entries, FILLED)
}

// Nebula: where a letter's apps start in Search by index's panel, when that
// keeps its size and they don't fill it.
@kotlinx.serialization.Serializable(with = IndexFill.Names::class)
enum class IndexFill {
    TOP,
    CENTER,
    BOTTOM;

    object Names : SettingEnumSerializer<IndexFill>("IndexFill", entries, TOP)
}

// Nebula: the letter tiles' outline.
@kotlinx.serialization.Serializable(with = IndexTileShape.Names::class)
enum class IndexTileShape {
    ROUNDED,
    CIRCLE,
    SQUARE;

    object Names : SettingEnumSerializer<IndexTileShape>("IndexTileShape", entries, ROUNDED)
}

// Nebula: what pulling past the end of the drawer's list opens: search to
// type in, or Search by index.
@kotlinx.serialization.Serializable(with = DrawerPullSearch.Names::class)
enum class DrawerPullSearch {
    OFF,
    TYPE,
    INDEX;

    object Names : SettingEnumSerializer<DrawerPullSearch>("DrawerPullSearch", entries, OFF)
}

// Nebula: what the drawer's fast scroller is: the scrollbar, or a column of
// letters to touch and slide along (AlphabetScrollerView).
@kotlinx.serialization.Serializable(with = DrawerScrollStyle.Names::class)
enum class DrawerScrollStyle {
    SCROLLBAR,
    ALPHABET;

    object Names : SettingEnumSerializer<DrawerScrollStyle>("DrawerScrollStyle", entries, SCROLLBAR)
}

// Nebula: the side of the drawer list the fast scroller runs down.
@kotlinx.serialization.Serializable(with = DrawerScrollSide.Names::class)
enum class DrawerScrollSide {
    RIGHT,
    LEFT;

    // Nebula: the screen's own side, whichever way the text runs: at the
    // layout's start (left to right) or its end (right to left) for LEFT.
    fun atStart(rtl: Boolean): Boolean = (this == LEFT) != rtl

    object Names : SettingEnumSerializer<DrawerScrollSide>("DrawerScrollSide", entries, RIGHT)
}
