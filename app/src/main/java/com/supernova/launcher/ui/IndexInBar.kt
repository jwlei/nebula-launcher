package com.supernova.launcher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.widget.ImageView
import androidx.core.widget.ImageViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// Nebula: at the drawer's search bar's right end the Search by index button is
// the bar's last, drawn and spaced as its own (SearchBarButtons). At its left,
// or beside the tabs, it stands outside (DrawerSearchRow).
object IndexInBar {

    fun inside(prefs: LauncherPrefs): Boolean = DrawerSearchRow.besideField(prefs) == DrawerIndexButton.END

    // The side of the search bar it stands beside, outside it; OFF when it
    // is inside or not by the bar at all.
    fun beside(prefs: LauncherPrefs): DrawerIndexButton =
        if (inside(prefs)) DrawerIndexButton.OFF else DrawerSearchRow.besideField(prefs)

    // The button as a bar's button: the glyph in color, at a bar button's
    // size (SearchBarButtons.BUTTON_DP). With no onClick, a picture only.
    fun view(context: Context, color: Int, onClick: (() -> Unit)?): ImageView = ImageView(context).apply {
        setImageResource(R.drawable.glyph_index_search)
        scaleType = ImageView.ScaleType.FIT_CENTER
        val pad = context.dp(PAD_DP)
        setPadding(pad, pad, pad, pad)
        ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(SearchBarButtons.iconTint(color)))
        if (onClick == null) {
            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
        } else {
            contentDescription = context.getString(R.string.action_index_search)
            background = PressScale.borderlessRipple(context)
            setOnClickListener { onClick() }
        }
    }

    // A 20dp glyph in the 36dp button, as the bar's icons are.
    private const val PAD_DP = 8
}
