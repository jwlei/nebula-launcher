package com.jwlei.nebula.ui.settings

// Nebula: the stretch of the home screen a spacing bar sets. Its page's
// preview shows its edges as dotted lines while the bar moves (MeasureMark),
// so nobody has to know what the bar's name means.
enum class Measure {
    // The room at both sides of the grid.
    GRID_SIDES,

    // From the status bar, or a search bar under it, down to the grid.
    GRID_TOP,

    // From the grid's last row down to the dock, or to a search bar over it.
    GRID_BOTTOM,

    // Between the dock and the search bar, whichever is on top.
    DOCK_TO_BAR,

    // From the lower of the dock and the search bar down to the navigation bar.
    BOTTOM_EDGE,

    // From the status bar down to a search bar at the top.
    BAR_TOP,

    // A search bar's or a dock's own width and height, on its page.
    BAR_WIDTH,
    BAR_HEIGHT,

    // The room round the app drawer's apps: at both sides, over them and under
    // them.
    DRAWER_SIDES,
    DRAWER_TOP,
    DRAWER_BOTTOM,

    // Outside the drawer's tab bar, and under its dock.
    DRAWER_TABS,
    DRAWER_DOCK,

    // From the end of the screen the drawer's search bar is at to the bar.
    DRAWER_BAR
}
