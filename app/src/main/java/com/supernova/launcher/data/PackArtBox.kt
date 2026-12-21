package com.supernova.launcher.data

import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable

// How wide an icon pack's typical icon is, as a share of its canvas: what
// Normalize icon size sizes the whole pack by (#458), so the pack keeps the
// proportions its designer gave its circles, tiles and odd shapes. Fitting
// each icon on its own drew the pack's circles 13% wider than its tiles and
// shrank a tile with a hand sticking out of it.
object PackArtBox {

    // How many of a pack's icons are measured: enough that a few odd ones
    // don't move the middle.
    const val SAMPLES = 24

    // The side the samples are drawn at to measure them: a pixel is half a
    // percent.
    private const val MEASURE_SIDE = 192

    // Below half opacity doesn't count: a soft shadow round the art isn't
    // part of its size.
    private const val ALPHA_MIN = 127

    // Fewer square icons than this and the round ones are counted too.
    private const val MIN_SQUARE = 3

    // A few of the names, spread over the whole list.
    fun spread(names: List<String>, count: Int = SAMPLES): List<String> {
        if (names.size <= count) return names
        val step = names.size / count.toFloat()
        return List(count) { names[(it * step).toInt()] }
    }

    // The typical width of the drawables; null when none can be measured.
    // An adaptive icon is drawn as one, not as the pack's art.
    fun of(drawables: List<Drawable>): Float? = measure(drawables)?.box

    // Nebula: a pack measured: `box`, its typical width (typical), which
    // sizes its art, and `extent`, how wide its middle icon is on its canvas,
    // round or square, which a themed icon's plate is drawn to
    // (IconRenderer.renderThemed).
    class Measure(val box: Float, val extent: Float)

    fun measure(drawables: List<Drawable>): Measure? = measured(
        drawables.filter { it !is AdaptiveIconDrawable }
            .mapNotNull { runCatching { IconNormalizer.footprint(it, MEASURE_SIDE, ALPHA_MIN) }.getOrNull() }
    )

    fun measured(footprints: List<IconNormalizer.Footprint>): Measure? {
        val box = typical(footprints) ?: return null
        return Measure(box, extent(footprints) ?: box)
    }

    // The middle width of the square ones; with too few of those, of all of
    // them, a round one counted as the square it matches by the guidelines.
    fun typical(footprints: List<IconNormalizer.Footprint>): Float? {
        if (footprints.isEmpty()) return null
        val square = footprints.filter { !it.round }.map { it.box }
        val boxes = square.takeIf { it.size >= MIN_SQUARE }
            ?: footprints.map { if (it.round) it.box / IconNormalizer.roundAllowance else it.box }
        return boxes.sorted()[boxes.size / 2]
    }

    // Nebula: the middle width of all of them as they are drawn, round or
    // square: what the pack's icons look like beside each other. Its circles
    // are counted at their own width here, where typical counts them as the
    // square they match, so a plate drawn to this stands as wide as a pack
    // of circles, of tiles or of line glyphs.
    fun extent(footprints: List<IconNormalizer.Footprint>): Float? =
        footprints.map { it.box }.sorted().takeIf { it.isNotEmpty() }?.let { it[it.size / 2] }

    // Nebula: how far a themed icon's plate, `plateBox` of the icon wide at
    // full size (the icon shape's width), is drawn down so it comes out as
    // wide as the pack's middle icon, `packShare` of the icon. Never larger
    // than an adaptive icon, never below MIN_PLATE; 1 with no pack to go by.
    fun plateFraction(packShare: Float?, plateBox: Float): Float =
        if (packShare == null || plateBox <= 0f) 1f else (packShare / plateBox).coerceIn(MIN_PLATE, 1f)

    // A pack measured smaller than this is more likely misread than meant.
    private const val MIN_PLATE = 0.5f
}
