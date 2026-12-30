package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerAppsRoom
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: the room round the app drawer's apps, in a fold as the home screen's
// (HomeRoomRows): at the sides, then down the screen over the apps and under
// them (DrawerAppsRoom), with the search bar's distance from its end of the screen
// at that end (SearchBarRooms.drawerAbove, drawerBelow).
internal class DrawerRoomRows(private val context: Context, private val viewModel: LauncherViewModel) {

    fun fold(aboveBar: SettingItem, belowBar: SettingItem): List<SettingItem> = SettingsFold.of(
        R.string.home_spacing,
        summary = {
            SettingsFold.named(
                context,
                R.string.spacing_side to it.drawer.drawerPaddingH,
                R.string.tab_bar_top to it.drawer.drawerPaddingV,
                R.string.tab_bar_bottom to DrawerAppsRoom.bottom(it)
            )
        },
        rows = listOf(sides, aboveBar, top, bottom, belowBar)
    )

    private val sides = SettingItem.Slider(
        R.string.home_room_sides, min = 0, max = DrawerAppsRoom.MAX_DP,
        get = { it.drawer.drawerPaddingH },
        set = { viewModel.set(Pref.drawerPaddingH, it) },
        display = ::inDp,
        preview = { p, v -> p.withDrawer { copy(drawerPaddingH = v) } },
        measure = Measure.DRAWER_SIDES
    ).searchableBy(R.string.drawer_padding_h)

    private val top = SettingItem.Slider(
        R.string.drawer_room_top, min = 0, max = DrawerAppsRoom.MAX_DP,
        get = { it.drawer.drawerPaddingV },
        set = { write(DrawerAppsRoom.withTop(viewModel.state.value.prefs, it)) },
        display = ::inDp,
        preview = DrawerAppsRoom::withTop,
        measure = Measure.DRAWER_TOP
    ).searchableBy(R.string.drawer_padding_v)

    // One that only follows the one above is no change (RoomUnder).
    private val bottom = SettingItem.Slider(
        R.string.drawer_room_bottom, min = 0, max = DrawerAppsRoom.MAX_DP,
        get = DrawerAppsRoom::bottom,
        set = { write(DrawerAppsRoom.withBottom(viewModel.state.value.prefs, it)) },
        display = ::inDp,
        preview = DrawerAppsRoom::withBottom,
        measure = Measure.DRAWER_BOTTOM
    ).resettable(
        RowReset.of(DrawerAppsRoom.reset::own) { write(DrawerAppsRoom.reset.withOwn(viewModel.state.value.prefs, it)) }
    ).apply { movedBy = DrawerAppsRoom.reset::following }.searchableBy(R.string.drawer_padding_v)

    private fun inDp(dp: Int): String = context.getString(R.string.padding_dp_value, dp)

    // The one over the apps moves with the one under them held where it is.
    private fun write(next: LauncherPrefs) = viewModel.setAll(
        listOf(
            PrefWrite(Pref.drawerPaddingV, next.drawer.drawerPaddingV),
            PrefWrite(Pref.drawerPaddingBottom, next.drawer.drawerPaddingBottom)
        )
    )
}
