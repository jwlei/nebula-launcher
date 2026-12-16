package com.supernova.launcher.ui

import com.supernova.launcher.data.SettingEnumSerializer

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
    MOST_USED,
    RECENTLY_USED,

    // Nebula: each tab in the order its apps were dragged into
    // (DrawerExtras.orders), by name until one is.
    CUSTOM;

    // Only the name orders have letters to scroll by.
    val byName: Boolean get() = this == ALPHA || this == ALPHA_REVERSE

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

// The Tab type for the drawer's group tabs.
@kotlinx.serialization.Serializable(with = DrawerTabStyle.Names::class)
enum class DrawerTabStyle {
    CLASSIC,
    BUBBLE;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerTabStyle>("DrawerTabStyle", entries, CLASSIC)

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

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerIndexButton>("DrawerIndexButton", entries, OFF)
}

// Nebula: which the drawer has: the search field, the Search by index
// button, or both (DrawerSearchRow).
@kotlinx.serialization.Serializable(with = DrawerSearchShow.Names::class)
enum class DrawerSearchShow(val field: Boolean, val index: Boolean) {
    BAR(field = true, index = false),
    INDEX(field = false, index = true),
    BOTH(field = true, index = true);

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerSearchShow>("DrawerSearchShow", entries, BAR)
}

// Nebula: how Search by index draws its letter tiles: a faint fill, an
// outline, or the letter alone.
@kotlinx.serialization.Serializable(with = IndexTileStyle.Names::class)
enum class IndexTileStyle {
    FILLED,
    OUTLINED,
    PLAIN;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<IndexTileStyle>("IndexTileStyle", entries, FILLED)
}

// Nebula: where a letter's apps start in Search by index's panel, when that
// keeps its size and they don't fill it.
@kotlinx.serialization.Serializable(with = IndexFill.Names::class)
enum class IndexFill {
    TOP,
    CENTER,
    BOTTOM;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<IndexFill>("IndexFill", entries, TOP)
}

// Nebula: the letter tiles' outline.
@kotlinx.serialization.Serializable(with = IndexTileShape.Names::class)
enum class IndexTileShape {
    ROUNDED,
    CIRCLE,
    SQUARE;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<IndexTileShape>("IndexTileShape", entries, ROUNDED)
}

// Nebula: what pulling past the end of the drawer's list opens: search to
// type in, or Search by index.
@kotlinx.serialization.Serializable(with = DrawerPullSearch.Names::class)
enum class DrawerPullSearch {
    OFF,
    TYPE,
    INDEX;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerPullSearch>("DrawerPullSearch", entries, OFF)
}

// Nebula: what the drawer's fast scroller is: the scrollbar, or a column of
// letters to touch and slide along (AlphabetScrollerView).
@kotlinx.serialization.Serializable(with = DrawerScrollStyle.Names::class)
enum class DrawerScrollStyle {
    SCROLLBAR,
    ALPHABET;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerScrollStyle>("DrawerScrollStyle", entries, SCROLLBAR)
}

// Nebula: the side of the drawer list the fast scroller runs down.
@kotlinx.serialization.Serializable(with = DrawerScrollSide.Names::class)
enum class DrawerScrollSide {
    RIGHT,
    LEFT;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerScrollSide>("DrawerScrollSide", entries, RIGHT)
}
