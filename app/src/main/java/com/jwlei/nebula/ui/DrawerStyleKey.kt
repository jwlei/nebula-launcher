package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs

// Every pref the drawer's style pass (DrawerController.applyStyle) reads: a
// prefs emission with the same key changes nothing there and is skipped.
// Background blur was left out, so a blur-only change waited for another
// pref (opacity) to move before the drawer took it (#628).
object DrawerStyleKey {

    // iconScale: the drawer's icon size as the controller resolves it (its
    // own, or the desktop's when it follows that).
    fun of(prefs: LauncherPrefs, iconScale: Float): List<Any?> = listOf(
        prefs.drawer.drawerStyle, prefs.drawer.drawerColumns, prefs.drawer.drawerRows,
        prefs.drawer.drawerColumnsLand, prefs.drawer.drawerRowsLand,
        prefs.drawer.drawerBgOpacity, prefs.drawer.drawerBgBlur,
        prefs.drawer.drawerFastScroller,
        prefs.colors.styleConfig, prefs.colors.paletteSource, prefs.colors.paletteSeed, prefs.icons.themedIcons,
        prefs.search.searchBarConfig, prefs.drawer.drawerTabBar, prefs.drawer.drawerTabStyle,
        prefs.drawer.drawerTabAlign, prefs.drawer.drawerScrubberColor,
        prefs.drawer.drawerActionButtons, prefs.drawer.drawerTransition,
        prefs.drawer.drawerInfiniteScroll, prefs.drawer.drawerPageEffect,
        // The scrubber's visibility and direction follow the sort.
        prefs.drawer.drawerSort,
        // The automatic column count and the page rows follow the icon size
        // (columnCount, syncPages).
        iconScale,
        prefs.drawer.drawerPaddingH, prefs.drawer.drawerPaddingV
    ) + nebulas(prefs)

    // Nebula: what the pass reads of its own beside upstream's. Not here, as
    // it is set apart from the pass on every emission or read where it is
    // used: the drawer dock, the page dots, the labels, the tabs' own look,
    // the remembered scroll and how folders open.
    private fun nebulas(prefs: LauncherPrefs): List<Any?> = listOf(
        prefs.drawer.drawerPaddingBottom, prefs.drawer.drawerTabGap,
        prefs.drawer.drawerIndexButton, prefs.drawer.drawerSearchShow,
        // Whether the Sort button is one of the search bar's (paintFieldButtons).
        prefs.drawer.drawerSortButtons, DrawerExtras.of(prefs).sortSide,
        prefs.drawer.drawerScrollStyle, prefs.drawer.drawerScrollSide, prefs.drawer.drawerAlphabetColor,
        prefs.drawer.drawerAlphabetHeight, prefs.drawer.drawerAlphabetAutoHide, prefs.drawer.drawerAlphabetHaptic,
        prefs.drawer.drawerAlphabetBubble, prefs.drawer.drawerAlphabetWidth,
        // The list's headings, whose size its rows' heights are kept for, and
        // the line under each letter's first rows.
        DrawerLetters.of(prefs),
        // The other tabs' sort, letters and scrollbar.
        DrawerExtras.of(prefs).tabOrder,
        // Which the drawer's effect follows until it has its own.
        prefs.home.scrollEffect,
        // Turns the effect between tabs off with the rest (Animations.pageEffects).
        prefs.screen.disableAnimations,
        DrawerExtras.of(prefs).drawerScreenCorners,
        // Which Loop drawer pages gives way to (syncPages).
        DrawerPageTabs.on(prefs),
        DrawerGrow.of(prefs),
        DrawerExtras.of(prefs).tabFit,
        // Above dock is Bottom without a dock (DrawerBarPlacement.of).
        DrawerSearchRow.fieldPlacement(prefs)
    )
}
