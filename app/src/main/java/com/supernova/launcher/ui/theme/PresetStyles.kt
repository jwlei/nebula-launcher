package com.supernova.launcher.ui.theme

// Nebula: a preset's look (ColorPreset.Look) as the style config holds it,
// for ColorPresets: a general style for each kind of surface, and the
// drawer's own where it differs from the dock.
internal object PresetStyles {

    fun styled(config: StyleConfig, preset: ColorPreset): StyleConfig {
        val look = preset.look ?: return bare(config)
        val panel = style(look, look.opacity.dock) { it.panel }
        // What is read on a dock this thin is read on the wallpaper, and the
        // drawer, a page of names, takes the windows' colour over its tint.
        val thin = look.opacity.dock < INK_MIN_ALPHA
        val dock = if (thin) panel.withoutInk() else panel
        val page = if (thin) style(look, look.opacity.drawer) { it.window } else panel
        val drawer = page.copy(alpha = look.opacity.drawer, blur = null, borderWidth = null).withoutLine()
        val apart = look.line > 0 || look.opacity.drawer != look.opacity.dock
        return config.copy(
            surfaces = if (apart) config.surfaces + (SurfaceId.DRAWER to drawer) else config.surfaces,
            general = mapOf(
                SurfaceGroup.PANELS to dock,
                SurfaceGroup.WINDOWS to style(look, look.opacity.window) { it.window },
                SurfaceGroup.BARS to style(look, look.opacity.bar) { it.bar }
            ),
            own = if (apart) setOf(SurfaceId.DRAWER) else emptySet(),
            material = look.material,
            over = emptyMap(),
            folderIconOver = null,
            preset = preset.name
        )
    }

    private fun style(
        look: ColorPreset.Look,
        alpha: Float,
        surface: (ColorPreset.Mode) -> ColorSpec
    ): SurfaceStyle {
        fun colors(mode: ColorPreset.Mode?): ModeColors {
            if (mode == null) return ModeColors()
            return ModeColors(surface(mode), mode.ink, mode.accent, borderColor = mode.line)
        }
        val shape = SurfaceStyle(alpha = alpha, blur = look.blur, borderWidth = look.line.takeIf { it > 0 })
        val day = colors(look.day)
        val night = look.night?.let(::colors) ?: day
        return shape.editedIn(night = false, shape.inColors(day)).editedIn(night = true, shape.inColors(night))
    }

    private fun SurfaceStyle.inColors(colors: ModeColors) =
        copy(surface = colors.surface, text = colors.text, accent = colors.accent, borderColor = colors.borderColor)

    private fun SurfaceStyle.withoutInk() = copy(text = ColorSpec(), night = night?.copy(text = ColorSpec()))

    private fun SurfaceStyle.withoutLine() = copy(borderColor = null, night = night?.copy(borderColor = null))

    // No general style, and no surface with one of its own, but for the
    // folder's corners and the first run's tinted bars, which are no theme.
    private fun bare(config: StyleConfig): StyleConfig {
        val kept = config.surfaces.mapNotNull { (id, style) ->
            when {
                !isThemed(id) || style in ThemedColors.TINTED_BARS -> id to style
                style.cornerRadii != null -> id to SurfaceStyle(cornerRadii = style.cornerRadii)
                else -> null
            }
        }
        return config.copy(
            surfaces = kept.toMap(), general = emptyMap(), own = null,
            material = false, over = emptyMap(), folderIconOver = null, preset = null
        )
    }

    fun isPlain(config: StyleConfig): Boolean = !config.material &&
        SurfaceId.entries.filter(::isThemed).all { id ->
            val worn = config.effective(id).copy(cornerRadii = null)
            worn.isEmpty() || worn in ThemedColors.TINTED_BARS
        }

    // Not the home screen's tint nor Settings' own look.
    private fun isThemed(id: SurfaceId): Boolean = SurfaceGroup.of(id.follows ?: id) != null

    private const val INK_MIN_ALPHA = 0.5f
}
