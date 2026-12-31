package com.jwlei.nebula.ui

import android.widget.Toast
import com.jwlei.nebula.R

// A tapped add (Add to Home, Move to Home, a tapped widget or shortcut row):
// the page given, else the next page with room, else a new page, which is
// said when it isn't the page given. A drop keeps its own cell and isn't
// placed through here. False, with a message, when there is no room anywhere.
object TappedPlacement {

    fun place(
        viewModel: LauncherViewModel,
        page: Int,
        spanX: Int = 1,
        spanY: Int = 1,
        add: (LauncherViewModel.FreeSpot) -> Unit
    ): Boolean {
        val context = viewModel.getApplication<android.app.Application>()
        val spot = find(viewModel, page, spanX, spanY)
        if (spot != null) {
            add(spot)
            if (spot.page != page) {
                val said = context.getString(R.string.added_to_page, spot.page + 1)
                PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
            }
        }
        return spot != null
    }

    // Nebula: the place alone, for one that says itself where it went. Null,
    // with the same messages, when there is none.
    fun find(viewModel: LauncherViewModel, page: Int, spanX: Int = 1, spanY: Int = 1): LauncherViewModel.FreeSpot? {
        val context = viewModel.getApplication<android.app.Application>()
        val locked = DesktopLock.refused(context, viewModel)
        val spot = if (locked) null else viewModel.freeSpotFrom(page, spanX, spanY)
        if (!locked && spot == null) PillToast.makeText(context, R.string.no_room_anywhere, Toast.LENGTH_SHORT).show()
        return spot
    }
}
