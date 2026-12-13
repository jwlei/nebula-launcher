package com.supernova.launcher.ui.theme

// Nebula: how a surface ends: with a line round it, or by fading away, its
// blur and its colour together, until only the wallpaper is left (EdgeFade).
enum class BorderType {
    LINE,
    FADE;

    companion object {
        // A stored name, leniently: unknown or none is a line.
        fun of(name: String?): BorderType = entries.firstOrNull { it.name == name } ?: LINE
    }
}
