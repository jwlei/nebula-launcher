package com.jwlei.nebula.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.settings.EnumLabels
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId

// The drawer's in-place sort picker: a sort icon at the end of the strip
// over the app list, which also carries the hairline under the top row. It
// opens the order menu. Nebula: a pick holds until the drawer closes
// (PassingSort), where upstream's wrote the App drawer page's setting. And it
// is in the tab bar's row or the search bar's instead while there is one
// (DrawerSortPlace); the strip alone put an empty band under the tabs (#32).
class DrawerSortBars(
    private val context: Context,
    private val divider: View,
    // Nebula: the ones beside the tabs and beside the search bar; none for a
    // tab swiped in.
    private val inRows: Map<DrawerSortPlace, ImageView> = emptyMap(),
    private val picker: Picker? = null
) {
    // Nebula: what the showing tab's list goes by, and what a pick does.
    class Picker(val prefs: () -> LauncherPrefs, val pick: (DrawerSort) -> Unit)

    private val listButton = button()

    // Nebula: the one inside the search bar, which the drawer puts there with
    // the bar's other buttons, in their colour (IndexInBar.tint).
    val barButton: ImageView = IndexInBar.glyph(context, R.drawable.glyph_sort).apply {
        background = PressScale.borderlessRipple(context)
        visibility = View.GONE
    }

    // Nebula: where the button is now.
    var place = DrawerSortPlace.OFF
        private set

    // Over the app list: the hairline centred, the button at the end.
    val listBar: FrameLayout = FrameLayout(context).apply {
        (divider.parent as? android.view.ViewGroup)?.removeView(divider)
        // Nebula: half of that width (DrawerRule).
        val rule = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, context.dp(DIVIDER_HEIGHT_DP), Gravity.CENTER
        )
        rule.topMargin = context.dp(DIVIDER_MARGIN_DP)
        rule.bottomMargin = context.dp(DIVIDER_MARGIN_DP)
        addView(divider, rule)
        addView(listButton, buttonParams())
        visibility = View.GONE
    }

    init {
        (inRows.values + listButton + barButton).forEach {
            // Nebula: with Lock drawer on too: a sort is a way to look at the
            // list, and the order dragged by hand is kept for when it is back.
            it.setOnClickListener(::pickListOrder)
        }
    }

    // topRow: the top row is showing; list: the list's button may show
    // (no query is filtering it). prefs: as the tab's list goes by them.
    fun show(prefs: LauncherPrefs, place: DrawerSortPlace, topRow: Boolean, list: Boolean) {
        this.place = place
        val name = context.getString(
            R.string.drawer_sort_apps_desc, context.getString(EnumLabels.of(prefs.drawer.drawerSort))
        )
        (inRows.values + listButton + barButton).forEach { it.contentDescription = name }
        // Nebula: a query leaves its room in the row, so nothing
        // beside it moves, but in the search bar gives it to the query.
        val inRow = if (list) View.VISIBLE else View.INVISIBLE
        inRows.forEach { (at, button) -> button.visibility = if (at == place) inRow else View.GONE }
        barButton.visibility = if (list && place == DrawerSortPlace.BAR_END) View.VISIBLE else View.GONE
        val inList = list && place == DrawerSortPlace.LIST
        divider.visibility = if (topRow) View.VISIBLE else View.GONE
        listButton.visibility = if (inList) View.VISIBLE else View.GONE
        listBar.visibility = if (topRow || inList) View.VISIBLE else View.GONE
    }

    // The drawer's text colour, a step down as the unselected tabs are.
    fun applyColors(text: Int) {
        val color = androidx.core.graphics.ColorUtils.setAlphaComponent(text, ICON_ALPHA)
        (inRows.values + listButton).forEach { it.imageTintList = ColorStateList.valueOf(color) }
        listButton.background = RippleDrawable(
            ColorStateList.valueOf(androidx.core.graphics.ColorUtils.setAlphaComponent(text, RIPPLE_ALPHA)),
            null,
            null
        ).apply { radius = context.dp(RIPPLE_RADIUS_DP) }
    }

    // A tap the scrollbar took over the list's button.
    fun tap(event: android.view.MotionEvent) {
        val at = android.graphics.Rect()
        val hit = listButton.isShown && listButton.getGlobalVisibleRect(at) &&
            at.contains(event.rawX.toInt(), event.rawY.toInt())
        if (hit) listButton.performClick()
    }

    private fun pickListOrder(anchor: View) {
        val picker = picker ?: return
        val prefs = picker.prefs()
        val orders = DrawerSort.entries
        ChoiceMenu.show(
            anchor, 0f, popupSurface(prefs), orders.map { context.getString(EnumLabels.of(it)) },
            selected = orders.indexOf(prefs.drawer.drawerSort), speed = Animations.factor(prefs),
            alignToAnchorEnd = true
        ) { index -> picker.pick(orders[index]) }
    }

    private fun popupSurface(prefs: LauncherPrefs) = Styles.resolve(context, prefs).of(SurfaceId.POPUP)

    // An icon-only button with a full touch target.
    private fun button(): ImageView = ImageView(context).apply {
        setImageDrawable(ContextCompat.getDrawable(context, R.drawable.glyph_sort))
        scaleType = ImageView.ScaleType.CENTER
        isClickable = true
        isFocusable = true
    }

    private fun buttonParams() = FrameLayout.LayoutParams(
        context.dp(BUTTON_DP),
        context.dp(BUTTON_DP),
        Gravity.END or Gravity.CENTER_VERTICAL
    ).apply { marginEnd = context.dp(BUTTON_MARGIN_END_DP) }

    private companion object {
        const val ICON_ALPHA = 0xB3
        const val RIPPLE_ALPHA = 0x33
        const val BUTTON_DP = 48
        const val RIPPLE_RADIUS_DP = 20
        // The glyph's bars end 3dp inside its 24dp box, so with the 12dp
        // padding they end 16dp from the edge, in line with the search bar.
        const val BUTTON_MARGIN_END_DP = 1
        // drawerFrequentDivider's size and margins in activity_launcher.
        const val DIVIDER_HEIGHT_DP = 2
        const val DIVIDER_MARGIN_DP = 10
    }
}
