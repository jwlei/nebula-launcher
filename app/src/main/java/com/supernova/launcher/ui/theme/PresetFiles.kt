package com.supernova.launcher.ui.theme

// Nebula: the presets' looks, as theme files bundled in the app, one per
// preset (src/main/resources/presets/<name>.json): saved on a phone through
// My themes and dropped in, so a look is curated without code. Java
// resources rather than assets, so they are read without a Context, in the
// unit tests too (PresetFilesTest reads every one).
internal object PresetFiles {

    fun read(name: String): ThemeFile {
        val raw = PresetFiles::class.java.getResourceAsStream("/presets/$name.json")
            ?.use { it.reader().readText() }
        return checkNotNull(raw?.let(ThemeFiles::decode)) { "Preset file $name is missing or not a theme" }
    }
}
