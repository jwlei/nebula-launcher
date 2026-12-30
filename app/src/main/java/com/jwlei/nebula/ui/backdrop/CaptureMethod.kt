package com.jwlei.nebula.ui.backdrop

import android.content.Context
import com.jwlei.nebula.NebulaAccessibilityService
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import kotlinx.serialization.Serializable

// Nebula: Home screen's Capture method: what takes the wallpaper's picture for
// blur. SCREEN: Android's screen capture, which asks each time, and so only
// when the user does, and once for a new wallpaper (ScreenCapture). SERVICE: the accessibility service,
// which asks nothing and also takes one by itself when it is due. A new
// install starts on SCREEN (NewInstallDefaults); a phone set up before has
// UNPICKED, and keeps the service for as long as that is on.
@Serializable(with = CaptureMethod.Names::class)
enum class CaptureMethod {
    UNPICKED,
    SCREEN,
    SERVICE;

    // The one to use: never UNPICKED.
    fun inForce(serviceOn: Boolean): CaptureMethod = when {
        this != UNPICKED -> this
        serviceOn -> SERVICE
        else -> SCREEN
    }

    object Names : SettingEnumSerializer<CaptureMethod>("CaptureMethod", entries, UNPICKED)

    companion object {
        val choices = listOf(SCREEN, SERVICE)

        fun of(context: Context, prefs: LauncherPrefs): CaptureMethod =
            DrawerExtras.of(prefs).captureMethod.inForce(NebulaAccessibilityService.isEnabled(context))
    }
}
