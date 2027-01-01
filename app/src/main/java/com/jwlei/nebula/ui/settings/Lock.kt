package com.jwlei.nebula.ui.settings

import android.view.View
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.Animations
import com.jwlei.nebula.ui.ChoiceMenu
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.OneLock
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: the two locks and each one's Relock automatically, which is apart
// from the other's, so that one can stay unlocked while the other locks again
// (#42). Relock takes no room on a page: it is in the menu that a hold on the
// lock's button opens (LockButtons).
enum class Lock(@StringRes val row: Int, @StringRes val summary: Int) {
    HOME(R.string.lock_home_layout, R.string.relock_home_summary) {
        override fun relocks(prefs: LauncherPrefs) = prefs.home.desktopAutoRelock
        override fun write(viewModel: LauncherViewModel, on: Boolean) = viewModel.set(Pref.desktopAutoRelock, on)
    },
    DRAWER(R.string.lock_drawer_order, R.string.relock_drawer_summary) {
        override fun relocks(prefs: LauncherPrefs) = DrawerExtras.of(prefs).relock
        override fun write(viewModel: LauncherViewModel, on: Boolean) =
            viewModel.editDrawerExtras { copy(relock = on) }
    };

    abstract fun relocks(prefs: LauncherPrefs): Boolean

    protected abstract fun write(viewModel: LauncherViewModel, on: Boolean)

    // Both, while they are one lock (OneLock).
    fun setRelock(viewModel: LauncherViewModel, on: Boolean) =
        (if (OneLock.on(viewModel.state.value.prefs)) entries else listOf(this)).forEach { it.write(viewModel, on) }

    // The menu at the lock's button: Relock automatically, a switch.
    fun openMenu(button: View, viewModel: LauncherViewModel) {
        val context = button.context
        val prefs = viewModel.state.value.prefs
        val look = PickerLook.of(context, prefs)
        val name = context.getString(R.string.desktop_auto_relock)
        val about = if (OneLock.on(prefs)) R.string.relock_both_summary else summary
        var on = relocks(prefs)
        ChoiceMenu.show(
            anchor = button,
            touchX = IntArray(2).also(button::getLocationInWindow).first().toFloat(),
            surface = look.menu,
            labels = listOf(NotedOption.of(name, context.getString(about), look.muted)),
            selected = if (on) 0 else -1,
            speed = Animations.factor(prefs),
            switches = true
        ) {
            on = !on
            setRelock(viewModel, on)
        }
    }
}
