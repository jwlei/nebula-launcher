package com.supernova.launcher.ui.settings.color

import android.app.WallpaperManager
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
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.PaletteRole
import com.supernova.launcher.ui.theme.TonalPalette
import com.supernova.launcher.ui.theme.ToneRamp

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
    private class Swatch(val color: Int, val name: String, val selected: () -> Boolean, val pick: () -> Unit)

    private class Section(val title: Int, val swatches: List<Swatch>)

    var isSelected: (ColorSpec) -> Boolean = { false }

    private val wallpaper: List<Int> by lazy { wallpaperColors() }

    fun render(recent: List<Int>) {
        page.removeAllViews()
        sections(recent).filter { it.swatches.isNotEmpty() }.forEach(::addSection)
    }

    // Whether the colour in force is one of these: the sheet then opens on
    // this tab rather than the picker.
    fun hasSelected(recent: List<Int>): Boolean = sections(recent).any { section ->
        section.swatches.any { it.selected() }
    }

    private fun sections(recent: List<Int>): List<Section> = listOfNotNull(
        presets?.let { set -> Section(set.title, set.items.map(::preset)) },
        Section(R.string.color_wallpaper, wallpaper.map(::fixed)),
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
        return Swatch(color or OPAQUE, hex, { isSelected(spec) }, { onPick(spec, color or OPAQUE) })
    }

    private fun preset(item: Preset): Swatch =
        Swatch(item.color or OPAQUE, item.name, { presets?.isSelected?.invoke(item.key) == true }, { onPreset(item) })

    // The tonal rows go one under the other, a role a row.
    private fun addSection(section: Section) {
        page.addView(TextView(context).apply {
            setText(section.title)
            isAllCaps = true
            letterSpacing = LABEL_SPACING
            setTextColor(context.getColor(R.color.textSecondary))
            textSizeOf(R.dimen.text_secondary)
            setPadding(0, context.dp(LABEL_TOP_DP), 0, context.dp(LABEL_BOTTOM_DP))
        })
        val rows = if (section.title == R.string.color_theme_palette) {
            section.swatches.chunked(ToneRamp.TONES.size)
        } else {
            listOf(section.swatches)
        }
        rows.forEach { addRow(it) }
    }

    private fun addRow(swatches: List<Swatch>) {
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
        page.addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        })
    }

    private fun view(swatch: Swatch): ImageView {
        val radius = context.dp(SWATCH_RADIUS_DP).toFloat()
        val selected = swatch.selected()
        return ImageView(context).apply {
            contentDescription = swatch.name
            isSelected = selected
            background = GradientDrawable().apply {
                cornerRadius = radius
                setColor(swatch.color)
                setStroke(context.dp(1), context.getColor(R.color.settingsDivider))
            }
            if (selected) {
                setImageResource(R.drawable.ic_check)
                // The check reads on the swatch, not on the theme.
                val light = androidx.core.graphics.ColorUtils.calculateLuminance(swatch.color) > HALF
                setColorFilter(if (light) Color.BLACK else Color.WHITE)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                val pad = context.dp(CHECK_PAD_DP)
                setPadding(pad, pad, pad, pad)
            }
            foreground = PressScale.ripple(PressScale.contrast(swatch.color), radius)
            PressScale.attach(this)
            setOnClickListener { swatch.pick() }
        }
    }

    // The colours Android reads off the wallpaper, most used first; none
    // where it gives none.
    private fun wallpaperColors(): List<Int> = runCatching {
        val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        listOfNotNull(colors?.primaryColor, colors?.secondaryColor, colors?.tertiaryColor).map { it.toArgb() }
    }.getOrDefault(emptyList())

    private companion object {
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
        const val SWATCH_DP = 44
        const val SWATCH_RADIUS_DP = 12
        const val SWATCH_GAP_DP = 10
        const val CHECK_PAD_DP = 11
        const val ROW_PAD_DP = 4
        const val LABEL_TOP_DP = 14
        const val LABEL_BOTTOM_DP = 4
        const val LABEL_SPACING = 0.08f
        const val HALF = 0.5
    }
}

// A named choice shown before the colours: key is the setting's own value.
class Preset(val key: String, val name: String, val color: Int)

class Presets(
    @androidx.annotation.StringRes val title: Int,
    val items: List<Preset>,
    val isSelected: (String) -> Boolean
)
