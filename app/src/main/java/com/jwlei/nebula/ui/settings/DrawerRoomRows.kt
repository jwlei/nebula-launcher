package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerAppsRoom
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.DrawerStack
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: every distance down the app drawer, in a fold as the home screen's
// (HomeRoomRows). One rule for all of them: over and under the apps is the
// room next to the apps, whatever is there, and each bar has the room on its
// far side (DrawerAppsRoom, SearchBarRooms.drawerAbove and drawerBelow). A bar
// that isn't there has no row.
// tabs: whether the drawer has a tab bar now.
internal class DrawerRoomRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val tabs: (LauncherPrefs) -> Boolean
) {

    fun fold(aboveBar: SettingItem, belowBar: SettingItem): List<SettingItem> = SettingsFold.of(
        R.string.home_spacing,
        summary = {
            val room = DrawerAppsRoom.of(it, tabs(it))
            SettingsFold.named(
                context,
                R.string.spacing_side to it.drawer.drawerPaddingH,
                R.string.tab_bar_top to room.over,
                R.string.tab_bar_bottom to room.under
            )
        },
        // As they stand down the drawer now (DrawerStack).
        rows = listOf(
            sides,
            aboveBar.standing(DrawerPiece.SEARCH),
            tabGap(atBottom = false).standing(DrawerPiece.TABS),
            top().standing(DrawerPiece.APPS),
            bottom().standing(DrawerPiece.APPS, under = true),
            belowDock.standing(DrawerPiece.DOCK),
            tabGap(atBottom = true).standing(DrawerPiece.TABS),
            belowBar.standing(DrawerPiece.SEARCH)
        )
    )

    // The one outside the tab bar and, where the bar is next to the apps, the
    // one between the two, for links from its page.
    fun byTabs(): List<SettingItem> = listOf(
        tabGap(atBottom = false), top().hiddenWhen { apart(it, atBottom = false) },
        bottom().hiddenWhen { apart(it, atBottom = true) }, tabGap(atBottom = true)
    )

    private fun apart(prefs: LauncherPrefs, atBottom: Boolean): SettingItem.HiddenBy? {
        val shown = DrawerStack.shown(prefs)
        val beside = shown.indexOf(DrawerPiece.TABS) - shown.indexOf(DrawerPiece.APPS) == if (atBottom) 1 else -1
        return tabsHidden(prefs, tabs(prefs), atBottom) ?: DrawerBarOrderRow.hides(!beside)
    }

    private val sides = SettingItem.Slider(
        R.string.home_room_sides, min = 0, max = DrawerAppsRoom.MAX_DP,
        get = { it.drawer.drawerPaddingH },
        set = { viewModel.set(Pref.drawerPaddingH, it) },
        display = ::inDp,
        preview = { p, v -> p.withDrawer { copy(drawerPaddingH = v) } },
        measure = Measure.DRAWER_SIDES
    ).searchableBy(R.string.drawer_padding_h)

    private fun top(): SettingItem = slider(
        R.string.drawer_room_top, Measure.DRAWER_TOP, { DrawerAppsRoom.of(it, tabs(it)).over }
    ) { p, v -> DrawerAppsRoom.withOver(p, tabs(p), v) }.searchableBy(R.string.drawer_padding_v)

    // One that only follows the one above is no change (RoomUnder).
    private fun bottom(): SettingItem = slider(
        R.string.drawer_room_bottom, Measure.DRAWER_BOTTOM, { DrawerAppsRoom.of(it, tabs(it)).under }
    ) { p, v -> DrawerAppsRoom.withUnder(p, tabs(p), v) }.resettable(
        RowReset.of(DrawerAppsRoom.reset::own) { write(DrawerAppsRoom.reset.withOwn(viewModel.state.value.prefs, it)) }
    ).apply { movedBy = DrawerAppsRoom.reset::following }.searchableBy(R.string.drawer_padding_v)

    // The one of the two at the end the bar is at.
    private fun tabGap(atBottom: Boolean): SettingItem =
        slider(
            if (atBottom) R.string.drawer_room_below_tabs else R.string.drawer_room_above_tabs,
            Measure.DRAWER_TABS, { DrawerAppsRoom.of(it, tabs(it)).tabs }, DrawerAppsRoom::withTabs
        ).hiddenWhen { tabsHidden(it, tabs(it), atBottom) }.searchableBy(R.string.drawer_bar_gap_keywords)

    // The dock's bottom margin; its page leads here.
    val belowDock: SettingItem = SettingItem.Slider(
        R.string.home_room_below_dock, min = 0, max = DrawerDockSettings.ROOM_MAX,
        get = { DrawerDockSpacing.room(it).marginBottom.coerceIn(0, DrawerDockSettings.ROOM_MAX) },
        set = { viewModel.set(Pref.styleConfig, withDockGap(viewModel.state.value.prefs, it).colors.styleConfig) },
        display = ::inDp,
        preview = ::withDockGap,
        measure = Measure.DRAWER_DOCK
    ).hiddenWhen { needsOn(R.string.drawer_dock_show, !DrawerExtras.of(it).dock.enabled, R.string.drawer_dock) }
        .searchableBy(R.string.drawer_bar_gap_keywords)

    private fun withDockGap(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        SurfaceSpacing.with(prefs, SurfaceId.DRAWER_DOCK) { it.copy(marginBottom = dp) }

    private fun slider(
        @StringRes title: Int,
        measure: Measure,
        get: (LauncherPrefs) -> Int,
        with: (LauncherPrefs, Int) -> LauncherPrefs
    ): SettingItem = SettingItem.Slider(
        title, min = 0, max = DrawerAppsRoom.MAX_DP,
        get = get,
        set = { write(with(viewModel.state.value.prefs, it)) },
        display = ::inDp,
        preview = with,
        measure = measure
    )

    private fun inDp(dp: Int): String = context.getString(R.string.padding_dp_value, dp)

    // One slider may move the other two with it, held where they are drawn.
    private fun write(next: LauncherPrefs) = viewModel.setAll(
        listOf(
            PrefWrite(Pref.drawerPaddingV, next.drawer.drawerPaddingV),
            PrefWrite(Pref.drawerPaddingBottom, next.drawer.drawerPaddingBottom),
            PrefWrite(Pref.drawerTabGap, next.drawer.drawerTabGap)
        )
    )

    internal companion object {
        // under: the later of a piece's two rows.
        private fun SettingItem.standing(piece: DrawerPiece, under: Boolean = false): SettingItem = apply {
            standsAt = { DrawerStack.of(it).indexOf(piece) * 2 + if (under) 1 else 0 }
        }

        // Why a row about a tab bar at that end isn't there.
        fun tabsHidden(prefs: LauncherPrefs, tabs: Boolean, atBottom: Boolean): SettingItem.HiddenBy? =
            needsOn(R.string.drawer_tab_bar_shown, !tabs, TabBarPage.TITLE)
                ?: DrawerBarOrderRow.hides(DrawerSearchRow.tabsAtBottom(prefs) != atBottom)
    }
}
