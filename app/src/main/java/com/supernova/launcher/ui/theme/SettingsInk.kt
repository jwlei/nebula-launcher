package com.supernova.launcher.ui.theme

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.ui.settings.preview.SettingsPreviewView

// Nebula: before Android 11 the settings colour resources can't be rewritten
// (CustomAccent.override), while the page and its cards are painted in the
// scheme's colours by hand. A page dark in light mode (Graphite glass, Black
// and graphite) kept the light theme's dark text on it: titles and row names
// dark grey on dark grey. There, each text and icon tint still in a base text
// colour takes the colour the scheme wanted for it, whenever the page is laid
// out. The colour sheets, pages of their own in the Settings background,
// keep the theme's text, which no version rewrites: where that doesn't read
// on their page, it takes the scheme's ink too.
object SettingsInk {

    // The text colours swapped, in the order that wins when two share a base
    // colour (settingsText is settingsInk until a Text colour is picked).
    private val TEXT = listOf(
        R.color.settingsText,
        R.color.settingsTextSecondary,
        R.color.settingsInk,
        R.color.settingsInkSecondary
    )

    // Called where the colours were laid on (AccentTheme.applySettingsAccent),
    // before the page is made: applied says the resources took them.
    fun follow(activity: Activity, colors: Map<Int, Int>, applied: Boolean) {
        if (applied) return
        val text = TEXT.map { activity.getColor(it) to colors[it] }
        follow(activity.window.decorView, swapsFor(text))
        // Its dialogs and sheets, windows of their own, the same (DialogInk).
        DialogInk.follow(activity, colors, text)
    }

    // A colour sheet painted page (StyleStage.paintSheet): its theme text and
    // the settings text take the scheme's ink where they don't read there.
    fun followSheet(dialog: Dialog, page: Int, scheme: SettingsColors.Scheme) {
        val context = dialog.context
        val root = dialog.window?.decorView ?: return
        val primary = context.getColor(R.color.textPrimary)
        val swaps = sheetSwaps(page, primary, scheme.ink, scheme.inkSecondary) { base ->
            context.getColor(base)
        }
        follow(root, swaps)
    }

    private fun follow(root: View, swaps: Map<Int, Int>) {
        if (swaps.isEmpty()) return
        root.viewTreeObserver.addOnGlobalLayoutListener { recolor(root, swaps) }
    }

    // Each base colour once, the first wanted colour for it winning; none
    // that stays the same.
    fun swapsFor(pairs: List<Pair<Int, Int?>>): Map<Int, Int> =
        pairs.mapNotNull { (base, wanted) -> wanted?.let { base to it } }
            .distinctBy { it.first }
            .filter { (base, wanted) -> base != wanted }
            .toMap()

    // A sheet's swaps: none while the theme's text reads on its page; else
    // its strong text to the scheme's ink, its muted text to the muted ink
    // (each black or white where even that doesn't read there). colorOf
    // gives a resource's base colour.
    fun sheetSwaps(page: Int, primary: Int, ink: Int, muted: Int, colorOf: (Int) -> Int): Map<Int, Int> {
        if (ContrastRatio.of(primary, page) >= MIN_CONTRAST) return emptyMap()
        val strong = readable(ink, page)
        val soft = readable(muted, page)
        return swapsFor(
            listOf(
                primary to strong,
                colorOf(R.color.settingsText) to strong,
                colorOf(R.color.textSecondary) to soft,
                colorOf(R.color.settingsTextSecondary) to soft
            )
        )
    }

    private fun readable(ink: Int, page: Int): Int = when {
        ContrastRatio.of(ink, page) >= MIN_CONTRAST -> ink
        ContrastRatio.of(BLACK, page) >= ContrastRatio.of(WHITE, page) -> BLACK
        else -> WHITE
    }

    internal fun recolor(view: View, swaps: Map<Int, Int>) {
        // A preview draws the launcher's surfaces in their own colours.
        if (view is SettingsPreviewView) return
        if (view is TextView) {
            swapped(view.textColors, swaps)?.let(view::setTextColor)
            swapped(view.hintTextColors, swaps)?.let(view::setHintTextColor)
        }
        // The toolbar's back, search and more buttons, chevrons and folds.
        if (view is ImageView) swapped(view.imageTintList, swaps)?.let { view.imageTintList = it }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) recolor(view.getChildAt(index), swaps)
        }
    }

    // A list's colour as enabled, swapped. Nebula: a list that changes with
    // the state (a colour sheet's Text and Accent tabs: the accent while
    // checked) keeps its other states' colours.
    private fun swapped(colors: ColorStateList?, swaps: Map<Int, Int>): ColorStateList? {
        val base = colors?.getColorForState(ENABLED, colors.defaultColor) ?: return null
        return swaps[base]?.let { wanted ->
            if (colors.isStateful) keepingStates(colors, base, wanted) else ColorStateList.valueOf(wanted)
        }
    }

    private fun keepingStates(colors: ColorStateList, base: Int, wanted: Int): ColorStateList {
        val kept = STATES.map { intArrayOf(android.R.attr.state_enabled, it) }
            .map { it to colors.getColorForState(it, base) }
            .filter { it.second != base }
        val disabled = disabledAs(base, colors.getColorForState(intArrayOf(), base), wanted)
        val states = kept.map { it.first } + listOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf())
        val values = kept.map { it.second } + listOf(disabled, wanted)
        return ColorStateList(states.toTypedArray(), values.toIntArray())
    }

    // What a list shows disabled once its base colour is swapped for wanted:
    // the base dimmed (same colour, less opaque) is wanted dimmed as much;
    // any other colour stays.
    fun disabledAs(base: Int, disabled: Int, wanted: Int): Int = when {
        disabled == base -> wanted
        disabled and RGB == base and RGB -> (disabled and ALPHA) or (wanted and RGB)
        else -> disabled
    }

    private val ENABLED = intArrayOf(android.R.attr.state_enabled)

    // The states a text or tint list may give a colour of its own.
    private val STATES = listOf(
        android.R.attr.state_checked,
        android.R.attr.state_selected,
        android.R.attr.state_activated,
        android.R.attr.state_focused
    )

    // As much as text needs to be made out: the large-text line.
    private const val MIN_CONTRAST = 3.0
    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val RGB = 0xFFFFFF
    private const val ALPHA = 0xFF shl 24
}
