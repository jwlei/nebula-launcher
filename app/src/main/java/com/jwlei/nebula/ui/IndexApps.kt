package com.jwlei.nebula.ui

import com.jwlei.nebula.data.GridLimits
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

// Nebula: how a letter's apps are set out in Search by index: the drawer's
// settings, kept for the index (Spacing.apps, as LauncherPrefs has no room).
// Columns and rows at 0 are Auto, the icon size is a percent, the padding in
// dp. Its labels' look is LabelConfig.index.
@Serializable
data class IndexApps(
    // Off: set out as the drawer is, and the rest kept for the next time.
    val own: Boolean = false,
    val style: DrawerStyle = DrawerStyle.VERTICAL_GRID,
    val sort: DrawerSort = DrawerSort.ALPHA,
    val columns: Int = 0,
    val rows: Int = 0,
    val iconSize: Int = 100,
    val paddingH: Int = 0,
    val paddingV: Int = 0,
    val labels: Boolean = true,
    // Before Even row spacing was Icons and labels' with a page's Custom
    // labels over it: read once more by EvenRowsMove, and no longer set.
    val evenRows: Boolean = false,
    // The order of the apps under a letter, own layout or not; null until it is
    // picked (letterOrder). first: how many rows go first where it is by use or
    // date (LetterGroups); line: a thin line after those (RestLine).
    val letterSort: DrawerSort? = null,
    val first: Int = LetterGroups.ALL,
    val line: Boolean = true
) {

    // The prefs with these in the drawer's place, so whatever sets out or
    // draws the drawer's apps does the same for a letter's.
    fun over(prefs: LauncherPrefs): LauncherPrefs {
        val looks = LabelConfig.decode(prefs.labels.labelConfig)
        return prefs
            .withDrawer {
                copy(
                    drawerStyle = style,
                    drawerSort = sort,
                    drawerColumns = columns.coerceIn(0, GridLimits.DRAWER_COLUMNS_WIDE),
                    drawerRows = rows.coerceIn(0, GridLimits.DRAWER_ROWS_BIG),
                    drawerMatchDesktop = false,
                    drawerIconScale = iconSize.coerceIn(ICON_MIN, ICON_MAX) / PERCENT,
                    drawerPaddingH = paddingH.coerceIn(0, PADDING_MAX),
                    drawerPaddingV = paddingV.coerceIn(0, PADDING_MAX),
                    // One value for both ends here.
                    drawerPaddingBottom = DrawerAppsRoom.UNSET,
                    drawerLabels = labels
                )
            }
            .withLabels {
                copy(labelConfig = looks.with(LabelContext.DRAWER, looks.stored(LabelContext.INDEX)).encode())
            }
    }

    companion object {
        // The drawer's: a cell is never narrower than it is at 100%.
        const val ICON_MIN = Pref.ICON_PERCENT_MIN
        const val ICON_MAX = 200
        const val PADDING_MAX = 48
        private const val PERCENT = 100f

        // As stored, whether or not it is in use: for the settings rows.
        fun stored(prefs: LauncherPrefs): IndexApps = SurfaceSpacing.of(prefs, SurfaceId.INDEX).apps ?: IndexApps()

        // Null while a letter's apps are set out as the drawer's.
        fun of(prefs: LauncherPrefs): IndexApps? = stored(prefs).takeIf { it.own }

        // As picked, else as before there was a choice: their own layout's order
        // or the drawer's. One dragged in the drawer is none of the index's.
        fun letterOrder(prefs: LauncherPrefs): DrawerSort {
            val set = stored(prefs)
            val order = set.letterSort ?: if (set.own) set.sort else prefs.drawer.drawerSort
            return if (order == DrawerSort.CUSTOM) DrawerSort.ALPHA else order
        }

        // The prefs a letter's apps are drawn with, for a preview: their own
        // layout, or the drawer's with its labels.
        fun look(prefs: LauncherPrefs): LauncherPrefs {
            of(prefs)?.let { return it.over(prefs) }
            val labels = LabelConfig.decode(prefs.labels.labelConfig)
            val drawers = labels.with(LabelContext.INDEX, labels.stored(LabelContext.DRAWER))
            return fromDrawer(prefs).over(prefs.withLabels { copy(labelConfig = drawers.encode()) })
        }

        fun with(prefs: LauncherPrefs, change: IndexApps.() -> IndexApps): LauncherPrefs =
            SurfaceSpacing.with(prefs, SurfaceId.INDEX) { it.copy(apps = stored(prefs).change()) }

        // On for the first time, it starts from how the drawer is set, so
        // little moves. Not its rows: those share out the whole drawer.
        // Nebula: fresh starts it so whatever it kept (OverrideStart). The
        // order picked under a letter is no part of the layout: it stays.
        fun withOwn(prefs: LauncherPrefs, on: Boolean, fresh: Boolean = false): LauncherPrefs {
            if (!on || (!fresh && hasLayout(prefs))) return with(prefs) { copy(own = on) }
            val looks = LabelConfig.decode(prefs.labels.labelConfig)
            val labels = looks.with(LabelContext.INDEX, looks.stored(LabelContext.DRAWER))
            return with(
                prefs.withLabels { copy(labelConfig = labels.encode()) }
            ) { fromDrawer(prefs).orderedAs(stored(prefs)) }
        }

        // With the other's order under a letter.
        private fun IndexApps.orderedAs(other: IndexApps): IndexApps =
            copy(letterSort = other.letterSort, first = other.first, line = other.line)

        // Whether there is a layout or labels of its own to go back to. With
        // only an order picked under a letter, stored beside it, there is not.
        private fun hasLayout(prefs: LauncherPrefs): Boolean {
            val layout = SurfaceSpacing.of(prefs, SurfaceId.INDEX).apps?.orderedAs(IndexApps())
            val labels = LabelConfig.decode(prefs.labels.labelConfig).stored(LabelContext.INDEX)
            return layout != null && (layout != IndexApps() || !labels.isEmpty())
        }

        private fun fromDrawer(prefs: LauncherPrefs) = IndexApps(
            own = true,
            // A letter's few apps have no pages.
            style = prefs.drawer.drawerStyle.takeIf { it == DrawerStyle.VERTICAL_LIST } ?: DrawerStyle.VERTICAL_GRID,
            sort = prefs.drawer.drawerSort,
            columns = prefs.drawer.drawerColumns,
            iconSize = (
                (if (prefs.drawer.drawerMatchDesktop) prefs.icons.iconScale else prefs.drawer.drawerIconScale) * PERCENT
            )
                .roundToInt(),
            paddingH = prefs.drawer.drawerPaddingH,
            labels = prefs.drawer.drawerLabels
        )

        // The columns for a list `width` wide, as the drawer counts its own:
        // Auto from the width a cell needs, a set number as it is, and in
        // landscape (portraitWidth given) as many more as keep a cell's size.
        fun columns(
            set: Int, width: Int, minCell: Int, portraitWidth: Int? = null, most: Int = DrawerColumns.MAX_COLUMNS
        ): Int = when {
            set <= 0 -> (width / minCell.coerceAtLeast(1)).coerceAtLeast(DrawerColumns.MIN_AUTO_COLUMNS)
            portraitWidth == null -> set
            else -> (width * set / portraitWidth.coerceAtLeast(1).toFloat()).roundToInt()
                .coerceIn(set, maxOf(set, most))
        }
    }
}
