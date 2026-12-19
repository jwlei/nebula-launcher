package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.ui.PressScale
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


    fun render(recent: List<Int>) {
        page.removeAllViews()
        presets?.let { set -> addSection(Section(set.title, set.items.map(::preset))) }
        addWallpaperSection()
        sections(recent).filter { it.swatches.isNotEmpty() }.forEach(::addSection)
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
        // Nebula: named for a screen reader, which read the hex out a letter
        // at a time: the name the fixed colours go by, or else the colour
        // family it is in ("Blue"), as a gradient's ends are named.
        val name = SettingsCatalogue.colorLabel(context, hex, 0).takeUnless { it.startsWith("#") }
            ?: ColorNames.name(context, color or OPAQUE)
        return Swatch(color or OPAQUE, name, { isSelected(spec) }, { onPick(spec, color or OPAQUE) })
    }

    private fun preset(item: Preset): Swatch =
        Swatch(item.color or OPAQUE, item.name, { presets?.isSelected?.invoke(item.key) == true }, { onPreset(item) })

    // The tonal rows go one under the other, a role a row.
    private fun addSection(section: Section) {
        page.addView(label(section.title))
        val rows = if (section.title == R.string.color_theme_palette) {
            section.swatches.chunked(ToneRamp.TONES.size)
        } else {
            listOf(section.swatches)
        }
        rows.forEach { page.addView(row(it)) }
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

    // Nebula: the Wallpaper section: the wallpaper's colours, and under them
    // its gradients where offered. With a gradient picked, its settings open
    // under the gradients in a drawer of their own (GradientRow.drawer).
    private fun addWallpaperSection() {
        // Picking a gradient opens its settings.
        val pickGradient = { spec: ColorSpec, color: Int ->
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
        listOf(solids, gradients).filter { it.isNotEmpty() }.forEach { page.addView(row(it)) }
        gradientRow.drawer(isSelected, ::row, ::label)?.let(page::addView)
    }

    private fun row(swatches: List<Swatch>): android.view.View {
        val size = context.dp(SWATCH_DP)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, context.dp(ROW_PAD_DP), 0, context.dp(ROW_PAD_DP))
        }
        swatches.forEach { swatch ->
            row.addView(view(swatch), LinearLayout.LayoutParams(size, size).apply {
                marginEnd = context.dp(SWATCH_GAP_DP)
            })
        }
        return HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }

    // The picked swatch wears a ring round it, a gap from its colour, in
    // the text's colour so it reads on any page; the rest a hairline.
    private fun view(swatch: Swatch): ImageView {
        val radius = context.dp(SWATCH_RADIUS_DP).toFloat()
        val selected = swatch.selected()
        val fill = GradientDrawable().apply {
            cornerRadius = radius
            val ends = swatch.ends
            if (ends != null) {
                orientation = GradientDirection.orientation(swatch.direction)
                colors = ends
            } else {
                setColor(swatch.color)
            }
            setStroke(context.dp(1), context.getColor(R.color.settingsDivider))
        }
        return ImageView(context).apply {
            contentDescription = swatch.name
            // C2: a gradient wears a mark at its corner.
            if (swatch.ends != null) {
                setImageResource(R.drawable.ic_swatch_gradient_mark)
                scaleType = ImageView.ScaleType.FIT_XY
            }
            isSelected = selected
            background = if (selected) {
                val inset = context.dp(RING_INSET_DP)
                fill.cornerRadius = radius - inset
                android.graphics.drawable.LayerDrawable(
                    arrayOf(
                        GradientDrawable().apply {
                            cornerRadius = radius
                            setStroke(context.dp(RING_DP), context.getColor(R.color.textPrimary))
                        },
                        fill
                    )
                ).apply { setLayerInset(1, inset, inset, inset, inset) }
            } else {
                fill
            }
            foreground = PressScale.ripple(PressScale.contrast(swatch.color), radius)
            PressScale.attach(this)
            setOnClickListener { swatch.pick() }
        }
    }

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        const val RING_DP = 2
        const val RING_INSET_DP = 5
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
        const val SWATCH_DP = 34
        const val SWATCH_RADIUS_DP = 9
        const val SWATCH_GAP_DP = 8
        const val ROW_PAD_DP = 4
        const val LABEL_TOP_DP = 10
        const val LABEL_BOTTOM_DP = 4
        const val LABEL_SPACING = 0.08f
    }
}

// A named choice shown before the colours: key is the setting's own value.
class Preset(val key: String, val name: String, val color: Int)

class Presets(
    @androidx.annotation.StringRes val title: Int,
    val items: List<Preset>,
    val isSelected: (String) -> Boolean
)
