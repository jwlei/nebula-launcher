package com.supernova.launcher.ui.settings.groups

import android.content.Context
import android.view.LayoutInflater
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.databinding.SheetDockEntriesBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Nebula: Apps in the dock, from the Drawer dock page: the shared dock's
// entries, or with one dock per tab the All tab's, which has no page of its
// own to show them on. The card is a tab's page's (DockEntriesCard).
internal object DockEntriesSheet {

    fun show(context: Context, viewModel: LauncherViewModel) {
        val colors = SettingsContext.of(context, viewModel.state.value.prefs)
        val binding = SheetDockEntriesBinding.inflate(LayoutInflater.from(colors))
        val card = DockEntriesCard(binding.dockEntries, viewModel, DockCardInks.SHEET)
        val sheet = Sheets.open(colors)
        sheet.setContentView(binding.root)
        // Drawn again as the dock is stored, and once the apps it names are
        // loaded; nothing else, which would end a drag.
        sheet.lifecycleScope.launch {
            viewModel.state.map { it.prefs.drawerExtras to it.apps }.distinctUntilChanged()
                .collect { card.bind(null, hints(viewModel)) }
        }
        sheet.show()
    }

    private fun hints(viewModel: LauncherViewModel): List<Int> {
        val dock = DrawerExtras.of(viewModel.state.value.prefs).dock
        return listOfNotNull(
            R.string.drawer_dock_all_tab_hint.takeIf { dock.perTab },
            R.string.drawer_dock_entries_none.takeIf { dock.entriesFor(null).isEmpty() }
        )
    }
}
