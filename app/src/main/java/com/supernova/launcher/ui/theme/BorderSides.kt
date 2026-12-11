package com.supernova.launcher.ui.theme

// Nebula: which sides of the dock its border runs along. A side takes its
// corners' curves with it, so Top on a rounded dock follows the top corners
// down to where they meet the ends.
enum class BorderSides(val top: Boolean, val bottom: Boolean, val left: Boolean, val right: Boolean) {
    ALL(true, true, true, true),
    TOP(true, false, false, false),
    BOTTOM(false, true, false, false),
    TOP_BOTTOM(true, true, false, false),
    LEFT_RIGHT(false, false, true, true);

    companion object {
        // A stored name, leniently: unknown or none is all of them.
        fun of(name: String?): BorderSides = entries.firstOrNull { it.name == name } ?: ALL
    }
}
