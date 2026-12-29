package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withFolders

// Nebula: the colours picked while Material You is on (MaterialSurfaces),
// which win over it on the surface they were picked for, one colour at a
// time: a folder with its own background keeps Material's accent. They are
// kept apart from the surfaces' own styles (StyleConfig.over), so switching
// Material You on still takes over what was picked before it, and switching
// it off still brings that back. A kind's are worn by each of its surfaces
// that has no style of its own; one that has, wears its own.
object MaterialOverrides {

    // The style a surface is drawn with, as its style sets it: with Material
    // You on, its colours are only those picked over it, the rest blank.
    // Nebula: a border colour set on a following surface (OwnBorder) stays
    // over it, as the rest of that border does.
    fun worn(config: StyleConfig, id: SurfaceId): SurfaceStyle {
        val style = config.effective(id)
        if (!applies(config, id)) return style
        val tinted = tinted(style, picked(config, id))
        return config.ownBorderColor(id)?.let { OwnBorder(color = it).over(tinted) } ?: tinted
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

    // A kind's general style as its sheet edits it, and put back, the same
    // way: with Material You on, its colours are those picked over it.
    fun editedGeneral(config: StyleConfig, group: SurfaceGroup): SurfaceStyle {
        val style = config.generalFor(group)
        return if (config.material) tinted(style, config.generalOver[group] ?: BLANK) else style
    }

    fun withEditedGeneral(config: StyleConfig, group: SurfaceGroup, style: SurfaceStyle): StyleConfig {
        if (!config.material) return config.withGeneral(group, style)
        val colors = tinted(BLANK, style)
        val over = if (colors.isEmpty()) config.generalOver - group else config.generalOver + (group to colors)
        return config.withGeneral(group, tinted(style, config.generalFor(group))).copy(generalOver = over)
    }

    // Whether the surface wears a colour of its own over Material You, in
    // this mode (ModeColors).
    fun has(config: StyleConfig, id: SurfaceId, night: Boolean): Boolean =
        applies(config, id) && !picked(config, id).inMode(night).isEmpty()

    // A folder icon's colour, as picked: over Material You while that is on.
    // Empty is none.
    fun folderIcon(prefs: LauncherPrefs): String {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        return if (config.material) config.folderIconOver.orEmpty() else prefs.folders.folderPlateColor
    }

    fun withFolderIcon(prefs: LauncherPrefs, color: String): LauncherPrefs {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        if (!config.material) return prefs.withFolders { copy(folderPlateColor = color) }
        return prefs.withColors { copy(styleConfig = config.copy(folderIconOver = color.ifEmpty { null }).encode()) }
    }

    // Material You colours the surface: not the home screen nor Settings.
    private fun applies(config: StyleConfig, id: SurfaceId): Boolean =
        config.material && SurfaceGroup.of(id.follows ?: id) != null

    // Its own, those of the surface it follows, or its kind's.
    private fun picked(config: StyleConfig, id: SurfaceId): SurfaceStyle = when {
        config.shownAs(id) != null -> picked(config, requireNotNull(config.shownAs(id)))
        config.isOwn(id) -> config.over[id]
        id.follows != null -> picked(config, id.follows)
        else -> SurfaceGroup.of(id)?.let(config.generalOver::get)
    } ?: BLANK

}

// Whether a folder's icon has a colour of its own, the window's or one
// picked for it: the icons' glass gives way to it.
internal fun folderIconColored(prefs: LauncherPrefs): Boolean =
    MaterialSurfaces.folderIconMatches(prefs) || MaterialOverrides.folderIcon(prefs).isNotEmpty()

// style with the colours of another, and nothing else of it.
private fun tinted(style: SurfaceStyle, from: SurfaceStyle): SurfaceStyle =
    style.wearing(from.colors()).copy(night = from.night)

private val BLANK = SurfaceStyle()
