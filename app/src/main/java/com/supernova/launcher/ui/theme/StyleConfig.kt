package com.supernova.launcher.ui.theme

import com.supernova.launcher.runLogged
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Surfaces the style engine can recolor. SEARCH_BAR and POPUP are declared
// ahead of their consumers (phases 4 and 6) so backups written then decode
// now and vice versa.
@Serializable
// HOME is the home screen's own background: a color laid over the wallpaper,
// transparent unless one is picked. CARDS is the plate of every card (the
// feed's, the drawer's and search's), which wore POPUP's colours before it
// had its own and still does until it is styled.
// follows: the surface this one is drawn as until it has a style of its own,
// in place of a kind's general one (SurfaceGroup). INDEX is the drawer while
// Search by index shows in it, INDEX_TILE its letter buttons. LETTERS is the
// A-Z list's column of letters and its search button,
// LIST_APPS the container its apps are in and LIST_PANEL what all of it stands on.
// blurInStyle: the blur is in SurfaceStyle.blur, the surface having no pref.
enum class SurfaceId(val follows: SurfaceId? = null, val blurInStyle: Boolean = false) {
    DRAWER, DOCK, FOLDER, POPUP, SEARCH_BAR, DRAWER_SEARCH_BAR, SETTINGS, HOME, CARDS,
    INDEX(follows = DRAWER, blurInStyle = true),
    INDEX_TILE(blurInStyle = true),
    LETTERS(blurInStyle = true),
    LIST_PANEL(blurInStyle = true),
    LIST_APPS(blurInStyle = true),
    // Nebula: the drawer's dock (DrawerDock), as the drawer until it has its
    // own; then its blur is the wallpaper's picture behind it, in its style.
    DRAWER_DOCK(follows = DRAWER, blurInStyle = true),
    // Nebula: the home screen's widgets, a look any widget can wear in place
    // of its own (WidgetLooks); as the cards until it has its own style.
    WIDGETS(follows = CARDS, blurInStyle = true)
}

// Tonal-palette roles, matching Material's accent1/accent2/neutral1/neutral2
// ramps. SECONDARY is the themed icons' dark plate (ThemedColors); the Style
// picker doesn't offer it.
@Serializable
enum class PaletteRole { PRIMARY, SECONDARY, NEUTRAL, NEUTRAL_VARIANT }

// One color slot: a tone from the active palette, a fixed ARGB, or default
// (fall through to the legacy pref, then the theme).
@Serializable
data class ColorSpec(
    val role: PaletteRole? = null,
    val tone: Int? = null,
    // "#AARRGGBB" or "#RRGGBB"
    val fixed: String? = null,
    // Nebula: a wallpaper gradient (WallpaperGradient), a surface's fill
    // only, the gradientIndex-th; read as its first end wherever one colour
    // is wanted; gradientLight its brightness (WallpaperGradient.LIGHT_*),
    // gradientAngle the way it runs, gradientFlip (from before that) the
    // opposite way (GradientPick).
    val gradient: Boolean = false,
    val gradientIndex: Int = 0,
    val gradientLight: Int = WallpaperGradient.LIGHT_DEFAULT,
    val gradientFlip: Boolean = false,
    val gradientAngle: Int = GradientDirection.DEFAULT
) {
    val isDefault: Boolean get() = fixed == null && !gradient && (role == null || tone == null)
}

@Serializable
data class SurfaceStyle(
    val surface: ColorSpec = ColorSpec(),
    val text: ColorSpec = ColorSpec(),
    val accent: ColorSpec = ColorSpec(),
    // null = keep the surface's legacy/default opacity.
    val alpha: Float? = null,
    // Corner radii in dp, [topLeft, topRight, bottomRight, bottomLeft];
    // null = the surface's built-in shape.
    val cornerRadii: List<Float>? = null,
    // Minimum contrast: the least tone gap (Contrast) the text keeps
    // from the surface, shading itself to hold it; null = off.
    val minContrast: Int? = null,
    // Nebula: an outline round the surface (the dock, a folder, a menu):
    // its width in dp, null or 0 = none, and its colour as "#AARRGGBB",
    // null = the surface's text, faint.
    val borderWidth: Int? = null,
    val borderColor: String? = null,
    // Nebula: which sides the dock's border runs along (BorderSides), null
    // for all of them.
    val borderSides: String? = null,
    // Nebula: a line or a fade (BorderType), null for a line.
    val borderType: String? = null,
    // Nebula: the text's and the accent's opacity (0 to 1), null for solid.
    val textAlpha: Float? = null,
    val accentAlpha: Float? = null,
    // Nebula: a general style's blur, in tenths of a dp, null for the
    // surface's own (BackdropStrength). A surface keeps its blur in a pref,
    // but for those with SurfaceId.blurInStyle.
    val blur: Int? = null,
    // Nebula: the colours by night, null for the same as by day (ModeColors).
    val night: ModeColors? = null
) {
    fun isEmpty(): Boolean =
        surface.isDefault && text.isDefault && accent.isDefault &&
            alpha == null && cornerRadii == null && minContrast == null &&
            borderWidth == null && borderColor == null && borderSides == null && borderType == null &&
            textAlpha == null && accentAlpha == null && blur == null && night == null
}

// The whole per-surface style document, persisted as one JSON pref
// (StoreKeys.styleConfig). An empty config must reproduce the pre-style-engine
// rendering exactly.
//
// Nebula: each kind of surface has a general style (SurfaceGroup), set on
// the Theme page, that its surfaces are drawn with until one is given a
// style of its own (`own`), set on its page. Its own style is kept while
// it follows the general one, for when it is switched back.
@Serializable
data class StyleConfig(
    val surfaces: Map<SurfaceId, SurfaceStyle> = emptyMap(),
    val general: Map<SurfaceGroup, SurfaceStyle> = emptyMap(),
    // The surfaces drawn with a style of their own. Null is a config from
    // before the general styles: every surface with a style stored has one.
    val own: Set<SurfaceId>? = null,
    // Nebula: Material You in place of the colours picked, here and in the
    // surfaces' own styles (MaterialSurfaces), but for those in over. Kept here, not as a pref of its own, so all that
    // redraws on a changed style config redraws on this too.
    val material: Boolean = false,
    // Nebula: the colours picked while that is on, which win over it
    // (MaterialOverrides): a surface's, and a folder icon's ("#AARRGGBB").
    val over: Map<SurfaceId, SurfaceStyle> = emptyMap(),
    val folderIconOver: String? = null,
    // Nebula: and a kind's, worn by each of its surfaces that has no style
    // of its own: the search bars' together, one bar overriding them.
    val generalOver: Map<SurfaceGroup, SurfaceStyle> = emptyMap(),
    // Nebula: a surface with a style of its own drawn as another instead,
    // following that one (the Same look as row): the drawer dock as the
    // home dock.
    val sameAs: Map<SurfaceId, SurfaceId> = emptyMap(),
    // Nebula: surfaces whose Custom style was switched off by hand, with
    // the style they had still in surfaces (and sameAs): switched on again
    // they wear it again (OverrideStart). Not every stored style is one:
    // a preset leaves some, and a folder's corners are its shape.
    val kept: Set<SurfaceId> = emptySet(),
    // Nebula: room in and around surfaces, where a pref doesn't hold it
    // (SurfaceSpacing). Their shape, not their theme: set whichever style
    // colours them.
    val spacing: Map<SurfaceId, Spacing> = emptyMap(),
    // Nebula: the preset picked last, by name, whatever was changed since:
    // what Default goes back to (ThemeDefaults). Null for none, and from
    // before it was kept.
    val preset: String? = null,
    // Nebula: a surface's colour while no style colours it, as "#AARRGGBB":
    // the drawer's and the folder's from before the style engine, which
    // were prefs of their own (RetiredPrefs).
    val baseColors: Map<SurfaceId, String> = emptyMap(),
    // Nebula: a surface's own border while it follows another style
    // (OwnBorder), drawn over the colours it follows.
    val borders: Map<SurfaceId, OwnBorder> = emptyMap(),
    // Nebula: a surface's own shadow (SurfaceShadow), whichever style it
    // has; absent from older configs, which draw as before.
    val shadows: Map<SurfaceId, SurfaceShadow> = emptyMap()
) {

    // The surface's own style, as its page edits it.
    fun styleFor(id: SurfaceId): SurfaceStyle = surfaces[id] ?: EMPTY_SURFACE

    fun with(id: SurfaceId, style: SurfaceStyle): StyleConfig =
        copy(surfaces = if (style.isEmpty()) surfaces - id else surfaces + (id to style))

    fun generalFor(group: SurfaceGroup): SurfaceStyle = general[group] ?: EMPTY_SURFACE

    fun withGeneral(group: SurfaceGroup, style: SurfaceStyle): StyleConfig =
        copy(general = if (style.isEmpty()) general - group else general + (group to style))

    // The style a surface is drawn with while it has none of its own: the
    // surface it follows' or its kind's general one. Null for one that
    // follows nothing. Nebula: with its own border over it (OwnBorder).
    private fun followed(id: SurfaceId): SurfaceStyle? =
        (id.follows?.let(::effective) ?: SurfaceGroup.of(id)?.let(::generalFor))
            ?.let { style -> borders[id]?.over(style) ?: style }

    // One that follows nothing (the home screen, Settings) is always its own.
    fun isOwn(id: SurfaceId): Boolean = followed(id) == null || (own?.contains(id) ?: (id in surfaces))

    // Switching a surface to its own style starts it from the one it was
    // drawn with, when it has none kept, so nothing jumps. Nebula: fresh
    // starts it so whatever it kept (the Override switch; its Undo brings
    // the kept one back), but for a folder's corners, its shape and no theme.
    fun withOwn(id: SurfaceId, on: Boolean, fresh: Boolean = false): StyleConfig {
        val before = followed(id) ?: return this
        val owned = SurfaceId.entries.filter { followed(it) != null && isOwn(it) }.toSet()
        val starts = on && (if (fresh) !isOwn(id) else id !in surfaces)
        val seeded = if (starts) with(id, startOf(id, before, styleFor(id).cornerRadii)) else this
        // With the colours the followed surface has over Material You too.
        val tint = id.follows?.takeIf { starts && (fresh || id !in over) && isOwn(it) }?.let(over::get)
        val tints = when {
            tint != null -> over + (id to tint)
            starts && fresh -> over - id
            else -> over
        }
        return seeded.copy(own = if (on) owned + id else owned - id, over = tints)
    }


    // The style a surface is drawn with: its own, or the one it follows.
    // Nebula: or, with its own on, that of the surface picked (sameAs).
    fun effective(id: SurfaceId): SurfaceStyle = when {
        !isOwn(id) -> requireNotNull(followed(id))
        else -> shownAs(id)?.let(::effective) ?: styleFor(id)
    }

    // Everything but the blurs, for a preview that rebuilds for a new style
    // and only redraws for a blur.
    fun withoutBlurs(): StyleConfig {
        val plain = surfaces.entries.fold(this) { config, (id, style) -> config.with(id, style.copy(blur = null)) }
        return general.entries.fold(plain) { config, (group, style) ->
            config.withGeneral(group, style.copy(blur = null))
        }
    }

    fun encode(): String =
        if (this == EMPTY) "" else json.encodeToString(serializer(), this)

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = false
        }

        val EMPTY = StyleConfig()
        private val EMPTY_SURFACE = SurfaceStyle()

        // The last one read: drawing reads it per surface, per bind.
        @Volatile
        private var last: Pair<String, StyleConfig> = "" to EMPTY

        fun decode(raw: String): StyleConfig {
            last.let { (key, config) -> if (key == raw) return config }
            val config = if (raw.isBlank()) {
                EMPTY
            } else {
                runLogged("read style settings") { json.decodeFromString(serializer(), raw) }.getOrDefault(EMPTY)
            }
            last = raw to config
            return config
        }
    }
}

// Nebula: what a surface's own style starts as: the one it followed, its blur
// left to the pref where it has one, a folder's corners its own.
private fun startOf(id: SurfaceId, before: SurfaceStyle, ownCorners: List<Float>?): SurfaceStyle {
    // The drawer dock starts with none: it lies on the drawer, whose blur
    // already shows through it.
    val start = if (id.blurInStyle && id != SurfaceId.DRAWER_DOCK) before else before.copy(blur = null)
    return if (id == SurfaceId.FOLDER) start.copy(cornerRadii = ownCorners) else start
}
