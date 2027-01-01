package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.PlateContent.Box

// Nebula: what HomeDropMark draws at a HomeDropPlace. entered: how far it has
// dropped into place. filled: how far the hold's fill has spread.
internal abstract class HomeDropArt(private val place: HomeDropPlace) : PlainDrawable() {

    var entered = 1f
    var filled = 0f

    // It drops in from behind the strip's top, over nothing above that.
    final override fun draw(canvas: Canvas) {
        val height = place.lower - place.top
        canvas.withClip(-FAR, place.top, FAR, place.lower) {
            withTranslation(0f, (entered - 1f) * height) { drawPlace(this) }
        }
    }

    protected abstract fun drawPlace(canvas: Canvas)

    // rtl: which side of a camera's cutout reading starts from. locked: a
    // padlock after the words, as Lock home is on.
    class Signs(val rtl: Boolean, val accent: Int, val locked: Boolean)

    protected fun shade(color: Int) = (Color.alpha(color) * entered).toInt()

    companion object {
        const val LIGHT = Color.WHITE
        const val DARK = 0xFF101014.toInt()
        // Rows scrolled up into the strip are only just seen through it.
        const val GROUND = 0xCC101014.toInt()
        const val EDGE_DP = 1.5f
        private const val FAR = 1e5f

        fun of(context: Context, place: HomeDropPlace, cutouts: List<Box>, signs: Signs): HomeDropArt =
            when (place) {
                is HomeDropPlace.Plate -> HomeDropPlate(context, place, cutouts, signs)
                is HomeDropPlace.EdgeBar -> HomeDropEdge(context, place, cutouts, signs)
            }
    }
}

// A house beside the words, and a padlock after them where locked. most, least:
// the words' sizes in sp; high: the height they have, which holds them back at a
// large font size.
private class HomeWords(
    private val context: Context, private val house: Float, most: Float, least: Float, high: Float, locked: Boolean
) {
    private val label = context.getString(R.string.settings_section_home)
    private val lightHouse = icon(R.drawable.ic_home_house, HomeDropArt.LIGHT)
    private val darkHouse = icon(R.drawable.ic_home_house, HomeDropArt.DARK)
    private val lightLock = if (locked) icon(R.drawable.ic_padlock, HomeDropArt.LIGHT) else null
    private val darkLock = if (locked) icon(R.drawable.ic_padlock, HomeDropArt.DARK) else null
    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    private val full = minOf(sp(most), high * TEXT_SHARE)
    private val least = minOf(sp(least), full)
    private var words: CharSequence = label
    private var centre = 0f

    private val between = house * BETWEEN_SHARE
    private val lock = house * LOCK_SHARE

    // What is beside the words, with the gaps to them.
    val icons = house + between + if (locked) lock + between else 0f
    val wide get() = icons + text.measureText(words, 0, words.length)
    val left get() = centre - wide / 2

    // Beside a cutout the words are made smaller before they are cut.
    fun arrange(at: PlateContent) {
        centre = at.centre
        text.textSize = PlateContent.textSize(at.room, full, least) { size ->
            text.textSize = size
            text.measureText(label)
        }
        words = TextUtils.ellipsize(label, text, at.room, TextUtils.TruncateAt.END)
    }

    fun draw(canvas: Canvas, middle: Float, dark: Boolean, shade: Int) {
        (if (dark) darkHouse else lightHouse)?.drawAt(canvas, left, middle, house, shade)
        (if (dark) darkLock else lightLock)?.drawAt(canvas, left + wide - lock, middle, lock, shade)
        text.color = if (dark) HomeDropArt.DARK else HomeDropArt.LIGHT
        text.alpha = shade
        val baseline = middle - (text.descent() + text.ascent()) / 2
        canvas.drawText(words, 0, words.length, left + house + between, baseline, text)
    }

    private fun sp(value: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, context.resources.displayMetrics)

    private fun Drawable.drawAt(canvas: Canvas, x: Float, middle: Float, size: Float, shade: Int) {
        val top = middle - size / 2
        setBounds(x.toInt(), top.toInt(), (x + size).toInt(), (top + size).toInt())
        alpha = shade
        draw(canvas)
    }

    private fun icon(id: Int, color: Int): Drawable? =
        AppCompatResources.getDrawable(context, id)?.mutate()?.apply { setTint(color) }

    private companion object {
        const val BETWEEN_SHARE = 0.36f
        // Of the house: smaller, as a mark on the words.
        const val LOCK_SHARE = 0.8f
        // Of a height, the size of words whose tallest letters fit it.
        const val TEXT_SHARE = 0.82f
    }
}

// The plate: dark with a light edge, the house and words on it beside a
// camera's cutout. The fill is light and spreads from them, and they are
// dark on it.
private class HomeDropPlate(
    context: Context,
    private val place: HomeDropPlace.Plate,
    cutouts: List<Box>,
    signs: Signs
) : HomeDropArt(place) {
    private val words = HomeWords(
        context, place.house, place.text, LEAST_TEXT_SP, high = place.box.bottom - place.box.top, signs.locked
    )
    private val ground = paint(GROUND)
    private val fill = paint(LIGHT)
    private val edge = edgePaint(context)
    private val shape = Path().apply {
        addRoundRect(place.box.inside(edge), place.radius, place.radius, Path.Direction.CW)
    }

    init {
        val sizes = PlateContent.Sizes(
            house = words.icons,
            inset = place.radius,
            asideInset = context.dp(ASIDE_INSET_DP),
            margin = context.dp(CUTOUT_MARGIN_DP)
        )
        words.arrange(PlateContent.place(place.box, cutouts, sizes, signs.rtl))
    }

    override fun drawPlace(canvas: Canvas) {
        val middle = (place.box.top + place.box.bottom) / 2
        ground.alpha = shade(GROUND)
        edge.alpha = shade(LIGHT)
        canvas.drawPath(shape, ground)
        words.draw(canvas, middle, dark = false, shade(LIGHT))
        if (filled > 0f) {
            val centre = words.left + words.wide / 2
            val lit = HomeDropPlace.spread(place.box.copy(left = centre, right = centre), place.box, filled)
            canvas.withClip(shape) {
                clipRect(lit.rect())
                drawRect(lit.rect(), fill)
                words.draw(this, middle, dark = true, shade(LIGHT))
            }
        }
        canvas.drawPath(shape, edge)
    }

    private companion object {
        const val LEAST_TEXT_SP = 13f
        // Just clears the house's corners of the plate's round end.
        const val ASIDE_INSET_DP = 6f
        const val CUTOUT_MARGIN_DP = 8f
    }
}

// The bar along the list's top and the chip on it, for a drawer with no
// room for a plate. The fill is the accent, along the bar from the chip.
private class HomeDropEdge(
    context: Context,
    private val place: HomeDropPlace.EdgeBar,
    cutouts: List<Box>,
    signs: Signs
) : HomeDropArt(place) {
    private val words = HomeWords(
        context, context.dp(HOUSE_DP), TEXT_SP, LEAST_TEXT_SP, high = place.band.bottom - place.band.top,
        signs.locked
    )
    private val casing = paint(GROUND)
    private val line = paint(LINE)
    private val fill = paint(signs.accent)
    private val ground = paint(GROUND)
    private val edge = edgePaint(context)
    private val casingWide = context.dp(HomeDropPlace.CASING)
    private val chip: Box

    init {
        val inset = context.dp(CHIP_INSET_DP)
        val sizes = PlateContent.Sizes(words.icons, inset, inset, context.dp(CUTOUT_MARGIN_DP))
        words.arrange(PlateContent.place(place.band, cutouts, sizes, signs.rtl))
        chip = place.band.copy(left = words.left - inset, right = words.left + words.wide + inset)
    }

    override fun drawPlace(canvas: Canvas) {
        for (paint in listOf(casing, ground)) paint.alpha = shade(GROUND)
        line.alpha = shade(LINE)
        edge.alpha = shade(LIGHT)
        for (piece in place.line) {
            canvas.drawPill(piece.rect().apply { inset(-casingWide, -casingWide) }, casing)
            canvas.drawPill(piece.rect(), line)
        }
        if (filled > 0f) {
            canvas.withClip(HomeDropPlace.spread(chip, place.band, filled).rect()) {
                for (piece in place.line) drawPill(piece.rect(), fill)
            }
        }
        val pill = chip.inside(edge)
        canvas.drawPill(pill, ground)
        canvas.drawPill(pill, edge)
        words.draw(canvas, (chip.top + chip.bottom) / 2, dark = false, shade(LIGHT))
    }

    private fun Canvas.drawPill(rect: RectF, paint: Paint) =
        drawRoundRect(rect, rect.height() / 2, rect.height() / 2, paint)

    private companion object {
        const val HOUSE_DP = 16f
        const val TEXT_SP = 12f
        const val LEAST_TEXT_SP = 11f
        const val CHIP_INSET_DP = 8f
        const val CUTOUT_MARGIN_DP = 6f
        const val LINE = 0xE6FFFFFF.toInt()
    }
}

private fun paint(ink: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }

private fun edgePaint(context: Context) = paint(HomeDropArt.LIGHT).apply {
    style = Paint.Style.STROKE
    strokeWidth = context.dp(HomeDropArt.EDGE_DP)
}

private fun Box.rect() = RectF(left, top, right, bottom)

// The box a line round its inside is drawn along.
private fun Box.inside(line: Paint) = rect().apply { inset(line.strokeWidth / 2, line.strokeWidth / 2) }
