package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs

// Nebula: the colours picked while Material You is on (MaterialSurfaces),
// which win over it on the surface they were picked for, one colour at a
// time: a folder with its own background keeps Material's accent. They are
// kept apart from the surfaces' own styles (StyleConfig.over), so switching
// Material You on still takes over what was picked before it, and switching
// it off still brings that back. Only a surface with a style of its own has
// any; a kind's general style is what Material You stands in for.
object MaterialOverrides {

    // The style a surface is drawn with, as its style sets it: with Material
    // You on, its colours are only those picked over it, the rest blank.
    fun worn(config: StyleConfig, id: SurfaceId): SurfaceStyle {
        val style = config.effective(id)
        return if (applies(config, id)) tinted(style, picked(config, id)) else style
    }

    // The surface's own style as its page edits it, and put back.
    fun edited(config: StyleConfig, id: SurfaceId): SurfaceStyle {
        val style = config.styleFor(id)
        return if (applies(config, id)) tinted(style, config.over[id] ?: BLANK) else style
    }

    fun withEdited(config: StyleConfig, id: SurfaceId, style: SurfaceStyle): StyleConfig {
        if (!applies(config, id)) return config.with(id, style)
        val colors = tinted(BLANK, style)
        val over = if (colors.isEmpty()) config.over - id else config.over + (id to colors)
        return config.with(id, tinted(style, config.styleFor(id))).copy(over = over)
    }

    // Whether the surface wears a colour of its own over Material You, in
    // this mode (ModeColors).
    fun has(config: StyleConfig, id: SurfaceId, night: Boolean): Boolean =
        applies(config, id) && !picked(config, id).inMode(night).isEmpty()

    // A folder icon's colour, as picked: over Material You while that is on.
    // Empty is none.
    fun folderIcon(prefs: LauncherPrefs): String {
        val config = StyleConfig.decode(prefs.styleConfig)
        return if (config.material) config.folderIconOver.orEmpty() else prefs.folderPlateColor
    }

    fun withFolderIcon(prefs: LauncherPrefs, color: String): LauncherPrefs {
        val config = StyleConfig.decode(prefs.styleConfig)
        if (!config.material) return prefs.copy(folderPlateColor = color)
        return prefs.copy(styleConfig = config.copy(folderIconOver = color.ifEmpty { null }).encode())
    }

    // Material You colours the surface: not the home screen nor Settings.
    private fun applies(config: StyleConfig, id: SurfaceId): Boolean =
        config.material && SurfaceGroup.of(id.follows ?: id) != null

    // Its own, or those of the surface it follows.
    private fun picked(config: StyleConfig, id: SurfaceId): SurfaceStyle = when {
        config.isOwn(id) -> config.over[id]
        id.follows != null -> picked(config, id.follows)
        else -> null
    } ?: BLANK

    // style with the colours of another, and nothing else of it.
    private fun tinted(style: SurfaceStyle, colors: SurfaceStyle): SurfaceStyle = style.copy(
        surface = colors.surface, text = colors.text, accent = colors.accent,
        textAlpha = colors.textAlpha, accentAlpha = colors.accentAlpha, borderColor = colors.borderColor,
        night = colors.night
    )

    private val BLANK = SurfaceStyle()
}
