package com.jwlei.nebula.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import kotlinx.serialization.Serializable
import kotlin.math.ceil

// Nebula: which side of its icon an app's label is on in an open folder (#68).
@Serializable(with = FolderLabelAt.Names::class)
enum class FolderLabelAt {
    BELOW,
    ABOVE,
    LEFT,
    RIGHT;

    // On the icon's own line, which takes a wider cell.
    val beside: Boolean get() = this == LEFT || this == RIGHT

    // How the tiles of one row stand, so that their icons are level whatever
    // their labels' lines.
    val rowGravity: Int
        get() = when (this) {
            BELOW -> Gravity.TOP
            ABOVE -> Gravity.BOTTOM
            LEFT, RIGHT -> Gravity.CENTER_VERTICAL
        }

    // Lays out an app's tile, its icon and its label. Every part is set
    // outright: an open folder's tiles come from a pool (FolderParts). After
    // LabelStyler, which moves a label in the lines it keeps room for.
    fun dress(tile: LinearLayout) {
        val label = tile.children.first { it is TextView } as TextView
        val icon = tile.children.first { it !== label }
        val labelFirst = this == ABOVE || this == LEFT
        if ((tile.getChildAt(0) === label) != labelFirst) {
            tile.removeView(label)
            tile.addView(label, if (labelFirst) 0 else 1)
        }
        tile.orientation = if (beside) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        tile.gravity = rowGravity or when (this) {
            LEFT -> Gravity.RIGHT
            RIGHT -> Gravity.LEFT
            BELOW, ABOVE -> Gravity.CENTER_HORIZONTAL
        }
        placeLabel(label)
        // The settings preview's icon is as wide as its tile; one of a set
        // width keeps it.
        if (icon.layoutParams.width < 0) {
            icon.layoutParams.width =
                if (beside) ViewGroup.LayoutParams.WRAP_CONTENT else ViewGroup.LayoutParams.MATCH_PARENT
        }
        tile.requestLayout()
    }

    private fun placeLabel(label: TextView) {
        val over = label.resources.getDimensionPixelSize(R.dimen.icon_label_gap)
        val aside = label.context.dp(GAP_DP)
        label.layoutParams = (label.layoutParams as LinearLayout.LayoutParams).apply {
            width = if (beside) 0 else ViewGroup.LayoutParams.MATCH_PARENT
            weight = if (beside) 1f else 0f
            setMargins(
                if (this@FolderLabelAt == RIGHT) aside else 0,
                if (this@FolderLabelAt == BELOW) over else 0,
                if (this@FolderLabelAt == LEFT) aside else 0,
                if (this@FolderLabelAt == ABOVE) over else 0
            )
        }
        label.gravity = when (this) {
            LEFT -> Gravity.RIGHT or Gravity.CENTER_VERTICAL
            RIGHT -> Gravity.LEFT or Gravity.CENTER_VERTICAL
            // Room kept for a second line is on the far side of the icon.
            BELOW -> Gravity.CENTER_HORIZONTAL or Gravity.TOP
            ABOVE -> Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
        }
    }

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<FolderLabelAt>("FolderLabelAt", entries, BELOW)

    companion object {
        private const val GAP_DP = 8

        // As the folder's apps are drawn: with no labels, none is beside.
        fun of(prefs: LauncherPrefs): FolderLabelAt =
            if (prefs.folders.folderLabels) prefs.folders.folderLabelAt else BELOW
    }
}

// Nebula: the size of an open folder's tiles, which its columns go by.
data class FolderTile(val iconScale: Float, val labelAt: FolderLabelAt = FolderLabelAt.BELOW) {

    // A member's icon box grows with the folder's icon size
    // (FolderMemberAdapter), so its cell grows with it, as the drawer's
    // automatic cell does; a smaller icon keeps the base cell for its label.
    // A label beside the icon has a width of its own.
    fun widthPx(context: Context): Int = cellPx(context, CELL_WIDTH_DP, LABEL_WIDTH_DP)

    // The narrowest a member's cell gets on Auto.
    fun narrowestPx(context: Context): Int = cellPx(context, MIN_CELL_WIDTH_DP, MIN_LABEL_WIDTH_DP)

    private fun cellPx(context: Context, cellDp: Int, labelDp: Int): Int {
        val scale = iconScale.coerceAtLeast(1f)
        return if (labelAt.beside) {
            (context.dp(ICON_DP) * scale).toInt() + context.dp(labelDp)
        } else {
            (context.dp(cellDp) * scale).toInt()
        }
    }

    companion object {
        // Member tile width at the base icon size: the 48dp icon plus room
        // for a one-line 12sp label.
        private const val CELL_WIDTH_DP = 76
        private const val MIN_CELL_WIDTH_DP = 64

        private const val ICON_DP = 48
        private const val LABEL_WIDTH_DP = 136
        private const val MIN_LABEL_WIDTH_DP = 80

        // Auto with labels beside the icons is a list: another column once it
        // has more rows than these.
        private const val ROWS_UPRIGHT = 6
        private const val ROWS_ON_SIDE = 3

        fun of(prefs: LauncherPrefs): FolderTile = FolderTile(FolderLooks.iconScale(prefs), FolderLabelAt.of(prefs))

        // The columns with labels beside the icons. set: the folder's, 0 for
        // Auto. fits: what the screen has room for, which a set number is held
        // to as well: narrower, and the labels are gone.
        fun besideColumns(set: Int, count: Int, fits: Int, upright: Boolean): Int {
            val rows = if (upright) ROWS_UPRIGHT else ROWS_ON_SIDE
            val wanted = if (set > 0) set else ceil(count / rows.toFloat()).toInt()
            return wanted.coerceIn(1, fits.coerceAtLeast(1))
        }
    }
}
