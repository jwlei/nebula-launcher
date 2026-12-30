package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.modes.EditAction
import com.jwlei.nebula.modes.EditBar
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editHomeScreens

// Nebula: edit mode's buttons dragged into order, from its settings page,
// whose preview over the sheet follows each drop. The top row is the bar's
// first button. Each move is stored as it is made.
internal object EditOrderSheet {

    fun show(context: Context, viewModel: LauncherViewModel) = OrderRows.show(context, viewModel, R.string.edit_order) {
        // Kept here: what a move stores comes back only once it is written.
        var bar = EditBar.of(viewModel.state.value.prefs)
        OrderRows(it, EditAction::label, EditAction::icon) { action, to ->
            bar = bar.withMoved(action, to)
            viewModel.editHomeScreens { prefs -> EditBar.edited(prefs) { copy(order = bar.order) } }
            bar.actions
        }.draw(bar.actions)
    }
}
