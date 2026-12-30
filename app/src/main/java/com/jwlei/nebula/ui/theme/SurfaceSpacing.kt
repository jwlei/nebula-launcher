package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.BarWidth
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.IndexFill
import kotlinx.serialization.Serializable

// Nebula: room in and around a surface, in dp (StyleConfig.spacing): what the
// settings had no value for. Null is the surface's default, or the pref that
// held both sides before they could differ.
@Serializable
data class Spacing(
    val paddingBottom: Int? = null,
    val marginBottom: Int? = null,
    val marginSide: Int? = null,
    // Between Search by index's letters, and between the dock's rows.
    val gap: Int? = null,
    // Search by index's: whether a letter's apps get the letters' own room,
    // and where in it they start.
    val fixedSize: Boolean? = null,
    val fill: IndexFill? = null,
    // And whether its numbers share one button: no room, but the index's
    // own, and kept with the rest of it.
    val numbersTogether: Boolean? = null,
    // How its apps are set out, once not as the drawer's (IndexApps), and
    // whether the hidden ones are always among them.
    val apps: IndexApps? = null,
    val alwaysHidden: Boolean? = null,
    // The dock's: the corners of its pill (DockPill), null for fully round.
    val pillRadius: Int? = null,
    // The dock's background, apart from its icons (DockFrame): its gap to
    // the screen's sides. How far it reached above and below them is
    // retired: read once more by DockPaddingMove, and no longer set.
    val bgMarginSide: Int? = null,
    val bgPaddingTop: Int? = null,
    val bgPaddingBottom: Int? = null,
    // Whether it keeps its bottom margin as wide as the screen too: set as
    // Width moves. Unset, as wide as that it rests on the navigation bar,
    // which is how one from before stays as it was (DockWidth.rests).
    val bgFloats: Boolean? = null,
    // Nebula: the room every surface built on the template has
    // (SurfaceTemplate), with marginBottom, marginSide and paddingBottom
    // above: out from its edges, and in from them to what it holds.
    val marginTop: Int? = null,
    val paddingTop: Int? = null,
    val paddingSide: Int? = null
)

// Reads a surface's spacing, defaults filled in, and puts one back. Here, not
// as prefs: LauncherPrefs has no room for another field.
object SurfaceSpacing {

    const val PADDING_MIN = -16
    const val PADDING_MAX = 48
    const val MARGIN_MAX = 96

    // The most a side margin set by a Width is read as: a tablet's bars go
    // further in than a margin slider does, each as far as its screen has room
    // for (BarWidth.drawn).
    const val SIDE_LIMIT = 480
    private const val INDEX_SIDE = 24
    private const val INDEX_FOOT = 16
    private const val INDEX_GAP = 12
    private const val INDEX_ROW_GAP = 16
    const val BAR_SIDE = 16

    fun of(prefs: LauncherPrefs, surface: SurfaceId): Spacing =
        StyleConfig.decode(prefs.colors.styleConfig).spacing[surface] ?: Spacing()

    fun with(prefs: LauncherPrefs, surface: SurfaceId, change: (Spacing) -> Spacing): LauncherPrefs {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        val changed = change(of(prefs, surface))
        val spacing = if (changed == Spacing()) config.spacing - surface else config.spacing + (surface to changed)
        return prefs.withColors { copy(styleConfig = config.copy(spacing = spacing).encode()) }
    }

    // The dock's top padding and side margin are the prefs that set both
    // before; moving one leaves the other where it is.
    fun dockBottomPadding(prefs: LauncherPrefs): Int =
        (of(prefs, SurfaceId.DOCK).paddingBottom ?: prefs.dock.dockPaddingV)
            .coerceIn(DockFrame.PADDING_MIN, PADDING_MAX)

    fun dockBottomMargin(prefs: LauncherPrefs): Int =
        (of(prefs, SurfaceId.DOCK).marginBottom ?: prefs.dock.dockMargin).coerceIn(0, MARGIN_MAX)

    fun withDockTopPadding(prefs: LauncherPrefs, dp: Int): LauncherPrefs {
        val bottom = dockBottomPadding(prefs)
        return with(prefs, SurfaceId.DOCK) { it.copy(paddingBottom = bottom) }.withDock { copy(dockPaddingV = dp) }
    }

    fun withDockSideMargin(prefs: LauncherPrefs, dp: Int): LauncherPrefs {
        val bottom = dockBottomMargin(prefs)
        return with(prefs, SurfaceId.DOCK) { it.copy(marginBottom = bottom) }.withDock { copy(dockMargin = dp) }
    }

    // Search by index: its sides, the room under it, and between its letters;
    // and whether a letter's apps keep the panel's size, and where they start.
    class Index(
        val side: Int,
        val foot: Int,
        val gap: Int,
        val rowGap: Int,
        val fixedSize: Boolean,
        val fill: IndexFill
    )

    // Nebula: what its Side and Bottom margin rows (SurfaceTemplate) read
    // while they are unset.
    val INDEX_UNSET = Spacing(marginSide = INDEX_SIDE, marginBottom = INDEX_FOOT)

    fun index(prefs: LauncherPrefs): Index {
        val set = of(prefs, SurfaceId.INDEX)
        fun dp(value: Int?, default: Int) = (value ?: default).coerceIn(0, MARGIN_MAX)
        return Index(
            dp(set.marginSide, INDEX_SIDE), dp(set.marginBottom, INDEX_FOOT),
            dp(set.gap, INDEX_GAP), dp(set.gap, INDEX_ROW_GAP),
            set.fixedSize ?: true, set.fill ?: IndexFill.TOP
        )
    }

    // Search by index: one # for every number, in place of a button each.
    fun numbersTogether(prefs: LauncherPrefs): Boolean = of(prefs, SurfaceId.INDEX).numbersTogether ?: false

    // Search by index: the hidden apps among the rest, with no hold (IndexReveal).
    fun alwaysFindsHidden(prefs: LauncherPrefs): Boolean = of(prefs, SurfaceId.INDEX).alwaysHidden ?: false

    // The home screen's search bar: its sides, on a screen so wide upright.
    fun barSide(prefs: LauncherPrefs, screenDp: Int): Int =
        BarWidth.homeBar(prefs, screenDp).drawn(of(prefs, SurfaceId.SEARCH_BAR).marginSide ?: BAR_SIDE)
}
