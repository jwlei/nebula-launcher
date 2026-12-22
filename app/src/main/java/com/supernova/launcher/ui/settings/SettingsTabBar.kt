package com.supernova.launcher.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.util.AttributeSet
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import androidx.core.view.children
import androidx.core.widget.TextViewCompat
import com.supernova.launcher.R
import kotlin.math.roundToInt

// Nebula: the Settings and Theme tabs, a bar at the foot of the screen with
// each one's icon and label (activity_settings), in place of upstream's text
// tabs over the search. A sideways swipe over the rows goes between them too
// (SettingsTabSwipe).
class SettingsTabBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    // A tab tapped, the one showing included, or swiped to: its place.
    var onPick: (Int) -> Unit = {}

    // The place of the tab whose page shows.
    var current = 0
        set(value) {
            field = value
            mark(value)
        }

    // The bar's own colour, for what stands on it (SettingsFrame).
    @get:ColorInt
    var plate = 0
        private set

    private val tabs by lazy { children.filterIsInstance<TextView>().toList() }

    // The theme's, kept as wear() takes the tabs' colours over.
    private val accent by lazy {
        tabs.first().textColors.getColorForState(intArrayOf(android.R.attr.state_selected), 0)
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        tabs.forEachIndexed { place, tab ->
            tab.setOnClickListener { onPick(place) }
            // The pill clips its press ripple to its own rounded shape.
            tab.clipToOutline = true
        }
        mark(current)
    }

    // The next tab's page slides in beside the one showing: at is how far
    // along the bar that is, and the pill goes over halfway.
    fun follow(at: Float) = mark(at.roundToInt())

    private fun mark(place: Int) = tabs.forEachIndexed { index, tab -> tab.isSelected = index == place }

    // The Settings style's colours reach the bar too (#364): a styled
    // background gives it the cards' shade, and the tab that isn't current
    // the settings text. Unstyled, it keeps the theme's own shade.
    fun wear(@ColorInt page: Int, @ColorInt text: Int, @ColorInt card: Int) {
        plate = if (page == context.getColor(R.color.settingsPage)) context.getColor(R.color.settingsNav) else card
        ((background?.mutate() as? LayerDrawable)?.getDrawable(0) as? GradientDrawable)?.setColor(plate)
        val colors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf()),
            intArrayOf(accent, ColorUtils.setAlphaComponent(text, IDLE_ALPHA))
        )
        for (tab in tabs) {
            tab.setTextColor(colors)
            TextViewCompat.setCompoundDrawableTintList(tab, colors)
        }
    }

    private companion object {
        const val IDLE_ALPHA = 0xB3
    }
}
