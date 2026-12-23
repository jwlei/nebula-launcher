package com.supernova.launcher.onboarding

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.data.LauncherPrefs
import kotlin.math.roundToInt

// The first run's choice tiles and the grids they sit in. Each tile it
// makes is kept in `choices` with what makes it the chosen one, so a
// settings change only reselects the step's tiles.
internal class OnboardingTiles(private val context: Context) {

    class Choice(
        val view: View,
        val label: CharSequence,
        val isChosen: (LauncherPrefs) -> Boolean,
        val onChosen: (Boolean) -> Unit
    )

    val choices = mutableListOf<Choice>()

    // A choice: its picture over its name, on a plate that rings white while
    // it is the chosen one. Nebula: a tap on the chosen one does nothing
    // (picking a preset again put its own accent back over the colour
    // shown), unless it does something new each time (again: Shuffle).
    // spoken is what a screen reader says for it, where the picture tells
    // more than the name.
    @Suppress("LongParameterList")
    fun tile(
        label: CharSequence,
        content: View?,
        heightDp: Int,
        isChosen: (LauncherPrefs) -> Boolean,
        showLabel: Boolean = true,
        onChosen: (Boolean) -> Unit = {},
        again: Boolean = false,
        spoken: CharSequence = label,
        onPick: () -> Unit
    ): View {
        val tile = LinearLayout(context)
        tile.orientation = LinearLayout.VERTICAL
        tile.gravity = Gravity.CENTER
        tile.minimumHeight = dp(heightDp)
        tile.background = tileBackground()
        tile.foreground = themeDrawable(android.R.attr.selectableItemBackground)
        makeButton(tile)
        if (content != null) tile.addView(content, matchWrap())
        if (showLabel) {
            tile.addView(tileName(context, label), wrap().apply { if (content != null) topMargin = dp(GAP_DP) })
        }
        tile.setOnClickListener { if (again || !tile.isSelected) onPick() }
        choices += Choice(tile, spoken, isChosen, onChosen)
        return tile
    }

    // A round swatch with a ring around it while chosen, as wide as its
    // column allows up to SWATCH_DP: a narrow screen's six columns are
    // narrower than that, and a fixed size cut the ring off at its sides.
    fun swatch(label: CharSequence, fill: Drawable, isChosen: (LauncherPrefs) -> Boolean, onPick: () -> Unit): View {
        val frame = FitSquare(context, dp(SWATCH_DP), DOT_DP.toFloat() / SWATCH_DP)
        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke(dp(RING_DP), Color.WHITE)
        }
        frame.background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_selected), ring)
            addState(intArrayOf(), GradientDrawable())
        }
        val dot = View(context)
        dot.background = fill
        frame.addView(dot, FrameLayout.LayoutParams(MATCH, MATCH))
        frame.foreground = themeDrawable(android.R.attr.selectableItemBackgroundBorderless)
        makeButton(frame)
        // Nebula: as a tile, nothing on the chosen one.
        frame.setOnClickListener { if (!frame.isSelected) onPick() }
        choices += Choice(frame, label, isChosen) {}
        val holder = FrameLayout(context)
        holder.addView(frame, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))
        return holder
    }

    // A square as wide as it is given, up to max, its content inset to
    // fill: the share of it the content takes.
    private class FitSquare(context: Context, private val max: Int, private val fill: Float) : FrameLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val given = MeasureSpec.getSize(widthMeasureSpec)
            val side = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) max else minOf(given, max)
            val inset = (side * (1 - fill) / 2).toInt()
            if (paddingLeft != inset) setPadding(inset, inset, inset, inset)
            val exact = MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY)
            super.onMeasure(exact, exact)
        }
    }

    // Equal columns, rows apart by the same gap; a short last row keeps
    // its tiles the others' width.
    fun grid(columns: Int, views: List<View>, gapDp: Int = GAP_DP): LinearLayout {
        val column = vertical()
        views.chunked(columns).forEachIndexed { rowIndex, chunk ->
            val row = LinearLayout(context)
            row.orientation = LinearLayout.HORIZONTAL
            for (index in 0 until columns) {
                val view = chunk.getOrNull(index) ?: Space(context)
                val params = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                if (index > 0) params.marginStart = dp(gapDp)
                row.addView(view, params)
            }
            column.addView(row, matchWrap().apply { if (rowIndex > 0) topMargin = dp(gapDp) })
        }
        return column
    }

    fun vertical(): LinearLayout = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    fun matchWrap() =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    fun wrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun tileBackground(): Drawable {
        val radius = dp(TILE_RADIUS_DP).toFloat()
        return StateListDrawable().apply {
            val on = roundedPlate(TILE_ON, radius).apply { setStroke(dp(RING_DP), Color.WHITE) }
            addState(intArrayOf(android.R.attr.state_selected), on)
            addState(intArrayOf(), roundedPlate(TILE_OFF, radius))
        }
    }

    // Read out as a button, which is what it does.
    fun makeButton(view: View) {
        view.isClickable = true
        view.isFocusable = true
        view.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Button::class.java.name
            }
        }
    }

    private fun themeDrawable(attr: Int): Drawable? {
        val value = TypedValue()
        if (!context.theme.resolveAttribute(attr, value, true)) return null
        return AppCompatResources.getDrawable(context, value.resourceId)
    }

    fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).roundToInt()

    companion object {
        const val GAP_DP = 8
        private const val TILE_RADIUS_DP = 16
        private const val RING_DP = 2
        private const val TILE_ON = 0x2BFFFFFF
        private const val TILE_OFF = 0x12FFFFFF
        private const val SWATCH_DP = 52
        private const val DOT_DP = 40
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT


    }
}

// A tile's name, as it stands under its picture.
// Nebula: drawn smaller rather than broken inside a word (WordFitText).
internal fun tileName(context: Context, label: CharSequence): TextView = WordFitText(context).apply {
    text = label
    setTextColor(Color.WHITE)
    setFullSize(NAME_SP)
    // Clear of the ring a chosen tile wears.
    val side = (NAME_SIDE_DP * context.resources.displayMetrics.density).toInt()
    setPadding(side, 0, side, 0)
    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    gravity = Gravity.CENTER
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
}

private const val NAME_SP = 13f
private const val NAME_SIDE_DP = 4

// A flat rounded rectangle: a tile's plate, the stand-in wallpaper.
internal fun roundedPlate(color: Int, radius: Float) = GradientDrawable().apply {
    cornerRadius = radius
    setColor(color)
}
