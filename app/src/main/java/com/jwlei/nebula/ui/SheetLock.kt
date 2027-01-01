package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.ViewCompat
import com.jwlei.nebula.R

// Nebula: an Edit sheet's row that Lock drawer blocks, Tabs and folders (#66).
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

    // The padlock stands in for the value's arrow.
    fun markValue(row: View, value: TextView) {
        LockPad.hear(row)
        val arrow = value.compoundDrawablesRelative[END]
        val padlock = AppCompatResources.getDrawable(context, R.drawable.ic_padlock)?.mutate()?.apply {
            setTint(value.currentTextColor)
            val size = context.dp(SIZE_DP)
            setBounds(0, 0, size, size)
        }
        mark = { locked ->
            ViewCompat.setStateDescription(row, if (locked) context.getString(R.string.edit_layout_locked) else null)
            val (start, top) = value.compoundDrawablesRelative
            value.setCompoundDrawablesRelative(start, top, if (locked) padlock else arrow, null)
        }
        mark(DrawerLock.on(viewModel.state.value.prefs))
    }

    private companion object {
        const val END = 2
        const val SIZE_DP = 16
    }
}
