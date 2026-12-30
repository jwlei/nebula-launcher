package com.jwlei.nebula.ui.settings

import android.content.Context
import android.view.LayoutInflater
import android.widget.TextView
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ViewArrangementRowsBinding
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: what stands down a screen dragged into order, a page of its own:
// that screen in small over the rows, drawn anew at each drop (ScreenPage). The
// home screen's order (HomeArrangementRow) and the app drawer's
// (DrawerArrangementRow).
internal class ArrangementPage<T>(
    private val kind: PreviewKind,
    private val pieces: Pieces<T>,
    private val write: (LauncherPrefs) -> Unit,
    // The lines under the rows, for the order as it is now.
    private val notes: (LauncherPrefs) -> List<Int>
) {

    // What is put in order: how each is named, those there are as they stand
    // now, and the settings with one moved to a place among them.
    class Pieces<T>(
        val label: (T) -> Int,
        val icon: (T) -> Int,
        val shown: (LauncherPrefs) -> List<T>,
        val moved: (LauncherPrefs, T, Int) -> LauncherPrefs
    )

    fun open(context: Context, viewModel: LauncherViewModel) {
        // Kept here: what a move stores comes back only once it is written.
        var prefs = viewModel.state.value.prefs
        val page = ScreenPage(context, kind, viewModel, R.string.arrangement)
        val rows = ViewArrangementRowsBinding.inflate(LayoutInflater.from(page.colors))
        rows.orderNote.setTextColor(page.look.muted)
        say(rows.orderNote, notes(prefs))
        rows.orderRows.background = page.look.plate(page.look.card, CARD_RADIUS_DP)
        OrderRows(rows.orderRows, pieces.label, pieces.icon) { piece, to ->
            prefs = pieces.moved(prefs, piece, to)
            write(prefs)
            page.sample.show(prefs)
            say(rows.orderNote, notes(prefs))
            pieces.shown(prefs)
        }.draw(pieces.shown(prefs))
        page.show(rows.root)
    }

    private fun say(view: TextView, notes: List<Int>) {
        view.isVisible = notes.isNotEmpty()
        view.text = notes.joinToString("\n") { view.context.getString(it) }
    }

    private companion object {
        const val CARD_RADIUS_DP = 20
    }
}
