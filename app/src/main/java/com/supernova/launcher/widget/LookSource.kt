package com.supernova.launcher.widget

// Nebula: where a widget look's background colour, and a Clock's text
// colour, come from: its own picked ones, the Widgets look of the theme
// (the WIDGETS surface), or Material's tones of the system's colours or of
// the wallpaper's, whatever the theme itself is made from. As the Theme
// page's Colors from, per widget. FOLDER, for a Folder widget only, is the
// whole style of the open folder's card (FolderCard), not its colours alone.
enum class LookSource {
    OWN, THEME, SYSTEM, WALLPAPER, FOLDER;

    // Whether a border comes with its colours (WidgetBorder): the Widgets
    // look's, or the folder card's.
    val bordered: Boolean get() = this == THEME || this == FOLDER

    companion object {
        // By its stored name; null for none or one this build doesn't know.
        fun of(name: String?): LookSource? = entries.firstOrNull { it.name == name }
    }
}
