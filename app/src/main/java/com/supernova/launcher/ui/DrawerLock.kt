package com.supernova.launcher.ui

import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.Toast
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs

// Nebula: Lock app drawer (DrawerExtras.locked), the drawer's DesktopLock:
// nothing done in the drawer moves its apps, folders, tabs or dock. A menu
// leaves out the rows that would; what is reached another way asks here
// first, and says why with a way to unlock. Settings' own pages still
// arrange the drawer.
internal object DrawerLock {

    fun on(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).locked

    // True, with the message, when the drawer is locked.
    fun refused(context: Context, viewModel: LauncherViewModel): Boolean {
        val locked = on(viewModel.state.value.prefs)
        if (locked) tell(context, viewModel)
        return locked
    }

    private fun tell(context: Context, viewModel: LauncherViewModel) {
        val host = (context as? Activity)?.findViewById<View>(android.R.id.content)
        if (host == null) {
            Toast.makeText(context, R.string.drawer_locked_toast, Toast.LENGTH_SHORT).show()
            return
        }
        val bar = PillBar.make(host, R.string.drawer_locked_toast, Snackbar.LENGTH_LONG)
            .setAction(R.string.desktop_unlock) {
                viewModel.editDrawerExtras { copy(locked = false) }
                Toast.makeText(context, R.string.unlock_drawer_done, Toast.LENGTH_SHORT).show()
            }
        // Above the drawer, as the undo bar.
        bar.view.elevation = context.dp(OVER_DRAWER_ELEVATION_DP).toFloat()
        bar.show()
    }

    private const val OVER_DRAWER_ELEVATION_DP = 18
}
