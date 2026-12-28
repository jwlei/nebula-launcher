package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatImageButton
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.view.isVisible
import com.supernova.launcher.R
import kotlin.math.ceil

// Nebula: the bar at the foot of Desktop previews: row or grid, the one on
// show filled with the accent, and a new page. Opened from edit mode it runs
// across the screen, names Add page and has Done; else that is a "+" alone.
@SuppressLint("ViewConstructor")
internal class PreviewBar(
    context: Context,
    private val accent: Int,
    surface: Int,
    private val editing: Boolean
) : LinearLayout(context) {

    // A see-through surface would show the pages through the buttons.
    private val fill = ColorUtils.setAlphaComponent(surface, OPAQUE)
    private val ink = PressScale.contrast(fill)

    val row: ImageView = icon(R.drawable.ic_previews_row, R.string.previews_as_row, R.id.desktop_previews_as_row)
    val grid: ImageView = icon(R.drawable.ic_previews_grid, R.string.previews_as_grid, R.id.desktop_previews_as_grid)
    val add: View = if (editing) {
        text(R.string.add_page, ink, R.id.desktop_previews_add).apply {
            background = PressScale.ripple(ink, dp(PART_DP) / 2f)
            val plus = AppCompatResources.getDrawable(context, R.drawable.ic_menu_add)?.mutate()
            plus?.setBounds(0, 0, dp(PLUS_DP), dp(PLUS_DP))
            plus?.setTint(ink)
            setCompoundDrawablesRelative(plus, null, null, null)
            compoundDrawablePadding = dp(PLUS_GAP_DP)
        }
    } else {
        icon(R.drawable.ic_menu_add, R.string.add_page, R.id.desktop_previews_add)
    }

    // Null when the previews weren't opened from edit mode.
    val done: View? = if (editing) {
        text(R.string.picker_done, PressScale.contrast(accent), R.id.desktop_previews_done).apply {
            background = pill(accent)
            foreground = PressScale.ripple(PressScale.contrast(accent), dp(PART_DP) / 2f)
        }
    } else {
        null
    }

    init {
        id = R.id.desktop_previews_bar
        gravity = Gravity.CENTER_VERTICAL
        // A tap beside its buttons doesn't close the previews.
        isClickable = true
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        elevation = dp(LIFT_DP).toFloat()
        background = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(HEIGHT_DP) / 2f
        }
        setPadding(dp(SIDE_DP), 0, dp(SIDE_DP), 0)
        addView(
            LinearLayout(context).apply {
                background = pill(ColorUtils.setAlphaComponent(ink, TRACK_ALPHA))
                addView(row)
                addView(grid)
            }
        )
        val room = FrameLayout(context)
        room.addView(add, FrameLayout.LayoutParams(add.layoutParams.width, dp(PART_DP), Gravity.CENTER))
        addView(
            room,
            if (editing) {
                LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            } else {
                LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { marginStart = dp(SIDE_DP) }
            }
        )
        done?.let(::addView)
    }

    // Add page is its "+" alone where its name has no room between the others (#38).
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (add is TextView && done is TextView) {
            val others = 2 * dp(SIDE_DP) + 2 * dp(PART_DP) + widthOf(done, done.text)
            val name = context.getString(R.string.add_page)
            val wanted = widthOf(add, name) + dp(PLUS_DP) + dp(PLUS_GAP_DP)
            nameAdd(add, name.takeIf { wanted <= MeasureSpec.getSize(widthMeasureSpec) - others }.orEmpty())
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun widthOf(part: TextView, text: CharSequence): Int =
        ceil(part.paint.measureText(text.toString())).toInt() + 2 * dp(TEXT_SIDE_DP)

    private fun nameAdd(add: TextView, shown: String) {
        if (add.text.toString() == shown) return
        add.text = shown
        add.contentDescription = context.getString(R.string.add_page)
        val side = if (shown.isEmpty()) (dp(PART_DP) - dp(PLUS_DP)) / 2 else dp(TEXT_SIDE_DP)
        add.setPadding(side, 0, side, 0)
        add.compoundDrawablePadding = if (shown.isEmpty()) 0 else dp(PLUS_GAP_DP)
    }

    // At the foot of a screen that wide, clear of the navigation bar.
    fun place(screenWidth: Int, insets: Insets) {
        val margin = dp(MARGIN_DP)
        val room = screenWidth - insets.left - insets.right - 2 * margin
        val across = if (editing) room.coerceAtMost(dp(WIDEST_DP)) else ViewGroup.LayoutParams.WRAP_CONTENT
        layoutParams = FrameLayout.LayoutParams(across, dp(HEIGHT_DP), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            .apply { setMargins(insets.left + margin, 0, insets.right + margin, insets.bottom + dp(BOTTOM_DP)) }
    }

    fun show(inGrid: Boolean, mayAdd: Boolean) {
        choose(row, !inGrid)
        choose(grid, inGrid)
        add.isVisible = mayAdd
    }

    private fun choose(part: ImageView, chosen: Boolean) {
        part.isSelected = chosen
        part.background = if (chosen) pill(accent) else null
        part.imageTintList = ColorStateList.valueOf(if (chosen) PressScale.contrast(accent) else ink)
    }

    private fun icon(@DrawableRes image: Int, @StringRes name: Int, viewId: Int) = AppCompatImageButton(context).apply {
        id = viewId
        setImageResource(image)
        imageTintList = ColorStateList.valueOf(ink)
        scaleType = ImageView.ScaleType.CENTER
        setPadding(0, 0, 0, 0)
        contentDescription = context.getString(name)
        background = null
        foreground = PressScale.ripple(ink, dp(PART_DP) / 2f)
        PressScale.attach(this)
        layoutParams = LayoutParams(dp(PART_DP), dp(PART_DP))
    }

    private fun text(@StringRes name: Int, color: Int, viewId: Int) = TextView(context).apply {
        id = viewId
        setText(name)
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        minWidth = dp(PART_DP)
        setPadding(dp(TEXT_SIDE_DP), 0, dp(TEXT_SIDE_DP), 0)
        SpokenRole.button(this)
        PressScale.attach(this)
        layoutParams = LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(PART_DP))
    }

    // Drawn a little lower than the part it is on is to touch.
    private fun pill(color: Int): Drawable {
        val shape = GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(PART_DP) / 2f
        }
        // Not an InsetDrawable, which would replace the part's own padding.
        val inset = dp(PILL_INSET_DP)
        return LayerDrawable(arrayOf(shape)).apply { setLayerInset(0, 0, inset, 0, inset) }
    }

    companion object {
        const val HEIGHT_DP = 60
        // Over the navigation bar.
        const val BOTTOM_DP = 10
        private const val MARGIN_DP = 16
        private const val WIDEST_DP = 480
        private const val SIDE_DP = 8
        private const val PART_DP = 48
        private const val PILL_INSET_DP = 2
        private const val LIFT_DP = 6
        private const val PLUS_DP = 20
        private const val PLUS_GAP_DP = 6
        private const val TEXT_SP = 15f
        private const val TEXT_SIDE_DP = 20
        private const val TRACK_ALPHA = 0x24
        private const val OPAQUE = 0xFF
    }
}

// "Home screens", at the top.
internal class PreviewTitle(context: Context) : AppCompatTextView(context) {

    init {
        id = R.id.desktop_previews_title
        setText(R.string.previews_title)
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        SpokenRole.heading(this)
        measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
    }

    // Its line's height, before it is laid out too.
    val lineHigh: Int = measuredHeight

    fun place(insets: Insets) {
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START
        ).apply { setMargins(insets.left + dp(SIDE_DP), insets.top + dp(TOP_DP), insets.right + dp(SIDE_DP), 0) }
    }

    companion object {
        const val TOP_DP = 8
        private const val SIDE_DP = 20
        private const val TEXT_SP = 22f
    }
}
