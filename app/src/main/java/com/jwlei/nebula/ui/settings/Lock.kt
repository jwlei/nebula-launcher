package com.jwlei.nebula.ui.settings

import android.content.Context
import android.view.View
import androidx.annotation.StringRes
import androidx.core.content.edit
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.Animations
import com.jwlei.nebula.ui.ChoiceMenu
import com.jwlei.nebula.ui.GestureHintStore
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: the two locks and each one's Relock automatically, which is apart
// from the other's, so that one can stay unlocked while the other locks again
// (#42). Relock takes no room on a page: it is in the menu that a hold on the
// lock's button opens (LockButtons).
enum class Lock(@StringRes val row: Int, @StringRes val summary: Int) {
    HOME(R.string.lock_home_layout, R.string.relock_home_summary) {
        override fun relocks(prefs: LauncherPrefs) = prefs.home.desktopAutoRelock
        override fun setRelock(viewModel: LauncherViewModel, on: Boolean) = viewModel.set(Pref.desktopAutoRelock, on)
    },
    DRAWER(R.string.lock_drawer_order, R.string.relock_drawer_summary) {
        override fun relocks(prefs: LauncherPrefs) = DrawerExtras.of(prefs).relock
        override fun setRelock(viewModel: LauncherViewModel, on: Boolean) =
            viewModel.editDrawerExtras { copy(relock = on) }
    };

    abstract fun relocks(prefs: LauncherPrefs): Boolean

    abstract fun setRelock(viewModel: LauncherViewModel, on: Boolean)

    // The menu at the lock's button: Relock automatically, ticked while it is on.
    fun openMenu(button: View, viewModel: LauncherViewModel) {
        val context = button.context
        LockHoldHint.learned(context)
        val prefs = viewModel.state.value.prefs
        val look = PickerLook.of(context, prefs)
        val name = context.getString(R.string.desktop_auto_relock)
        val on = relocks(prefs)
        ChoiceMenu.show(
            anchor = button,
            touchX = IntArray(2).also(button::getLocationInWindow).first().toFloat(),
            surface = look.menu,
            labels = listOf(NotedOption.of(name, context.getString(summary), look.muted)),
            selected = if (on) 0 else -1,
            speed = Animations.factor(prefs)
        ) { setRelock(viewModel, !on) }
    }
}

// Nebula: the message a tap on a lock button leaves says that it can be held,
// as nothing on the button does: only where it locks, and until the menu has
// been opened once. Kept as the gesture tips are, on this device only.
internal object LockHoldHint {

    fun due(locked: Boolean, learned: Boolean): Boolean = locked && !learned

    fun due(context: Context, locked: Boolean): Boolean = due(locked, store(context).getBoolean(LEARNED, false))

    fun learned(context: Context) = store(context).edit { putBoolean(LEARNED, true) }

    private fun store(context: Context) = context.getSharedPreferences(GestureHintStore.FILE, Context.MODE_PRIVATE)

    private const val LEARNED = "lock_hold_learned"
}
