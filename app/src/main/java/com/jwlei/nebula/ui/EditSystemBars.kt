package com.jwlei.nebula.ui

import android.app.Activity
import android.graphics.Color
import android.os.Build
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ActivityLauncherBinding

// Nebula: the system bars while edit mode is open. What it draws runs under
// them, dark whatever the wallpaper and the home screen's own choice, so both
// are clear and their icons light.
class EditSystemBars(private val activity: Activity, private val binding: ActivityLauncherBinding) {

    private val icons get() = WindowInsetsControllerCompat(activity.window, binding.root)

    fun enter() {
        paint(clearStatus = true, clearNav = true)
        binding.statusBarBand.isVisible = false
        binding.navBarBand.isVisible = false
        icons.isAppearanceLightStatusBars = false
        icons.isAppearanceLightNavigationBars = false
    }

    // The widgets sheet runs under the navigation bar: buttons that read on it.
    fun overSheet(light: Boolean) {
        icons.isAppearanceLightNavigationBars = light
    }

    // Mirrors the home screen's own (LauncherActivity.applySystemChrome).
    fun exit(prefs: LauncherPrefs) {
        paint(clearStatus = prefs.screen.transparentStatus, clearNav = prefs.screen.transparentNav)
        binding.statusBarBand.isVisible = !prefs.screen.transparentStatus && !prefs.screen.hideStatusBar
        binding.navBarBand.isVisible = !prefs.screen.transparentNav
        icons.isAppearanceLightStatusBars = SystemBarIcons.lightStatusBar(activity, prefs)
        icons.isAppearanceLightNavigationBars = SystemBarIcons.lightNavBar(activity, prefs)
    }

    private fun paint(clearStatus: Boolean, clearNav: Boolean) {
        val window = activity.window
        window.statusBarColor = if (clearStatus) Color.TRANSPARENT else Color.BLACK
        window.navigationBarColor = if (clearNav) Color.TRANSPARENT else Color.BLACK
        // Contrast scrim control is Android 10+; Android 9 keeps its default.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = !clearStatus
            window.isNavigationBarContrastEnforced = !clearNav
        }
    }
}
