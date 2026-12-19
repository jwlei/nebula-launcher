package com.supernova.launcher.widget

// Nebula: where a widget look's background colour, and a Clock's text
// colour, come from: its own picked ones, the Widgets look of the theme
// (the WIDGETS surface), or Material's tones of the system's colours or of
// the wallpaper's, whatever the theme itself is made from. As the Theme
// page's Colors from, per widget.
enum class LookSource {
    OWN, THEME, SYSTEM, WALLPAPER;

    companion object {
        // By its stored name; null for none or one this build doesn't know.
        fun of(name: String?): LookSource? = entries.firstOrNull { it.name == name }
    }
}
