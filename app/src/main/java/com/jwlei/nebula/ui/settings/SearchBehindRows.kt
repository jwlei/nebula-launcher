package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.SearchBehind
import com.jwlei.nebula.ui.SearchWindowLook

// Nebula: the Search page's Behind the search window (ui/SearchBehind), after
// the window's style: the full-screen one leaves nothing of the home screen
// to see.
internal object SearchBehindRows {

    fun rows(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): List<SettingItem> =
        HomeBehindRows(context, viewModel, rows, SearchBehind).rows(
            R.string.search_behind, R.string.search_behind_dim_full, R.string.search_behind_blur_full
        ) { row, level ->
            row.waitsOn(R.string.search_window_mode) { !SearchWindowLook.mode(it).floats }.nested(level)
        }
}
