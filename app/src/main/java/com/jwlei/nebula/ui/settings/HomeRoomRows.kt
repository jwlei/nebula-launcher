package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.ui.GridRoom
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: the room round the home screen's grid, in a fold: at the sides, over
// it, and under it to the dock or the search bar (GridRoom). more: the rows
// that go on down the screen from there (HomeChromeRows).
internal class HomeRoomRows(private val context: Context, private val viewModel: LauncherViewModel) {

    fun fold(more: List<SettingItem> = emptyList()): List<SettingItem> = SettingsFold.of(
        R.string.home_spacing,
        summary = {
            SettingsFold.named(
                context,
                R.string.spacing_side to it.home.desktopPaddingH,
                R.string.tab_bar_top to it.home.desktopPaddingV,
                R.string.tab_bar_bottom to GridRoom.bottom(it)
            )
        },
        rows = listOf(sides, top, bottom) + more
    )

    private val sides = SettingItem.Slider(
        R.string.home_room_sides, min = 0, max = GridRoom.MAX_DP,
        get = { it.home.desktopPaddingH },
        set = { viewModel.set(Pref.desktopPaddingH, it) },
        display = ::inDp,
        preview = { p, v -> p.withHome { copy(desktopPaddingH = v) } },
        measure = Measure.GRID_SIDES
    )

    private val top = SettingItem.Slider(
        R.string.home_room_top, min = 0, max = GridRoom.MAX_DP,
        get = { it.home.desktopPaddingV },
        set = { write(GridRoom.withTop(viewModel.state.value.prefs, it)) },
        display = ::inDp,
        preview = GridRoom::withTop,
        measure = Measure.GRID_TOP
    )

    // Reset by what it is without the search bar, which moves its number while
    // it is unset; one that only follows the top is no change (RoomUnder).
    private val bottom = SettingItem.Slider(
        R.string.home_room_bottom, min = 0, max = GridRoom.MAX_DP,
        get = GridRoom::bottom,
        set = { write(GridRoom.withBottom(viewModel.state.value.prefs, it)) },
        display = ::inDp,
        preview = GridRoom::withBottom,
        note = { context.getString(R.string.home_room_bottom_note) },
        measure = Measure.GRID_BOTTOM
    ).apply { maxBy = GridRoom::bottomMax }
        .resettable(
            RowReset.of(GridRoom.reset::own) { write(GridRoom.reset.withOwn(viewModel.state.value.prefs, it)) }
        ).apply { movedBy = GridRoom.reset::following }

    private fun inDp(dp: Int): String = context.getString(R.string.padding_dp_value, dp)

    // The top moves with the bottom held where it is, so both are written.
    private fun write(next: LauncherPrefs) = viewModel.setAll(
        listOf(
            PrefWrite(Pref.desktopPaddingV, next.home.desktopPaddingV),
            PrefWrite(Pref.desktopPaddingBottom, next.home.desktopPaddingBottom)
        )
    )
}
