package com.jwlei.nebula.onboarding

import android.graphics.Color
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.GlassPrefs
import com.jwlei.nebula.data.IconShape
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PaneGlass
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.LabelFont
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.PaletteSourceMode
import com.jwlei.nebula.ui.theme.PresetPick
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.ThemedColors
import kotlin.math.abs
import kotlin.random.Random

// What each first-run step offers, and the settings each choice writes. Every
// choice is a bundle of settings Nebula already has, so Settings shows and
// changes all of it afterwards.
internal object OnboardingChoices {

    // The shapes the Icon shape step offers, in its order: all of them but
    // Crop (a square that only trims) and Custom (built in Settings).
    val SHAPES = listOf(
        IconShape.SYSTEM, IconShape.CIRCLE, IconShape.SQUIRCLE, IconShape.ROUNDED_SQUARE, IconShape.SQUARE,
        IconShape.TEARDROP, IconShape.PEBBLE, IconShape.VESSEL, IconShape.FLOWER, IconShape.PLATFORM,
        IconShape.HEXAGON, IconShape.HEXAGON_ROUNDED, IconShape.PENTAGON, IconShape.HEPTAGON, IconShape.OCTAGON
    )

    fun shapeWrites(shape: IconShape): List<PrefWrite<*>> = listOf(PrefWrite(Pref.iconShape, shape))

    // The icon finish: the icons as they are, themed, or on glass. Glass
    // switches on the Glass background setting with its Frost and Tint as
    // they were (on a fresh install, clear and in each app's colours);
    // Settings changes them after.
    // Nebula: aboutRes says what it does, under its name. Blurred is glass
    // frosted, with blur behind what opens (BlurredFinish).
    enum class Finish(val labelRes: Int, val aboutRes: Int, val themed: Boolean, val glass: Boolean) {
        ORIGINAL(
            R.string.onboarding_finish_original, R.string.onboarding_finish_original_about,
            themed = false, glass = false
        ),
        TINTED(
            R.string.onboarding_finish_tinted, R.string.onboarding_finish_tinted_about,
            themed = true, glass = false
        ),
        GLASS(
            R.string.onboarding_finish_glass, R.string.onboarding_finish_glass_about,
            themed = false, glass = true
        ),
        BLURRED(
            R.string.onboarding_finish_blurred, R.string.onboarding_finish_blurred_about,
            themed = false, glass = true
        );

        private fun pane(stored: PaneGlass.Stored): PaneGlass.Stored =
            PaneGlass.edit(stored, on = glass, frost = BlurredFinish.frost(stored, on = this == BLURRED))

        // The icons, and both search bars - the home screen's and the
        // drawer's - in the same finish: glass or not, or tinted from the
        // palette as the themed icons are, in the launcher's dark or light
        // as it is now.
        fun writes(prefs: LauncherPrefs, night: Boolean): List<PrefWrite<*>> {
            val bars = SearchBarConfig.decode(prefs.search.searchBarConfig)
            val glassed = bars.copy(
                desktop = bars.desktop.withGlass(pane(bars.desktop.glassStored)),
                drawer = bars.drawer.withGlass(pane(bars.drawer.glassStored))
            )
            val icons = pane(GlassPrefs.iconStored(prefs))
            var styles = StyleConfig.decode(prefs.colors.styleConfig)
            for (bar in BAR_SURFACES) {
                // Nebula: the tint is the bar's own style, also where the
                // config names the surfaces with one (a preset's does).
                styles = when {
                    themed -> styles.with(bar, ThemedColors.bar(night)).let { it.copy(own = it.own?.plus(bar)) }
                    // Only the tint this step put there comes off; a style
                    // set in the Style tab stays.
                    styles.styleFor(bar) in ThemedColors.TINTED_BARS ->
                        styles.with(bar, SurfaceStyle()).let { it.copy(own = it.own?.minus(bar)) }
                    else -> styles
                }
            }
            return listOf(
                PrefWrite(Pref.themedIcons, themed),
                PrefWrite(Pref.searchBarConfig, glassed.encode()),
                PrefWrite(Pref.styleConfig, styles.encode())
            ) + GlassPrefs.iconWrites(icons) + BlurredFinish.writes(prefs, on = this == BLURRED)
        }

        companion object {
            fun of(prefs: LauncherPrefs): Finish? = if (BlurredFinish.isOn(prefs) && !prefs.icons.themedIcons) {
                BLURRED
            } else {
                entries.firstOrNull {
                    it.glass == (GlassPrefs.icons(prefs) != null) && it.themed == prefs.icons.themedIcons
                }
            }

            // Nebula: whether the phone tints an icon at all (Android 13 on:
            // AppCatalog.themedIcon, as Settings' Themed icons row).
            val TINTS = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU

            // Nebula: Blurred only where the phone blurs behind a window, and
            // Tinted only where it tints: before that the tile changed
            // nothing, and Shuffle, which draws from these, drew it too.
            fun offered(blurs: Boolean, tints: Boolean = TINTS): List<Finish> =
                entries.filter { (blurs || it != BLURRED) && (tints || it != TINTED) }

            private val BAR_SURFACES = listOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR)
        }
    }

    // How much a page holds: the screen's own grid, one row and column
    // fewer with bigger icons, or one more of each with smaller ones. An
    // icon keeps the share of its cell it has on Roomy (125% of the
    // screen's size in its 4 columns), so the cells narrowing as columns
    // are added never crowd the icons into each other: on a phone, 125%,
    // 100% and 83%. The drawer has as many columns as the grid; the dock
    // as many slots too, up to the screen's own dock, so the apps it is
    // planted with fill it. The first run starts on Roomy.
    enum class Density(val labelRes: Int, val step: Int) {
        ROOMY(R.string.onboarding_density_roomy, step = -1),
        BALANCED(R.string.onboarding_density_balanced, step = 0),
        PACKED(R.string.onboarding_density_packed, step = 1);

        fun cols(profile: DeviceProfile): Int = profile.gridCols + step

        fun rows(profile: DeviceProfile): Int = profile.gridRows + step

        fun iconScale(profile: DeviceProfile): Float =
            profile.iconScale * ROOMY_SCALE * ROOMY.cols(profile) / cols(profile)

        fun writes(profile: DeviceProfile): List<PrefWrite<*>> {
            val scale = iconScale(profile)
            return listOf(
                PrefWrite(Pref.gridCols, cols(profile)),
                PrefWrite(Pref.gridRows, rows(profile)),
                PrefWrite(Pref.dockCount, minOf(cols(profile), profile.dockCount)),
                PrefWrite(Pref.drawerColumns, cols(profile)),
                PrefWrite(Pref.iconScale, scale),
                PrefWrite(Pref.dockIconScale, scale)
            )
        }

        companion object {
            private const val ROOMY_SCALE = 1.25f

            fun of(prefs: LauncherPrefs, profile: DeviceProfile): Density? =
                entries.firstOrNull {
                    prefs.home.gridCols == it.cols(profile) && prefs.home.gridRows == it.rows(profile)
                }
        }
    }

    // The names under the icons: a lettering, or none.
    enum class Names(val labelRes: Int, val font: LabelFont?) {
        STANDARD(R.string.onboarding_names_standard, LabelFont.DEFAULT),
        NARROW(R.string.onboarding_names_narrow, LabelFont.CONDENSED),
        SERIF(R.string.onboarding_names_serif, LabelFont.SERIF),
        MONO(R.string.onboarding_names_mono, LabelFont.MONOSPACE),
        HIDDEN(R.string.onboarding_names_hidden, null);

        fun writes(): List<PrefWrite<*>> = if (font == null) {
            listOf(PrefWrite(Pref.showLabels, false))
        } else {
            listOf(PrefWrite(Pref.showLabels, true), PrefWrite(Pref.labelFont, font))
        }

        companion object {
            // Null for a lettering no tile offers: the user's own font file.
            fun of(prefs: LauncherPrefs): Names? =
                if (!prefs.labels.showLabels) HIDDEN else entries.firstOrNull { it.font == prefs.labels.labelFont }
        }
    }

    // A starting point: one tap that sets every later step. Classic is the
    // first run's own start (Roomy), so it shows as picked. None of them
    // moves the search bar or gives the dock a background: both stay as
    // they are (on a fresh install, the bar under the dock and no
    // background).
    enum class Look(
        val labelRes: Int,
        val shape: IconShape,
        val finish: Finish,
        val density: Density,
        val names: Names
    ) {
        CLASSIC(
            R.string.onboarding_look_classic, IconShape.SYSTEM, Finish.ORIGINAL, Density.ROOMY,
            Names.STANDARD
        ),
        GLASS(
            R.string.onboarding_look_glass, IconShape.ROUNDED_SQUARE, Finish.GLASS, Density.BALANCED,
            Names.STANDARD
        ),
        QUIET(
            R.string.onboarding_look_quiet, IconShape.CIRCLE, Finish.TINTED, Density.ROOMY,
            Names.HIDDEN
        ),
        BOLD(
            R.string.onboarding_look_bold, IconShape.TEARDROP, Finish.GLASS, Density.ROOMY,
            Names.SERIF
        ),
        // Nebula.
        BLUR(
            R.string.onboarding_look_blur, IconShape.SQUIRCLE, Finish.BLURRED, Density.BALANCED,
            Names.STANDARD
        );

        fun writes(prefs: LauncherPrefs, profile: DeviceProfile, night: Boolean): List<PrefWrite<*>> =
            compose(prefs, profile, night, shape, finish, density, names)

        fun matches(prefs: LauncherPrefs, profile: DeviceProfile): Boolean =
            prefs.icons.iconShape == shape && Finish.of(prefs) == finish && Density.of(prefs, profile) == density &&
                Names.of(prefs) == names

        companion object {
            fun of(prefs: LauncherPrefs, profile: DeviceProfile): Look? =
                entries.firstOrNull { it.matches(prefs, profile) }

            fun offered(blurs: Boolean, tints: Boolean = Finish.TINTS): List<Look> =
                entries.filter { it.finish in Finish.offered(blurs, tints) }
        }
    }

    // Nebula: a choice made in a second run, over a home screen in use: a
    // density's dock columns only as far as every icon of the dock stays where
    // it is. Fewer hid the last ones, and no step here would say so.
    fun keepingDock(
        writes: List<PrefWrite<*>>,
        model: LauncherModel,
        prefs: LauncherPrefs
    ): List<PrefWrite<*>> = writes.map { write ->
        val columns = (write.value as? Int)?.takeIf { write.spec == Pref.dockCount }
        if (columns == null) write else PrefWrite(Pref.dockCount, DockRows.columnsKeeping(model, prefs, columns))
    }

    // A look nobody picked: any shape but the system's, and any of each
    // other step's choices, colour included.
    @Suppress("LongParameterList")
    fun shuffleWrites(
        prefs: LauncherPrefs,
        profile: DeviceProfile,
        night: Boolean,
        accents: Map<AccentColor, Int>,
        random: Random,
        finishes: List<Finish> = Finish.entries
    ): List<PrefWrite<*>> {
        val accent = AccentColor.curated.random(random)
        val look = compose(
            prefs, profile, night,
            SHAPES.drop(1).random(random),
            finishes.random(random),
            Density.entries.random(random),
            Names.entries.random(random)
        )
        // The finish and the colour both write the style config: the colour
        // goes on top of what the finish left there.
        return look + accentWrites(LauncherPreferences.applied(prefs, look), accent, accents.getValue(accent))
    }

    @Suppress("LongParameterList")
    private fun compose(
        prefs: LauncherPrefs,
        profile: DeviceProfile,
        night: Boolean,
        shape: IconShape,
        finish: Finish,
        density: Density,
        names: Names
    ): List<PrefWrite<*>> = shapeWrites(shape) + finish.writes(prefs, night) + density.writes(profile) + names.writes()

    // A colour: the accent, and the palette the launcher's surfaces and
    // tinted icons are drawn from, seeded with it.
    fun accentWrites(prefs: LauncherPrefs, accent: AccentColor, color: Int): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.accentColor, accent),
        PrefWrite(Pref.paletteSource, PaletteSourceMode.CUSTOM),
        PrefWrite(Pref.paletteSeed, hex(color))
    ) + SystemColour.material(prefs, on = false)

    // Where the first run starts: the wallpaper's colours and Roomy.
    // Nebula: over its own preset as the theme step picks it (PresetPick),
    // so a new install wears the look that step shows as chosen, and Reset
    // all colors goes back to it. The wallpaper's colours are worked out on
    // the preset worn: the style config is one stored value, and one from
    // before it would undo it (SystemColour.material).
    fun start(
        prefs: LauncherPrefs,
        wallpaperColor: Int?,
        accents: Map<AccentColor, Int>,
        profile: DeviceProfile,
        systemAccent: Boolean = AccentColor.SYSTEM in AccentColor.offered()
    ): List<PrefWrite<*>> {
        val nebula = PresetPick.writes(prefs, ColorPreset.DEFAULT)
        val worn = LauncherPreferences.applied(prefs, nebula)
        val colours = wallpaperWrites(worn, wallpaperColor, accents, systemAccent)
        val looks = nebula + colours + Density.ROOMY.writes(profile)
        // Nebula: and the defaults a new install alone gets (NewInstallDefaults).
        return looks + NewInstallDefaults.writes(LauncherPreferences.applied(prefs, looks))
    }

    // The wallpaper's colours for the palette, and the accent closest to
    // them for the controls. Nebula: the phone's own accent where it has one
    // (Android 12 on), which comes of the wallpaper too: start() writes this,
    // so the colour step's Wallpaper, shown as picked, is the same when tapped.
    fun wallpaperWrites(
        prefs: LauncherPrefs,
        wallpaperColor: Int?,
        accents: Map<AccentColor, Int>,
        systemAccent: Boolean = AccentColor.SYSTEM in AccentColor.offered()
    ): List<PrefWrite<*>> {
        val accent = when {
            systemAccent -> AccentColor.SYSTEM
            else -> wallpaperColor?.let { nearestAccent(it, accents) } ?: AccentColor.BLUE
        }
        return listOf(
            PrefWrite(Pref.paletteSource, PaletteSourceMode.WALLPAPER),
            PrefWrite(Pref.accentColor, accent)
        ) + SystemColour.material(prefs, on = false)
    }

    // The colour step's pick: an accent when the palette is seeded with one
    // of them, else null, the wallpaper (the system palette follows it too;
    // Nebula: or the system's own colours, SystemColour).
    fun colourOf(prefs: LauncherPrefs, accents: Map<AccentColor, Int>): AccentColor? {
        if (prefs.colors.paletteSource != PaletteSourceMode.CUSTOM) return null
        return accents.entries.firstOrNull { hex(it.value).equals(prefs.colors.paletteSeed, ignoreCase = true) }?.key
    }

    // By hue, for a colourful wallpaper; a grey one keeps blue.
    fun nearestAccent(color: Int, accents: Map<AccentColor, Int>): AccentColor {
        val hsv = FloatArray(HSV)
        Color.colorToHSV(color, hsv)
        if (hsv[1] < GREY_SATURATION) return AccentColor.BLUE
        val hue = hsv[0]
        return accents.minBy { (_, value) ->
            val other = FloatArray(HSV)
            Color.colorToHSV(value, other)
            val apart = abs(other[0] - hue)
            minOf(apart, FULL_TURN - apart)
        }.key
    }

    private fun hex(color: Int): String = String.format(java.util.Locale.ROOT, "#%06X", color and RGB)

    private const val HSV = 3
    private const val GREY_SATURATION = 0.15f
    private const val FULL_TURN = 360f
    private const val RGB = 0xFFFFFF
}
