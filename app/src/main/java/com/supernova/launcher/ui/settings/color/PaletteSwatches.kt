package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.graphics.Color
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.SettingsCatalogue
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.theme.GradientDirection
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.PaletteRole
import com.supernova.launcher.ui.theme.TonalPalette
import com.supernova.launcher.ui.theme.ToneRamp
import com.supernova.launcher.ui.theme.WallpaperFamilies
import com.supernova.launcher.ui.theme.WallpaperGradient

// Nebula: the picker's Palette tab: the wallpaper's own colours, the theme's
// tonal rows, the fixed colours and the last few made in the picker, each
// row scrolling sideways. A tone is picked as its place in the palette, so
// it follows the palette when that changes; the rest as fixed colours.
// Presets, when given, come first: named choices of the setting's own (the
// accents, System among them).
internal class PaletteSwatches(
    private val context: Context,
    private val page: LinearLayout,
    private val palette: TonalPalette,
    private val presets: Presets?,
    // The pick, and its colour as drawn, for the Picker tab to show.
    private val onPick: (ColorSpec, Int) -> Unit,
    private val onPreset: (Preset) -> Unit
) {
    class Swatch(
        val color: Int,
        val name: String,
        val selected: () -> Boolean,
        val pick: () -> Unit,
        // Two colours: the swatch is a gradient of them, running this way.
        val ends: IntArray? = null,
        val direction: Int = GradientDirection.DEFAULT
    )

    private class Section(val title: Int, val swatches: List<Swatch>)

    var isSelected: (ColorSpec) -> Boolean = { false }

    // Nebula: the wallpaper gradients offered, a row under the wallpaper's
    // colours in the Wallpaper drawer (a surface's fill, not its text), drawn
    // at gradientLight and gradientDirection; with one picked, its settings
    // open under them, which onGradientChange hears (live while a bar moves).
    var offersGradient = false
    private val gradientRow = GradientRow(context)
    var gradientLight: Int
        get() = gradientRow.light
        set(value) {
            gradientRow.light = value
        }
    var gradientDirection: Int
        get() = gradientRow.direction
        set(value) {
            gradientRow.direction = value
        }
    var onGradientChange: (spec: ColorSpec, live: Boolean) -> Unit
        get() = gradientRow.onChange
        set(value) {
            gradientRow.onChange = value
        }

    private val rows = SwatchRows(context)
    private var recent = emptyList<Int>()

    // The picked gradient and its settings as the rows were drawn with them.
    private var drawnGradient: List<Any?>? = null

    // For a colour from elsewhere (the setting's own, Default, a slot): each
    // row that holds it scrolls to it.
    fun render(recent: List<Int>) {
        this.recent = recent
        draw()
        rows.revealPicked()
    }

    // One of them was picked: only the ring moves, so a row stays where it is
    // scrolled to and a screen reader on its swatch. The rows are made again
    // for a gradient alone: its settings open under it, and Brightness and
    // Direction change how they all are drawn.
    fun picked() {
        if (gradientRow.look(isSelected) == drawnGradient) rows.markPicked() else draw()
    }

    private fun draw() {
        rows.startOver()
        page.removeAllViews()
        presets?.let { set -> addSection(Section(set.title, set.items.map(::preset))) }
        addWallpaperSection()
        sections(recent).filter { it.swatches.isNotEmpty() }.forEach(::addSection)
        drawnGradient = gradientRow.look(isSelected)
    }

    private fun sections(recent: List<Int>): List<Section> = listOf(
        Section(R.string.color_theme_palette, ROLES.flatMap { (role, label) -> tones(role, label) }),
        Section(R.string.style_fixed_colors, FIXED.map { fixed(HexColor.parse(it) ?: Color.BLACK) }),
        Section(R.string.color_recent, recent.map(::fixed))
    )

    private fun tones(role: PaletteRole, label: Int): List<Swatch> = ToneRamp.TONES.map { tone ->
        val spec = ColorSpec(role = role, tone = tone)
        val color = palette.tone(role, tone)
        Swatch(
            color,
            context.getString(R.string.a11y_swatch_tone, context.getString(label), tone),
            { isSelected(spec) },
            { onPick(spec, color) }
        )
    }

    private fun fixed(color: Int): Swatch {
        val hex = HexColor.format(color or OPAQUE)
        val spec = ColorSpec(fixed = hex)
        // Nebula: a screen reader reads a hex out a letter at a time, so a
        // name: the fixed colour's own, or else its colour family's ("Blue").
        val name = SettingsCatalogue.colorLabel(context, hex, 0).takeUnless { it.startsWith("#") }
            ?: ColorNames.name(context, color or OPAQUE)
        return Swatch(color or OPAQUE, name, { isSelected(spec) }, { onPick(spec, color or OPAQUE) })
    }

    private fun preset(item: Preset): Swatch =
        Swatch(item.color or OPAQUE, item.name, { presets?.isSelected?.invoke(item.key) == true }, { onPreset(item) })

    // The tonal rows go one under the other, a role a row.
    private fun addSection(section: Section) {
        page.addView(label(section.title))
        val lines = if (section.title == R.string.color_theme_palette) {
            section.swatches.chunked(ToneRamp.TONES.size)
        } else {
            listOf(section.swatches)
        }
        lines.forEachIndexed { index, line -> page.addView(rows.row("${section.title}/$index", line)) }
    }

    private fun label(title: Int) = TextView(context).apply {
        setText(title)
        isAllCaps = true
        letterSpacing = LABEL_SPACING
        setTextColor(context.getColor(R.color.textSecondary))
        textSizeOf(R.dimen.text_secondary)
        setPadding(0, context.dp(LABEL_TOP_DP), 0, context.dp(LABEL_BOTTOM_DP))
        androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
    }

    private fun addWallpaperSection() {
        // Picking a gradient opens its settings: the picked one too, tapped
        // while they are folded.
        val pickGradient = { spec: ColorSpec, color: Int ->
            if (!GradientRow.open) drawnGradient = null
            GradientRow.open = true
            onPick(spec, color)
        }
        // A row of its colours and a row of its gradients, in the families'
        // order (round the colour wheel), those that look alike shown once.
        val families = WallpaperGradient.families(context)
        val solids = WallpaperFamilies.distinct(families.flatMap { it.solids }).map(::fixed)
        val gradients = if (offersGradient) {
            gradientRow.swatches(families.flatMap { it.gradients }, isSelected, pickGradient)
        } else {
            emptyList()
        }
        if (solids.isEmpty() && gradients.isEmpty()) return
        page.addView(label(R.string.color_wallpaper))
        if (solids.isNotEmpty()) page.addView(rows.row(ROW_SOLIDS, solids))
        if (gradients.isNotEmpty()) page.addView(rows.row(ROW_GRADIENTS, gradients))
        gradientRow.drawer(isSelected, { rows.row(ROW_DIRECTIONS, it) }, ::label)?.let(page::addView)
    }

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        // SECONDARY has no row: only the themed icons and the search bars
        // tinted to match use it.
        val ROLES = listOf(
            PaletteRole.PRIMARY to R.string.style_role_primary,
            PaletteRole.NEUTRAL to R.string.style_role_neutral,
            PaletteRole.NEUTRAL_VARIANT to R.string.style_role_neutral_variant
        )
        val FIXED = listOf(
            "#FFFFFFFF", "#FF000000", "#FFE53935", "#FFFB8C00", "#FFFDD835",
            "#FF43A047", "#FF00ACC1", "#FF1E88E5", "#FF8E24AA"
        )
        const val OPAQUE = 0xFF000000.toInt()
        const val LABEL_TOP_DP = 10
        const val LABEL_BOTTOM_DP = 4
        const val LABEL_SPACING = 0.08f

        // The wallpaper's rows by name (SwatchRows); a section's go by its title.
        const val ROW_SOLIDS = "solids"
        const val ROW_GRADIENTS = "gradients"
        const val ROW_DIRECTIONS = "directions"
    }
}

// A named choice shown before the colours: key is the setting's own value.
class Preset(val key: String, val name: String, val color: Int)

class Presets(
    @androidx.annotation.StringRes val title: Int,
    val items: List<Preset>,
    val isSelected: (String) -> Boolean
)
