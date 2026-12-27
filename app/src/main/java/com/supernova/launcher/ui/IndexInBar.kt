package com.supernova.launcher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.core.widget.ImageViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// Nebula: in the drawer's search bar, at its right end, the Search by index
// button is one of the bar's own, drawn and spaced as they are
// (SearchBarButtons), and so is the Sort button after it (DrawerSortBars).
// Left or right of the bar, or beside the tabs, it stands outside
// (DrawerSearchRow).
object IndexInBar {

    fun inside(prefs: LauncherPrefs): Boolean =
        IndexButtonPlace.of(prefs) == IndexButtonPlace.BAR_END &&
            DrawerSearchRow.besideField(prefs) != DrawerIndexButton.OFF

    // The side of the search bar it stands beside, outside it; OFF when it
    // is inside or not by the bar at all.
    fun beside(prefs: LauncherPrefs): DrawerIndexButton =
        if (inside(prefs)) DrawerIndexButton.OFF else DrawerSearchRow.besideField(prefs)

    // The button as a bar's button: the glyph in color, at a bar button's
    // size (SearchBarButtons.BUTTON_DP). With no onClick, a picture only.
    fun view(context: Context, color: Int, onClick: (() -> Unit)?): ImageView =
        glyph(context, R.drawable.glyph_index_search).apply {
            tint(this, color)
            if (onClick == null) {
                importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
            } else {
                contentDescription = context.getString(R.string.action_index_search)
                background = PressScale.borderlessRipple(context)
                setOnClickListener { onClick() }
            }
        }

    // A glyph at the size of the bar's icons, not coloured yet.
    fun glyph(context: Context, @DrawableRes icon: Int): ImageView = ImageView(context).apply {
        setImageResource(icon)
        scaleType = ImageView.ScaleType.FIT_CENTER
        val pad = context.dp(PAD_DP)
        setPadding(pad, pad, pad, pad)
    }

    // color: the bar's text.
    fun tint(button: ImageView, color: Int) =
        ImageViewCompat.setImageTintList(button, ColorStateList.valueOf(SearchBarButtons.iconTint(color)))

    // A 20dp glyph in the 36dp button, as the bar's icons are.
    private const val PAD_DP = 8
}
