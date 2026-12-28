package com.supernova.launcher.modes

import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.ContrastRatio
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// What the list's rows are drawn with, worked out once for a set of prefs.
class ListLook(context: Context, prefs: LauncherPrefs) {
    val list: HomeList = HomeScreens.list(prefs)

    private val surfaces = Styles.resolve(context, prefs)
    val panel: ResolvedSurface? = surfaces.of(SurfaceId.LIST_PANEL).takeIf { list.panel }
    val container: ResolvedSurface? = surfaces.of(SurfaceId.LIST_APPS).takeIf { list.container }

    // What is read on the wallpaper, or on the whole list's background, and
    // on what the apps stand on, where no colour is picked. Bare on the
    // wallpaper, dark on a pale one as the home labels are.
    val ink: Int = panel?.text ?: com.supernova.launcher.ui.WallpaperLabels.ink(context, prefs)
    private val appInk: Int = container?.text ?: ink
    val font: Typeface = if (list.font.isEmpty()) {
        LabelStyler.typeface(prefs, LabelContext.DESKTOP)
    } else {
        LabelStyler.typefaceFor(LabelFont.fromName(list.font))
    }
    fun color(own: String): Int = LabelStyler.parseColor(own, appInk)
}

// An app or a folder: its icon, then its name beside it, or under it as a tile.
class AppRow(context: Context) : LinearLayout(context) {

    val icon = ImageView(context)

    // What it stands for, for a press found on it.
    var shown: ListRow? = null
    private val name = TextView(context)

    init {
        setBackgroundResource(R.drawable.bg_list_row)
        icon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        name.maxLines = 1
        name.ellipsize = TextUtils.TruncateAt.END
        addView(icon)
        addView(name, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    // indent: an app in an open folder stands in from it.
    fun wear(look: ListLook, rows: AppRowLook, label: String, indent: Boolean = false) {
        dress(look, rows, label)
        orientation = HORIZONTAL
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        val between = dp(rows.gap) / 2
        setPadding(if (indent) dp(INDENT_DP) else 0, between, 0, between)
        minimumHeight = dp(MIN_HEIGHT_DP) + between * 2
        name.setPaddingRelative(if (rows.icons) dp(NAME_GAP_DP) else 0, 0, 0, 0)
    }

    fun wearTile(look: ListLook, tile: AppRowLook, label: String) {
        dress(look, tile, label)
        orientation = VERTICAL
        gravity = Gravity.CENTER
        val between = dp(tile.gap) / 2
        setPadding(dp(TILE_SIDE_DP), between, dp(TILE_SIDE_DP), between)
        minimumHeight = dp(MIN_HEIGHT_DP) + between * 2
        name.setPaddingRelative(0, if (tile.icons) dp(TILE_NAME_GAP_DP) else 0, 0, 0)
    }

    private fun dress(look: ListLook, rows: AppRowLook, label: String) {
        icon.isVisible = rows.icons
        icon.layoutParams = LayoutParams(dp(rows.iconSize), dp(rows.iconSize))
        name.isVisible = rows.showsNames
        name.text = label
        name.typeface = look.font
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, rows.textSize.toFloat())
        name.setTextColor(look.color(rows.color))
        name.shade(look.list.textShadow)
        contentDescription = label
    }

    companion object {
        private const val MIN_HEIGHT_DP = 44
        private const val TILE_NAME_GAP_DP = 6
        private const val TILE_SIDE_DP = 4
        private const val INDENT_DP = 24
        private const val NAME_GAP_DP = 16

        // Measured, as a letter is (LetterRow.heightOf): added up anywhere else it
        // came out a pixel off the row itself, and a letter's apps are many.
        // favorite: one of the favorites, which have a look of their own.
        fun heightOf(context: Context, look: ListLook, favorite: Boolean = false): Int = AppRow(context).run {
            val apps = if (favorite) look.list.favoritesLook else look.list.appsLook
            val grid = if (favorite) look.list.favoriteGrid else look.list.grid
            if (grid) wearTile(look, apps, "A") else wear(look, apps, "A")
            measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            measuredHeight
        }
    }
}

// A letter over its apps.
class LetterRow(context: Context) : AppCompatTextView(context) {

    init {
        isAllCaps = true
        setPadding(0, dp(TOP_DP), 0, dp(BOTTOM_DP))
        // A heading, so a screen reader can go from letter to letter.
        androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
    }

    fun wear(look: ListLook, label: String) {
        text = label
        gravity = Gravity.START
        setTextSize(TypedValue.COMPLEX_UNIT_SP, look.list.headingSp.toFloat())
        setTypeface(look.font, Typeface.BOLD)
        setTextColor(look.color(look.list.letters.color))
        shade(look.list.textShadow)
    }

    companion object {
        private const val TOP_DP = 20
        private const val BOTTOM_DP = 4

        // Measured rather than worked out: the text's size, the font and the
        // phone's own text size all have a say in it.
        fun heightOf(context: Context, look: ListLook): Int = LetterRow(context).run {
            wear(look, "A")
            measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            measuredHeight
        }
    }
}

internal fun rowParams() =
    ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

// Only light text: round dark text, on a light background, it is a smudge.
private fun TextView.shade(on: Boolean) =
    if (on && ContrastRatio.isLight(currentTextColor)) {
        com.supernova.launcher.ui.LabelShadow.layer(this, dp(SHADOW_DP), dp(1f), SHADOW)
    } else {
        setShadowLayer(0f, 0f, 0f, 0)
    }

private const val SHADOW_DP = 3f
private const val SHADOW = 0x99000000.toInt()
