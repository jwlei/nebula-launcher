package com.jwlei.nebula.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: an Edit sheet's rows that Lock home or Lock drawer blocks (#66).
// They are always there, with a padlock at their end while the lock is on: a
// tap brings up the padlock to hold (LockPad), and goes on with the row once it
// is open. Show locked actions on Hidden is about the long-press menus alone.
internal class SheetLock private constructor(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val on: (LauncherPrefs) -> Boolean,
    private val guarded: (row: View, action: () -> Unit) -> LockableAction
) {
    private val marks = mutableListOf<(locked: Boolean) -> Unit>()

    // mark: draws a row as locked or not, now and once the lock is off.
    private fun follow(mark: (locked: Boolean) -> Unit) {
        marks += mark
        mark(on(viewModel.state.value.prefs))
    }

    fun ask(row: View, action: () -> Unit) = guarded(row) {
        marks.forEach { it(false) }
        action()
    }.run()

    // A row with a value: the padlock stands in for its arrow.
    fun markValue(row: View, value: TextView) {
        LockPad.hear(row)
        val arrow = value.compoundDrawablesRelative[END]
        val padlock = AppCompatResources.getDrawable(context, R.drawable.ic_padlock)?.mutate()?.apply {
            setTint(value.currentTextColor)
            val size = context.dp(SIZE_DP)
            setBounds(0, 0, size, size)
        }
        follow { locked ->
            say(row, locked)
            val (start, top) = value.compoundDrawablesRelative
            value.setCompoundDrawablesRelative(start, top, if (locked) padlock else arrow, null)
        }
    }

    // A row with a switch: the padlock stands before it, and the switch leaves
    // its taps to the row, which asks the lock as it is by then: it can go on
    // again while the sheet is open.
    fun markSwitch(row: LinearLayout, switch: SwitchCompat, ink: Int) {
        LockPad.hear(row)
        val padlock = ImageView(row.context).apply {
            setImageResource(R.drawable.ic_padlock)
            imageTintList = ColorStateList.valueOf(ink)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val size = context.dp(SIZE_DP)
        row.addView(padlock, row.indexOfChild(switch), LinearLayout.LayoutParams(size, size).apply {
            gravity = Gravity.CENTER_VERTICAL
            marginStart = context.dp(GAP_DP)
        })
        switch.isClickable = false
        follow { locked ->
            say(row, locked)
            padlock.visibility = if (locked) View.VISIBLE else View.GONE
        }
    }

    private fun say(row: View, locked: Boolean) = ViewCompat.setStateDescription(
        row, if (locked) context.getString(R.string.edit_layout_locked) else null
    )

    companion object {
        // context: the launcher, which has the padlock's menu (LockPad.Host).
        fun home(context: Context, viewModel: LauncherViewModel) =
            SheetLock(context, viewModel, { it.home.desktopLocked }) { row, action ->
                DesktopLock.guarded(context, viewModel, row, action)
            }

        fun drawer(context: Context, viewModel: LauncherViewModel) =
            SheetLock(context, viewModel, DrawerLock::on) { row, action ->
                DrawerLock.guarded(context, viewModel, row, action)
            }

        private const val END = 2
        private const val SIZE_DP = 16
        private const val GAP_DP = 12
    }
}
