package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula: a preset (ColorPreset) as settings: its theme file worn over a
// reset (ColorReset.toPlain), so every colour, opacity and blur set by hand
// goes and what the file leaves out is Nebula's own. Each part of it can be
// changed on the Theme page afterwards. Light or dark mode, the grid, sizes
// and spacing stay the user's (ThemeFiles.writes).
object ColorPresets {

    private val plain = LauncherPrefs()

    // Each preset as a fresh install wears it, worked out once: what Default
    // means under it (ThemeDefaults), what it does to the icons (PresetStep).
    private val onPlain: Map<ColorPreset, LauncherPrefs> by lazy {
        ColorPreset.entries.associateWith { LauncherPreferences.applied(plain, writes(plain, it)) }
    }

    fun onPlain(preset: ColorPreset): LauncherPrefs = onPlain.getValue(preset)

    // corners: whether its corners come with it (the docks', the search
    // bars'). Not for Reset all colors, which leaves every corner as it is.
    fun writes(prefs: LauncherPrefs, preset: ColorPreset, corners: Boolean = true): List<PrefWrite<*>> {
        val reset = ColorReset.toPlain(prefs)
        val under = LauncherPreferences.applied(prefs, reset)
        val theme = preset.theme
        val own = if (theme == null) {
            PlainLook.writes(under, corners)
        } else {
            val folder = StyleConfig.decode(prefs.styleConfig).styleFor(SurfaceId.FOLDER).cornerRadii
            val styles = FolderCorners.carried(theme.style.copy(preset = preset.name), folder, corners)
            val worn = theme.copy(style = styles)
            ThemeFiles.writes(under, if (corners) worn else worn.copy(corners = null))
        }
        val set = own.map { it.spec }.toSet()
        // One that resets part of a setting (PartWrite) is still wanted: what
        // the preset writes there is another part.
        return reset.filterNot { it.spec in set && it !is PartWrite } + own
    }

    // The preset the surfaces wear; null once any of them was changed. The
    // accent can be another: picking one is not leaving the preset.
    fun of(prefs: LauncherPrefs): ColorPreset? = of(StyleConfig.decode(prefs.styleConfig))

    fun of(config: StyleConfig): ColorPreset? {
        val worn = config.compared()
        return ColorPreset.entries.firstOrNull { preset ->
            val theme = preset.theme
            if (theme == null) PlainLook.isWorn(config) else theme.style.compared() == worn
        }
    }

    // A preset to the letter, its accent too: nothing to lose by another. The
    // whole look is compared, as a saved theme holds it, so a label, badge or
    // glass colour set by hand counts too.
    fun isUntouched(prefs: LauncherPrefs): Boolean {
        val worn = of(prefs) ?: return false
        val again = LauncherPreferences.applied(prefs, writes(prefs, worn))
        // Not by the preset's name: one picked before the name was kept is
        // the same look.
        val look = { of: LauncherPrefs -> ThemeFiles.of(of, "").let { it.copy(style = it.style.copy(preset = null)) } }
        return ThemeFiles.sameLook(look(prefs), look(again))
    }

    // Two looks' styles as they are told apart: not by an accent, the
    // spacing or a folder's corners, which are no look, or the name of the
    // preset they came from. Nebula: nor by the surfaces' shadows, which a
    // preset leaves as they are (ThemeFiles.writes).
    private fun StyleConfig.compared(): StyleConfig =
        FolderCorners.without(withoutAccents()).copy(preset = null, spacing = emptyMap(), shadows = emptyMap())

    // The config once the launcher's accent or palette is picked over a
    // preset: the preset stays, and gives up the accent it brought.
    fun recolored(config: StyleConfig): StyleConfig = config.withoutAccents()

    // Nebula: what picking the launcher's accent does to the styles: recolored
    // over a preset, so the accent shows on its surfaces too and not in the
    // dialogs alone. Nothing with no preset worn, or its accents already gone.
    fun accentPicked(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val config = StyleConfig.decode(prefs.styleConfig)
        if (ActingPreset.of(config)?.theme == null) return emptyList()
        val next = recolored(config)
        return if (next == config) emptyList() else listOf(PrefWrite(Pref.styleConfig, next.encode()))
    }

    private fun SurfaceStyle.withoutAccent() =
        copy(accent = ColorSpec(), accentAlpha = null, night = night?.copy(accent = ColorSpec(), accentAlpha = null))
            // Two modes that only differed by it are one again.
            .let { style -> if (style.inMode(true) == style.inMode(false)) style.copy(night = null) else style }

    // Its general styles, the drawer and Settings a preset sets, without
    // the accents: Settings' own would keep its switches and sliders on the
    // preset's colour.
    private fun StyleConfig.withoutAccents(): StyleConfig = copy(
        general = general.mapValues { (_, style) -> style.withoutAccent() },
        surfaces = surfaces.mapValues { (id, style) ->
            val recolors = (id == SurfaceId.DRAWER && isOwn(id)) || id == SurfaceId.SETTINGS
            if (recolors) style.withoutAccent() else style
        }
    )
}
