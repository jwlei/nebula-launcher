package com.supernova.launcher.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.backdrop.BlurFallback

// Final ints for one surface; the surface color carries its effective alpha.
class ResolvedSurface(
    val surface: Int,
    val text: Int,
    val accent: Int,
    // [topLeft, topRight, bottomRight, bottomLeft] in dp, or null for the
    // surface's built-in shape.
    val cornerRadiiDp: FloatArray?,
    // Whether the style picks the text color, rather than leaving it default.
    val textPicked: Boolean = false,
    // Nebula: the outline round it (SurfaceBorder), none by default.
    val outline: SurfaceBorder.Outline = SurfaceBorder.Outline.NONE,
    // Nebula: the opacity its style sets, or null for the surface's own (the
    // home search bar draws its own opacity unless the style sets one).
    val styledAlpha: Float? = null
) {
    // Nebula: the same with another outline: a following surface's own
    // border over the look it follows (OwnBorder).
    fun outlined(outline: SurfaceBorder.Outline): ResolvedSurface =
        ResolvedSurface(surface, text, accent, cornerRadiiDp, textPicked, outline, styledAlpha)
}

class ResolvedStyles(
    private val surfaces: Map<SurfaceId, ResolvedSurface>,
    // Nebula: the widgets' colours while Material You is on, else null.
    val widget: MaterialSurfaces.WidgetColors? = null,
    private val indexField: ResolvedSurface = surfaces.getValue(SurfaceId.DRAWER_SEARCH_BAR),
    // Nebula: the search window's plate where it differs from the drawer's
    // (BlurFallback.searchFloored), else null.
    private val searchPlate: ResolvedSurface? = null,
    // Nebula: the settings pages' colours (SettingsColors.scheme), Theme's
    // worked out from these styles.
    val settings: SettingsColors.Scheme? = null
) {
    fun of(id: SurfaceId): ResolvedSurface = surfaces.getValue(id)

    // Nebula: the drawer's search field on what it stands on, the drawer or
    // Search by index (INDEX): unstyled, it is a tint of that one's text.
    fun fieldOn(id: SurfaceId): ResolvedSurface =
        if (id == SurfaceId.INDEX) indexField else of(SurfaceId.DRAWER_SEARCH_BAR)

    // Nebula: what the search window stands on: the drawer as drawn, but
    // denser where its blur can't be drawn.
    val searchWindow: ResolvedSurface get() = searchPlate ?: of(SurfaceId.DRAWER)
}

// The drawer's opacity as drawn: its style's, or its page's.
// Nebula: a surface that follows another, as that one is drawn until it has
// its own style.
// Nebula: the surfaces drawn as a menu's plate, as Windows and menus are
// coloured.
private val MENU_PLATES = listOf(SurfaceId.INDEX_TILE, SurfaceId.LETTERS, SurfaceId.LIST_APPS)

// Nebula: one with a border of its own while it follows (StyleConfig.borders)
// has that drawn over the look it follows; styles: what each is drawn with.
private inline fun ownOr(
    config: StyleConfig,
    styles: Map<SurfaceId, SurfaceStyle>,
    id: SurfaceId,
    followed: ResolvedSurface,
    own: (SurfaceId) -> ResolvedSurface
): ResolvedSurface = when {
    config.isOwn(id) -> own(id)
    id in config.borders -> followed.outlined(SurfaceBorder.outline(id, styles.getValue(id), followed.text))
    else -> followed
}

// Nebula: a surface picked to be drawn as another (StyleConfig.sameAs)
// takes that one's look whole, its defaults too: the drawer dock as the
// home dock has the dock's colour and opacity, not the drawer's.
private fun drawnAs(made: Map<SurfaceId, ResolvedSurface>, config: StyleConfig): Map<SurfaceId, ResolvedSurface> =
    made.mapValues { (id, own) ->
        generateSequence(config.shownAs(id)) { config.shownAs(it) }.lastOrNull()?.let(made::getValue) ?: own
    }

private fun drawerAlpha(styles: Map<SurfaceId, SurfaceStyle>, prefs: LauncherPrefs): Float =
    styles.getValue(SurfaceId.DRAWER).alpha ?: prefs.drawerBgOpacity

// Memoized (config, palette, night) -> ints resolution. Everything renders
// from plain ints through the existing guarded chrome paths, so resolution
// cost is paid once per config/palette/theme change, never per frame.
object Styles {

    // Bumped by the wallpaper-colors listener; forces re-resolution.
    @Volatile
    private var wallpaperGeneration = 0

    fun onWallpaperChanged() {
        wallpaperGeneration++
        WallpaperGradient.clear()
    }

    private data class Key(
        val config: String,
        val source: String,
        val seed: String,
        val night: Boolean,
        // Nebula: Settings colors (SettingsColors).
        val settingsColors: String,
        val accent: String,
        val drawerAlpha: Float,
        val dockAlpha: Float,
        val themedIcons: Boolean,
        // The search bars' settings: whether each is glass.
        val bars: String,
        val generation: Int,
        // Android's palette itself. The wallpaper's signal can come before
        // the new one is in place, and what was resolved then from the old
        // one outlived it.
        val systemColors: List<Int>,
        // Nebula: the windows and menus drawn denser for want of their blur
        // (BlurFallback).
        val blurFloors: Set<SurfaceId>,
        // Nebula: and the search window (BlurFallback.searchFloored).
        val searchFloor: Boolean,
        // Nebula: whether the drawer's dock has a panel to read on (PickedPlate).
        val drawerDockPanel: Boolean
    ) {
        companion object {
            fun of(context: Context, prefs: LauncherPrefs, night: Boolean) =
                Key(
                    prefs.styleConfig, prefs.paletteSource.name, prefs.paletteSeed, night,
                    prefs.settingsColors.name,
                    AccentTheme.accentKey(prefs), prefs.drawerBgOpacity,
                    prefs.dockBgOpacity, prefs.themedIcons, prefs.searchBarConfig, wallpaperGeneration,
                    SystemColors.sample(context),
                    BlurFallback.floored(prefs, BlurFallback.canBlur()),
                    BlurFallback.searchFloored(prefs, BlurFallback.canBlur()),
                    DrawerExtras.of(prefs).dock.background
                )
        }
    }

    private var cachedKey: Key? = null
    private var cachedStyles: ResolvedStyles? = null
    private var cachedPaletteKey: Key? = null
    private var cachedPalette: TonalPalette? = null

    // Nebula: the dark palette's card (settingsBaseCard), not upstream's navy.
    const val DOCK_BASE_RGB = 0x1C1D22
    private const val DOCK_BASE = (0xFF shl 24) or DOCK_BASE_RGB
    private const val DRAWER_FIELD_ALPHA = 0x24
    // Below this opacity (above 70% transparency) the drawer's labels and
    // text default to the wallpaper's light ones.
    const val SEE_THROUGH_ALPHA = 0.3f
    // The light theme's textPrimary, the dark text a light drawer gets in
    // either theme.
    const val DARK_TEXT = 0xFF11161D.toInt()

    fun isSeeThrough(alpha: Float): Boolean = alpha < SEE_THROUGH_ALPHA

    // The drawer's text with no text color set: read off the drawer's own
    // color, dark on a light one and light on a dark one whatever the
    // theme, or the wallpaper's (`onWallpaper`) when the drawer barely
    // covers it. Before, it followed the theme alone, so a dark drawer
    // color in light mode drew dark labels on it.
    fun drawerText(surfaceBase: Int, alpha: Float, onWallpaper: Int): Int =
        if (isSeeThrough(alpha)) onWallpaper else Contrast.readableOn(surfaceBase, DARK_TEXT, onWallpaper)

    // A surface's default text from its color and effective alpha (`auto`),
    // when it has one and the style sets no text color; null otherwise. It
    // keeps the style's minimum contrast from the surface, except when it is
    // read on the wallpaper the surface barely covers.
    private fun autoText(
        styled: Int?,
        surfaceBase: Int,
        alpha: Float?,
        auto: ((surfaceBase: Int, alpha: Float) -> Int?)?,
        minContrast: Int?
    ): Int? {
        if (styled != null || auto == null) return null
        val effective = alpha ?: (android.graphics.Color.alpha(surfaceBase) / MAX_ALPHA)
        return auto(surfaceBase, effective)
            ?.let { if (isSeeThrough(effective)) it else Contrast.ensure(it, surfaceBase, minContrast) }
    }

    private const val MAX_ALPHA = 255f
    private const val OPAQUE_BLACK = 0xFF000000.toInt()

    @Synchronized
    fun resolve(context: Context, prefs: LauncherPrefs): ResolvedStyles {
        val night = ThemedColors.isNight(context)
        val key = Key.of(context, prefs, night)
        cachedStyles?.let { if (key == cachedKey) return it }

        val palette = palette(context, prefs)
        // What each surface is drawn with: its own style or its kind's
        // general one (StyleConfig.effective).
        // Nebula: through SurfaceGradients, which notes the surfaces whose
        // colour is a wallpaper gradient, in the mode showing, for their drawables.
        val config = SurfaceGradients.follow(context, prefs.styleConfig)
        val drawn = MaterialSurfaces.drawn(config, prefs, night)
        val styles = SurfaceGradients.noted(withThemedBars(drawn, prefs, night, !PlainLook.isPicked(config)))
        val accent = AccentTheme.color(context, prefs)
        val themeText = context.getColor(R.color.textPrimary)
        val onWallpaper = context.getColor(R.color.onWallpaper)
        val themeSurface = context.getColor(R.color.surface)

        fun resolved(
            id: SurfaceId,
            defaultSurface: Int,
            defaultText: Int,
            // null keeps defaultSurface's own alpha channel.
            defaultAlpha: Float?,
            defaultAccent: Int = accent,
            // The default text for the surface's color and effective alpha,
            // in place of defaultText; null keeps defaultText.
            // Nebula: floored, drawn at BlurFallback.FLOOR at least. under,
            // what lies behind a default that only tints it (Contrast.ensureOver).
            textFor: ((Int, Float) -> Int?)? = null, floored: Boolean = id in key.blurFloors, under: Int? = null
        ): ResolvedSurface {
            val style = styles.getValue(id)
            val surfaceBase = colorFor(style.surface, palette) ?: defaultSurface
            // Nebula: denser where its blur can't be drawn (BlurFallback).
            val alpha = BlurFallback.alpha(style.alpha ?: defaultAlpha, surfaceBase, floored)
            val surface = if (alpha != null) {
                ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24) or (surfaceBase and 0x00FFFFFF)
            } else {
                surfaceBase
            }
            val styledText = colorFor(style.text, palette)
            val auto = textFor ?: PickedPlate.textFor(config, prefs, id, night, onWallpaper)
            val tinted = under.takeIf { style.surface.isDefault }
            val readable = autoText(styledText, surfaceBase, alpha, auto, style.minContrast)
                ?: Contrast.ensureOver(styledText ?: defaultText, surface, tinted, style.minContrast)
            // Nebula: the text's own opacity goes on last, once its contrast
            // has been worked out on the solid colour.
            val text = SurfaceAlpha.apply(readable, style.textAlpha)
            return ResolvedSurface(
                surface = surface,
                text = text,
                accent = SurfaceAlpha.apply(colorFor(style.accent, palette) ?: defaultAccent, style.accentAlpha),
                // Only the folder window has a radius, on the Folders page. One
                // an older Style tab stored for another surface goes unread.
                // It is the folder's shape, not its theme: kept in its own
                // style whether that or the general one colours it.
                cornerRadiiDp = folderRadii(config).takeIf { id == SurfaceId.FOLDER },
                textPicked = styledText != null,
                outline = SurfaceBorder.outline(id, style, text),
                styledAlpha = style.alpha
            )
        }

        val drawerLegacy = LabelStyler.parseColor(
            config.baseColors[SurfaceId.DRAWER].orEmpty(), context.getColor(R.color.drawerBackground)
        )
        // The FOLDER surface colors the folder *window*, so its default is the
        // opaque theme surface; the translucent preview-plate default lives in
        // the plate drawable itself (folderMatchWindowColor pulls this color in
        // explicitly).
        val folderLegacy = LabelStyler.parseColor(config.baseColors[SurfaceId.FOLDER].orEmpty(), themeSurface)
        val folderText = folderText(styles.getValue(SurfaceId.FOLDER), palette, folderLegacy, themeText, onWallpaper)

        val readable = { base: Int, alpha: Float -> drawerText(base, alpha, onWallpaper) }
        val drawer = resolved(SurfaceId.DRAWER, drawerLegacy, themeText, prefs.drawerBgOpacity, textFor = readable)

        // Nebula: the drawer's, but for what their own style sets (Search by
        // index, the drawer dock).
        val drawerAlpha = drawerAlpha(styles, prefs)
        val index = ownOr(config, styles, SurfaceId.INDEX, drawer) {
            val text = plateText(styles.getValue(it), onWallpaper)
            resolved(it, drawer.surface, drawer.text, drawerAlpha, drawer.accent, text)
        }

        // Unstyled, the drawer's field is a tint of the text around it.
        fun field(on: ResolvedSurface) = resolved(
            SurfaceId.DRAWER_SEARCH_BAR, (DRAWER_FIELD_ALPHA shl 24) or (on.text and 0x00FFFFFF),
            on.text, null, on.accent, under = on.surface
        )

        val popup = resolved(SurfaceId.POPUP, themeSurface, themeText, null)
        // Nebula: cards and buttons, their text readable on whatever they take.
        fun plate(id: SurfaceId, surface: Int, text: Int, tint: Int) =
            resolved(id, surface, text, null, tint, plateText(styles.getValue(id), onWallpaper))
        val cards = plate(SurfaceId.CARDS, popup.surface, popup.text, popup.accent)
        // Nebula: Settings' colours; Theme's are Material's tones while those
        // are on, else Windows and menus once a style colours them.
        val window = popup.takeIf { styles.getValue(SurfaceId.POPUP).surface != null }
        val settings = SettingsColors.scheme(context, prefs) { SettingsColors.themed(context, palette, config, window) }

        val made = mapOf(
            SurfaceId.DRAWER to drawer,
            SurfaceId.INDEX to index,
            // As the dock, until a style says otherwise.
            SurfaceId.LIST_PANEL to resolved(
                SurfaceId.LIST_PANEL, DOCK_BASE, onWallpaper, prefs.dockBgOpacity, textFor = readable
            ),
            SurfaceId.DRAWER_SEARCH_BAR to field(drawer),
            SurfaceId.DOCK to resolved(SurfaceId.DOCK, DOCK_BASE, onWallpaper, prefs.dockBgOpacity),
            SurfaceId.DRAWER_DOCK to ownOr(config, styles, SurfaceId.DRAWER_DOCK, drawer) {
                resolved(it, drawer.surface, drawer.text, drawerAlpha, drawer.accent)
            },
            SurfaceId.FOLDER to resolved(SurfaceId.FOLDER, folderLegacy, folderText, null),
            SurfaceId.POPUP to popup,
            SurfaceId.CARDS to cards,
            // Nebula: widgets, as the cards until their own style.
            SurfaceId.WIDGETS to
                ownOr(config, styles, SurfaceId.WIDGETS, cards) { plate(it, cards.surface, cards.text, cards.accent) },
            SurfaceId.SEARCH_BAR to resolved(SurfaceId.SEARCH_BAR, themeSurface, themeText, null),
            // Nebula: the Settings colors' own page and text, worked out
            // here so a context without their override agrees.
            SurfaceId.SETTINGS to resolved(SurfaceId.SETTINGS, settings.page, settings.ink, null),
            SurfaceId.HOME to resolved(SurfaceId.HOME, android.graphics.Color.TRANSPARENT, onWallpaper, null)
        ) + MENU_PLATES.associateWith { plate(it, themeSurface, themeText, accent) }
        val resolvedStyles = ResolvedStyles(
            drawnAs(made, config), widget = MaterialSurfaces.widgetFor(config, palette, night),
            indexField = field(index), settings = settings,
            // Nebula: the search window's, the drawer's made denser (BlurFallback.searchFloored);
            // not while the drawer is drawn as another surface (Same look as).
            searchPlate = resolved(SurfaceId.DRAWER, drawerLegacy, themeText, drawerAlpha, accent, readable, true)
                .takeIf { key.searchFloor && config.shownAs(SurfaceId.DRAWER) == null }
        )
        cachedKey = key
        cachedStyles = resolvedStyles
        return resolvedStyles
    }

    // The search bars match the themed icons until coloured themselves. Not
    // a glass one: it has no plate for the glyph's colour to be read on. As
    // the icons, Android 13 and up.
    private fun withThemedBars(
        styles: Map<SurfaceId, SurfaceStyle>,
        prefs: LauncherPrefs,
        night: Boolean,
        blankFollows: Boolean
    ): Map<SurfaceId, SurfaceStyle> {
        if (!prefs.themedIcons || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return styles
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        return listOf(
            SurfaceId.SEARCH_BAR to bars.desktop.glass,
            SurfaceId.DRAWER_SEARCH_BAR to bars.drawer.glass
        ).filter { (_, glass) -> IconGlass.fromName(glass) == IconGlass.OFF }
            .fold(styles) { all, (bar, _) ->
                all + (bar to ThemedColors.barStyle(all.getValue(bar), themedIcons = true, night, blankFollows))
            }
    }

    // Cards wear the popup's colours until styled themselves, and Search by
    // index the drawer's. Once their color or opacity is set, the text
    // follows the plate (dark on a light one), and the wallpaper's once the
    // plate barely covers it.
    private fun plateText(style: SurfaceStyle, onWallpaper: Int): ((Int, Float) -> Int)? =
        if (style.surface.isDefault && style.alpha == null) {
            null
        } else {
            { base, alpha -> drawerText(base, alpha, onWallpaper) }
        }

    // With no text color picked, the folder's text is read off its own
    // color, as the drawer's is: the theme's alone left a dark folder in
    // light mode with a dark title. A see-through folder keeps the theme's:
    // its color says little about what the text is read on.
    private fun folderText(
        style: SurfaceStyle,
        palette: TonalPalette,
        defaultSurface: Int,
        themeText: Int,
        onWallpaper: Int
    ): Int {
        val base = colorFor(style.surface, palette) ?: defaultSurface
        val alpha = style.alpha ?: (android.graphics.Color.alpha(base) / MAX_ALPHA)
        return if (isSeeThrough(alpha)) themeText else Contrast.readableOn(base, DARK_TEXT, onWallpaper)
    }

    // The wallpaper gradient stands as its first end where one colour is wanted.
    private fun colorFor(spec: ColorSpec, palette: TonalPalette): Int? = when {
        spec.gradient -> spec.gradientPick()?.let { WallpaperGradient.known(it, OPAQUE_BLACK)?.first() }
        spec.fixed != null -> runCatching { android.graphics.Color.parseColor(spec.fixed) }.getOrNull()
        spec.role != null && spec.tone != null -> palette.tone(spec.role, spec.tone)
        else -> null
    }

    // The palette the surfaces are drawn from. Nebula: public, for the
    // accent taken from it (AccentTheme).
    @Synchronized
    fun palette(context: Context, prefs: LauncherPrefs): TonalPalette {
        val paletteKey = Key.of(context, prefs, ThemedColors.isNight(context)).copy(
            config = "", drawerAlpha = 0f, dockAlpha = 0f,
            themedIcons = false, bars = "", blurFloors = emptySet()
        )
        cachedPalette?.let { if (paletteKey == cachedPaletteKey) return it }
        val palette = PaletteFactory.resolve(context, prefs.paletteSource, prefs.paletteSeed)
        cachedPaletteKey = paletteKey
        cachedPalette = palette
        return palette
    }
}

// Nebula: the folder window's own corners, in the order the drawable takes.
private fun folderRadii(config: StyleConfig): FloatArray? =
    config.styleFor(SurfaceId.FOLDER).cornerRadii?.let { radii ->
        FloatArray(FOLDER_CORNERS) { radii.getOrElse(it) { 0f } }
    }

private const val FOLDER_CORNERS = 4
