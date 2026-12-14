package com.supernova.launcher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.EditText
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toDrawable
import androidx.core.widget.TextViewCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.settings.SettingsBlocks
import com.supernova.launcher.ui.settings.preview.SettingsWindowPreview
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.ThemedColors

// Nebula: the app list and the widget picker in the settings pages' colours
// (Settings colors, the Settings style and its accent), wherever they open.
// As values, not resources: only the settings screen has those rewritten.
class PickerLook private constructor(val context: Context, settings: SettingsWindowPreview.Look) {
    val page = settings.page or OPAQUE
    val card = settings.card or OPAQUE
    val ink = settings.ink
    val muted = settings.muted
    val accent = settings.accent or OPAQUE

    // An open app's rows, and what is chosen, as an open settings group.
    val tinted = SettingsBlocks.tint(card, accent, 1f)
    val onAccent =
        if (ColorUtils.calculateContrast(Color.WHITE, accent) >= MIN_CONTRAST) Color.WHITE else Styles.DARK_TEXT
    private val divider = settings.divider

    // A menu over the pages, a touch lighter than the cards it opens on.
    val menu: ResolvedSurface
        get() = ResolvedSurface(ColorUtils.blendARGB(card, Color.WHITE, MENU_LIFT), ink, accent, cornerRadiiDp = null)

    fun plate(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = context.dp(radiusDp).toFloat()
    }

    // A row's slice of its card, as SettingsGroupDecoration draws them: the
    // ends rounded, and a hairline over a row that needs one.
    fun row(first: Boolean, last: Boolean, fill: Int, lined: Boolean): Drawable {
        val radius = context.dp(CARD_RADIUS_DP).toFloat()
        val top = if (first) radius else 0f
        val bottom = if (last) radius else 0f
        val plate = GradientDrawable().apply {
            setColor(fill)
            cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
        }
        if (!lined) return plate
        return LayerDrawable(arrayOf(plate, divider.toDrawable())).apply {
            setLayerGravity(1, Gravity.TOP or Gravity.FILL_HORIZONTAL)
            setLayerHeight(1, context.resources.getDimensionPixelSize(R.dimen.divider_thin).coerceAtLeast(1))
            setLayerInsetLeft(1, context.dp(DIVIDER_SIDE_DP))
            setLayerInsetRight(1, context.dp(DIVIDER_SIDE_DP))
        }
    }

    // A search pill, as the settings pages'.
    fun search(field: EditText) {
        field.setTextColor(ink)
        field.setHintTextColor(muted)
        TextViewCompat.setCompoundDrawableTintList(field, ColorStateList.valueOf(muted))
        val start = field.paddingStart
        val end = field.paddingEnd
        field.background = plate(card, SEARCH_RADIUS_DP)
        field.setPaddingRelative(start, 0, end, 0)
    }

    // After setContentView, which builds the sheet's frame. A tint, since
    // Material gives the frame its plate only in the first layout: there is
    // none to colour yet, and the tint is put on it when it comes.
    fun sheet(dialog: BottomSheetDialog) {
        dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.backgroundTintList = ColorStateList.valueOf(page)
        dialog.window?.navigationBarColor = page
    }

    companion object {
        fun of(context: Context, prefs: LauncherPrefs) =
            PickerLook(context, SettingsWindowPreview.look(context, prefs, ThemedColors.isNight(context)))

        private const val OPAQUE = 0xFF shl 24
        private const val MIN_CONTRAST = 3.0
        private const val MENU_LIFT = 0.06f
        private const val CARD_RADIUS_DP = 20
        private const val DIVIDER_SIDE_DP = 20
        private const val SEARCH_RADIUS_DP = 26
    }
}
