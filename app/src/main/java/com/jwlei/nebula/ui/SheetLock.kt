package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import android.widget.ImageView
import androidx.core.view.ViewCompat
import com.jwlei.nebula.R

// Nebula: an Edit sheet's row that Lock drawer blocks, Shown in (#66).
// It is always there, with a padlock at its end while the lock is on: a tap
// brings up the padlock to hold (LockPad), and goes on with the row once it is
// open. Show locked actions on Hidden is about the long-press menus alone.
// context: the launcher, which has the padlock's menu (LockPad.Host).
internal class SheetLock(private val context: Context, private val viewModel: LauncherViewModel) {

    // Draws the row as locked or not, now and once the lock is off.
    private var mark: (locked: Boolean) -> Unit = {}

    fun ask(row: View, action: () -> Unit) = DrawerLock.guarded(context, viewModel, row) {
        mark(false)
        action()
    }.run()

    // end: the row's arrow, which the padlock stands in for.
    fun mark(row: View, end: ImageView) {
        LockPad.hear(row)
        mark = { locked ->
            ViewCompat.setStateDescription(row, if (locked) context.getString(R.string.edit_layout_locked) else null)
            end.setImageResource(if (locked) R.drawable.ic_padlock_row else R.drawable.ic_row_chevron)
        }
        mark(DrawerLock.on(viewModel.state.value.prefs))
    }
}
